package com.devxman.aurastore.data.download

import android.content.Context
import com.devxman.aurastore.data.drive.GoogleDriveRepository
import com.devxman.aurastore.data.install.ApkInstaller
import com.devxman.aurastore.data.model.AppListing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Direct in-app APK downloader.
 *
 * Downloads APKs hosted on Google Drive straight into AuraStore's app-private storage
 * with live byte progress, speed calculation, cancellation support, and ZIP/APK integrity
 * checks. Handles Google Drive's large-file virus-scan confirmation page internally
 * so the user NEVER leaves the app or gets bounced to a browser.
 */
class ApkDownloadManager {

    private val cookieStore = HashMap<String, List<Cookie>>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                cookieStore[url.host] = cookies
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                return cookieStore[url.host].orEmpty()
            }
        })
        .build()

    @Volatile
    private var activeCall: okhttp3.Call? = null

    fun cancelCurrent() {
        activeCall?.cancel()
        activeCall = null
    }

    suspend fun downloadApkFromDrive(
        context: Context,
        app: AppListing,
        onProgress: (downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val fileId = GoogleDriveRepository.extractFileId(app.driveFileId)
            require(fileId.isNotBlank()) { "No Google Drive APK file is linked to this app." }

            val targetFile = ApkInstaller.getApkFileForApp(context, app.id, app.versionCode)
            val partFile = File(targetFile.parentFile, "${targetFile.name}.part")
            if (partFile.exists()) partFile.delete()

            val primaryUrl = GoogleDriveRepository.directDownloadUrl(fileId)
            val response = executeWithDriveConfirmHandling(primaryUrl, fileId)
                ?: throw IOException("Could not reach Google Drive download endpoint.")

            response.use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Download failed (HTTP ${resp.code}). Verify the Drive file is shared as 'Anyone with the link'.")
                }

                val body = resp.body ?: throw IOException("Empty response from Google Drive.")
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    throw IOException("Google Drive returned a web page instead of the APK. Make sure the file is shared as 'Anyone with the link'.")
                }

                val headerLen = body.contentLength()
                val expectedTotal = when {
                    headerLen > 0L -> headerLen
                    app.sizeBytes > 0L -> app.sizeBytes
                    else -> -1L
                }

                val startTime = System.currentTimeMillis()
                var lastEmit = 0L
                var totalRead = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            totalRead += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (expectedTotal > 0L && totalRead >= expectedTotal)) {
                                lastEmit = now
                                val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.1)
                                val speed = (totalRead / elapsedSec).toLong()
                                onProgress(totalRead, expectedTotal, speed)
                            }
                        }
                        output.flush()
                    }
                }
            }

            // Validate downloaded bytes are a genuine APK (ZIP header PK\x03\x04)
            if (partFile.length() < 1024L) {
                partFile.delete()
                throw IOException("Downloaded file is too small to be a valid APK.")
            }
            val magic = ByteArray(4)
            partFile.inputStream().use { it.read(magic) }
            if (!(magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte())) {
                partFile.delete()
                throw IOException("Downloaded file is not a valid APK package. Check Drive sharing permissions.")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            activeCall = null
            targetFile
        }.onFailure {
            activeCall = null
        }
    }

    private fun executeWithDriveConfirmHandling(primaryUrl: String, fileId: String): Response? {
        val request = buildRequest(primaryUrl)
        val call = client.newCall(request)
        activeCall = call
        val response = call.execute()

        val contentType = response.header("Content-Type").orEmpty().lowercase()
        if (!contentType.contains("text/html")) {
            return response
        }

        // Parse Drive virus-scan warning HTML internally and follow confirm URL inside OkHttp
        val html = response.body?.string().orEmpty()
        response.close()

        val confirmedUrl = extractConfirmedDriveUrl(html, fileId)
            ?: GoogleDriveRepository.legacyDownloadUrl(fileId)

        val retryCall = client.newCall(buildRequest(confirmedUrl))
        activeCall = retryCall
        return retryCall.execute()
    }

    private fun extractConfirmedDriveUrl(html: String, fileId: String): String? {
        val uuidMatch = Regex("name=\"uuid\"\\s+value=\"([^\"]+)\"").find(html)
        val confirmMatch = Regex("name=\"confirm\"\\s+value=\"([^\"]+)\"").find(html)
        val actionMatch = Regex("action=\"(https://drive\\.usercontent\\.google\\.com/download[^\"]*)\"").find(html)

        if (actionMatch != null) {
            val base = actionMatch.groupValues[1].replace("&amp;", "&")
            val confirm = confirmMatch?.groupValues?.get(1) ?: "t"
            val uuid = uuidMatch?.groupValues?.get(1)
            val sb = StringBuilder(base)
            sb.append(if (base.contains("?")) "&" else "?")
            sb.append("id=").append(fileId)
            sb.append("&export=download&confirm=").append(confirm)
            if (!uuid.isNullOrBlank()) {
                sb.append("&uuid=").append(uuid)
            }
            return sb.toString()
        }

        val altToken = Regex("confirm=([0-9A-Za-z_\\-]+)").find(html)?.groupValues?.get(1)
        if (!altToken.isNullOrBlank()) {
            return "https://drive.google.com/uc?export=download&confirm=$altToken&id=$fileId"
        }

        return null
    }

    private fun buildRequest(url: String): Request {
        return Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) AuraStore/1.0"
            )
            .get()
            .build()
    }
}
