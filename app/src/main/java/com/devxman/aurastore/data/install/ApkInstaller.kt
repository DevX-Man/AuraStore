package com.devxman.aurastore.data.install

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.devxman.aurastore.data.model.InstallStatus
import java.io.File

/**
 * Handles in-app APK package installation via Android FileProvider,
 * checks unknown-app-source permission, detects installed version vs store version,
 * and opens already-installed apps directly.
 */
object ApkInstaller {

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun installApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 1024L) {
            "APK file is missing or incomplete. Please download again."
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getInstallStatus(
        context: Context,
        packageName: String,
        latestVersionCode: Long
    ): InstallStatus {
        if (packageName.isBlank()) return InstallStatus.NOT_INSTALLED
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            val installedCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            if (latestVersionCode > installedCode) {
                InstallStatus.UPDATE_AVAILABLE
            } else {
                InstallStatus.INSTALLED
            }
        } catch (_: PackageManager.NameNotFoundException) {
            InstallStatus.NOT_INSTALLED
        } catch (_: Exception) {
            InstallStatus.NOT_INSTALLED
        }
    }

    fun getInstalledVersionName(context: Context, packageName: String): String? {
        if (packageName.isBlank()) return null
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            info.versionName
        }.getOrNull()
    }

    fun openApp(context: Context, packageName: String): Boolean {
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun getApkStorageDir(context: Context): File {
        val dir = context.getExternalFilesDir("apks") ?: File(context.cacheDir, "apks")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getApkFileForApp(context: Context, appId: String, versionCode: Long): File {
        val safeId = appId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(getApkStorageDir(context), "${safeId}_v${versionCode}.apk")
    }

    fun getTotalCachedApkBytes(context: Context): Long {
        val dir = getApkStorageDir(context)
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun clearCachedApks(context: Context): Long {
        val dir = getApkStorageDir(context)
        var freed = 0L
        dir.listFiles()?.forEach { file ->
            if (file.isFile) {
                freed += file.length()
                runCatching { file.delete() }
            }
        }
        return freed
    }
}
