package com.devxman.aurastore.data.apk

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.devxman.aurastore.data.model.ParsedApkMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Copies a picked APK document into app cache temporarily and extracts metadata
 * (app label, package name, version name/code, minSdk, size, embedded icon)
 * directly on-device so the Admin Panel auto-fills fields before Drive upload.
 */
object ApkMetadataParser {

    suspend fun parseApk(context: Context, uri: Uri): Result<ParsedApkMetadata> =
        withContext(Dispatchers.IO) {
            runCatching {
                val contentResolver = context.contentResolver
                val displayName = queryDisplayName(context, uri) ?: "app_upload.apk"
                val tempDir = File(context.cacheDir, "apk_inspect").apply { mkdirs() }
                val tempFile = File(tempDir, "inspect_${System.currentTimeMillis()}.apk")

                try {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    } ?: throw IllegalStateException("Could not open selected APK file.")

                    val fileSize = tempFile.length()
                    if (fileSize < 1024L) {
                        throw IllegalArgumentException("Selected file is too small to be a valid APK.")
                    }

                    // Validate ZIP magic header (PK\x03\x04)
                    val header = ByteArray(4)
                    tempFile.inputStream().use { it.read(header) }
                    if (!(header[0] == 0x50.toByte() && header[1] == 0x4B.toByte())) {
                        throw IllegalArgumentException("Selected file does not look like a valid .apk archive.")
                    }

                    val pm = context.packageManager
                    val flags = PackageManager.GET_META_DATA
                    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageArchiveInfo(
                            tempFile.absolutePath,
                            PackageManager.PackageInfoFlags.of(flags.toLong())
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageArchiveInfo(tempFile.absolutePath, flags)
                    } ?: throw IllegalArgumentException("Unable to read APK manifest metadata.")

                    val appInfo = pkgInfo.applicationInfo
                    appInfo?.sourceDir = tempFile.absolutePath
                    appInfo?.publicSourceDir = tempFile.absolutePath

                    val label = runCatching {
                        appInfo?.let { pm.getApplicationLabel(it).toString() }
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: displayName.removeSuffix(".apk")

                    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        pkgInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        pkgInfo.versionCode.toLong()
                    }

                    val minSdk = appInfo?.minSdkVersion ?: 24
                    val iconBitmap = runCatching {
                        appInfo?.let { pm.getApplicationIcon(it) }?.toBitmap(192)
                    }.getOrNull()

                    ParsedApkMetadata(
                        appName = label,
                        packageName = pkgInfo.packageName ?: "",
                        versionName = pkgInfo.versionName ?: "1.0.0",
                        versionCode = versionCode,
                        minSdk = minSdk,
                        sizeBytes = fileSize,
                        fileName = if (displayName.endsWith(".apk", ignoreCase = true)) displayName else "$displayName.apk",
                        iconBitmap = iconBitmap
                    )
                } finally {
                    runCatching { tempFile.delete() }
                }
            }
        }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
            }
        }.getOrNull()
    }

    private fun Drawable.toBitmap(targetSize: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null) {
            return Bitmap.createScaledBitmap(bitmap, targetSize, targetSize, true)
        }
        val w = intrinsicWidth.takeIf { it > 0 } ?: targetSize
        val h = intrinsicHeight.takeIf { it > 0 } ?: targetSize
        val bmp = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bmp.takeIf { w > 0 && h > 0 } ?: bmp
    }
}
