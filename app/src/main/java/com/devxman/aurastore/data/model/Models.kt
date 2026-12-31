package com.devxman.aurastore.data.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class AppCategory(val label: String) {
    ALL("All"),
    TOOLS("Tools"),
    GAMES("Games"),
    MEDIA("Media"),
    PRODUCTIVITY("Productivity"),
    SOCIAL("Social"),
    UTILITIES("Utilities"),
    DEV("Developer");

    companion object {
        fun fromString(value: String?): AppCategory {
            if (value.isNullOrBlank()) return TOOLS
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true)
            } ?: TOOLS
        }
    }
}

@Immutable
data class AppListing(
    val id: String = "",
    val name: String = "",
    val packageName: String = "",
    val developer: String = "DevX-Man",
    val tagline: String = "",
    val description: String = "",
    val changelog: String = "Initial release with performance enhancements and stability improvements.",
    val category: AppCategory = AppCategory.TOOLS,
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val minSdk: Int = 26,
    val sizeBytes: Long = 0L,
    val driveFileId: String = "",
    val iconUrl: String = "",
    val screenshotUrls: List<String> = emptyList(),
    val rating: Float = 4.8f,
    val downloadsCount: Long = 0L,
    val isFeatured: Boolean = false,
    val isPublished: Boolean = true,
    val isVerified: Boolean = true,
    val accentStartHex: String = "#22D3EE",
    val accentEndHex: String = "#6366F1",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val createdByEmail: String = ""
) {
    val sizeFormatted: String
        get() = formatBytes(sizeBytes)

    val downloadsFormatted: String
        get() = when {
            downloadsCount >= 1_000_000 -> String.format("%.1fM+", downloadsCount / 1_000_000f)
            downloadsCount >= 1_000 -> String.format("%.1fK+", downloadsCount / 1_000f)
            else -> downloadsCount.toString()
        }

    val isDemoOnly: Boolean
        get() = driveFileId.startsWith("DEMO_")
}

@Immutable
data class UserSession(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val isDemoMode: Boolean = false,
    val isAdmin: Boolean = false,
    val hasDriveAccess: Boolean = false
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Preparing(val appId: String) : DownloadState
    data class Downloading(
        val appId: String,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long
    ) : DownloadState {
        val progress: Float
            get() = if (totalBytes > 0L) {
                (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else -1f
    }
    data class ReadyToInstall(val appId: String, val apkPath: String) : DownloadState
    data class Failed(val appId: String, val message: String) : DownloadState
}

sealed interface UploadState {
    data object Idle : UploadState
    data class Preparing(val status: String) : UploadState
    data class Uploading(
        val stage: String,
        val bytesSent: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long
    ) : UploadState {
        val progress: Float
            get() = if (totalBytes > 0L) {
                (bytesSent.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else 0f
    }
    data class Completed(val appName: String, val driveFileId: String) : UploadState
    data class Failed(val message: String) : UploadState
}

data class ParsedApkMetadata(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val sizeBytes: Long,
    val fileName: String,
    val iconBitmap: Bitmap? = null
)

enum class InstallStatus {
    NOT_INSTALLED,
    INSTALLED,
    UPDATE_AVAILABLE
}

data class DriveUploadResult(
    val fileId: String,
    val name: String,
    val sizeBytes: Long,
    val webContentUrl: String
)

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format("%.2f GB", bytes / gb)
        bytes >= mb -> String.format("%.1f MB", bytes / mb)
        bytes >= kb -> String.format("%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return ""
    return "${formatBytes(bytesPerSec)}/s"
}
