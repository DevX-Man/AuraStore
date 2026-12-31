package com.devxman.aurastore.data

import com.devxman.aurastore.BuildConfig

/**
 * Single source of truth for admin privilege checks.
 *
 * Security note: This client-side check ensures the Admin Panel UI and navigation
 * routes are completely invisible to every account except the configured admin email.
 * Real write enforcement MUST also be active via `firestore.rules` in Firebase Console.
 */
object AdminConfig {
    val ADMIN_EMAIL: String = BuildConfig.ADMIN_EMAIL.trim().lowercase()
    val DRIVE_FOLDER_NAME: String = BuildConfig.DRIVE_FOLDER_NAME

    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    const val DRIVE_OAUTH_SCOPE = "oauth2:$DRIVE_FILE_SCOPE"

    fun isAdmin(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return email.trim().lowercase() == ADMIN_EMAIL
    }
}
