package com.devxman.aurastore.data.drive

import android.content.Context
import android.net.Uri
import com.devxman.aurastore.data.AdminConfig
import com.devxman.aurastore.data.model.DriveUploadResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Direct in-app Google Drive REST API v3 engine.
 *
 * Every upload, folder creation, permission update, and deletion happens strictly
 * inside the app using OkHttp + OAuth2 Bearer token (`drive.file` scope).
 * Users and admins are never redirected to a browser or external Google Drive app.
 */
object GoogleDriveRepository {

    private const val DRIVE_FILES_API = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_API = "https://www.googleapis.com/upload/drive/v3/files"

    private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Extracts a Google Drive File ID from any common share URL or returns the raw ID.
     */
    fun extractFileId(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""

        val patterns = listOf(
            Regex("/file/d/([a-zA-Z0-9_-]{10,})"),
            Regex("[?&]id=([a-zA-Z0-9_-]{10,})"),
            Regex("/d/([a-zA-Z0-9_-]{10,})")
        )
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        // Raw Drive File ID check
        if (Regex("^[a-zA-Z0-9_-]{15,}$").matches(trimmed)) {
            return trimmed
        }
        return trimmed
    }

    fun directDownloadUrl(fileId: String): String {
        val cleanId = extractFileId(fileId)
        return "https://drive.usercontent.google.com/download?id=$cleanId&export=download&confirm=t"
    }

    fun legacyDownloadUrl(fileId: String): String {
        val cleanId = extractFileId(fileId)
        return "https://drive.google.com/uc?export=download&id=$cleanId&confirm=t"
    }

    fun directImageUrl(fileId: String): String {
        val cleanId = extractFileId(fileId)
        return "https://drive.google.com/thumbnail?id=$cleanId&sz=w1000"
    }

    suspend fun resolveStorageFolderId(
        accessToken: String,
        folderName: String = AdminConfig.DRIVE_FOLDER_NAME
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = folderName.replace("'", "\\'")
            val query = "name='$safeName' and mimeType='application/vnd.google-apps.folder' and trashed=false"
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "$DRIVE_FILES_API?q=$encodedQuery&fields=files(id,name)&pageSize=5"

            val searchReq = Request.Builder()
                .url(searchUrl)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(searchReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException(parseDriveError(resp.code, body))
                }
                val files = JSONObject(body).optJSONArray("files")
                if (files != null && files.length() > 0) {
                    return@runCatching files.getJSONObject(0).getString("id")
                }
            }

            // Create the folder if it doesn't exist yet
            val meta = JSONObject()
                .put("name", folderName)
                .put("mimeType", "application/vnd.google-apps.folder")

            val createReq = Request.Builder()
                .url("$DRIVE_FILES_API?fields=id,name")
                .header("Authorization", "Bearer $accessToken")
                .post(meta.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(createReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException(parseDriveError(resp.code, body))
                }
                JSONObject(body).getString("id")
            }
        }
    }

    /**
     * Uploads any local content Uri (APK, icon PNG/JPG, screenshot) directly to Google Drive
     * using Drive's Resumable Upload API with live progress and speed reporting.
     */
    suspend fun uploadFileResumable(
        context: Context,
        accessToken: String,
        folderId: String,
        fileUri: Uri,
        fileName: String,
        mimeType: String,
        expectedSizeBytes: Long,
        onProgress: (bytesSent: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
    ): Result<DriveUploadResult> = withContext(Dispatchers.IO) {
        runCatching {
            val totalSize = if (expectedSizeBytes > 0L) {
                expectedSizeBytes
            } else {
                context.contentResolver.openAssetFileDescriptor(fileUri, "r")?.use { it.length } ?: -1L
            }

            // Step 1: Initiate resumable upload session
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("parents", JSONArray().put(folderId))
            }

            val initReq = Request.Builder()
                .url("$DRIVE_UPLOAD_API?uploadType=resumable&fields=id,name,size")
                .header("Authorization", "Bearer $accessToken")
                .header("X-Upload-Content-Type", mimeType)
                .apply {
                    if (totalSize > 0L) {
                        header("X-Upload-Content-Length", totalSize.toString())
                    }
                }
                .post(metadata.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val sessionUri = client.newCall(initReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException(parseDriveError(resp.code, body))
                }
                resp.header("Location")
                    ?: throw IOException("Google Drive did not return an upload session URL.")
            }

            // Step 2: Stream file bytes directly into the resumable upload session
            val mediaType = mimeType.toMediaType()
            val startTime = System.currentTimeMillis()
            var lastEmit = 0L

            val streamingBody = object : RequestBody() {
                override fun contentType() = mediaType
                override fun contentLength() = if (totalSize > 0L) totalSize else -1L

                override fun writeTo(sink: BufferedSink) {
                    val input = context.contentResolver.openInputStream(fileUri)
                        ?: throw IOException("Could not open selected file for upload.")

                    input.use { stream ->
                        val buffer = ByteArray(64 * 1024)
                        var bytesSent = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read == -1) break
                            sink.write(buffer, 0, read)
                            bytesSent += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (totalSize > 0L && bytesSent >= totalSize)) {
                                lastEmit = now
                                val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.1)
                                val speed = (bytesSent / elapsedSec).toLong()
                                onProgress(bytesSent, totalSize, speed)
                            }
                        }
                        sink.flush()
                    }
                }
            }

            coroutineContext.ensureActive()

            val uploadReq = Request.Builder()
                .url(sessionUri)
                .put(streamingBody)
                .build()

            val uploadedJson = client.newCall(uploadReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException(parseDriveError(resp.code, body))
                }
                JSONObject(body)
            }

            val fileId = uploadedJson.getString("id")
            val uploadedName = uploadedJson.optString("name", fileName)
            val uploadedSize = uploadedJson.optLong("size", totalSize.coerceAtLeast(0L))

            // Step 3: Set public reader permission so every AuraStore user can download directly in-app
            makeFilePublicReadable(accessToken, fileId).getOrThrow()

            DriveUploadResult(
                fileId = fileId,
                name = uploadedName,
                sizeBytes = uploadedSize,
                webContentUrl = directDownloadUrl(fileId)
            )
        }
    }

    suspend fun makeFilePublicReadable(
        accessToken: String,
        fileId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val permission = JSONObject()
                .put("role", "reader")
                .put("type", "anyone")

            val req = Request.Builder()
                .url("$DRIVE_FILES_API/$fileId/permissions?fields=id")
                .header("Authorization", "Bearer $accessToken")
                .post(permission.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    throw IOException(parseDriveError(resp.code, body))
                }
            }
        }
    }

    suspend fun deleteFile(
        accessToken: String,
        fileId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanId = extractFileId(fileId)
            if (cleanId.isBlank() || cleanId.startsWith("DEMO_")) return@runCatching

            val req = Request.Builder()
                .url("$DRIVE_FILES_API/$cleanId")
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    val body = resp.body?.string().orEmpty()
                    throw IOException(parseDriveError(resp.code, body))
                }
            }
        }
    }

    private fun parseDriveError(code: Int, body: String): String {
        val message = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }

        return when (code) {
            401 -> "Google Drive session expired. Please reconnect Drive access."
            403 -> message ?: "Google Drive API permission denied. Enable Google Drive API in Google Cloud Console."
            404 -> "File or folder not found on Google Drive."
            else -> message ?: "Google Drive request failed (HTTP $code)."
        }
    }
}
