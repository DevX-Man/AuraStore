package com.devxman.aurastore.data.auth

import android.accounts.Account
import android.content.Context
import android.content.Intent
import com.devxman.aurastore.BuildConfig
import com.devxman.aurastore.data.AdminConfig
import com.devxman.aurastore.data.model.UserSession
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Handles Google Sign-In via Firebase Auth, optional Google Drive OAuth token
 * retrieval (for admin in-app uploads), and safe Preview Mode when
 * `google-services.json` hasn't been configured yet.
 */
class AuthRepository(private val context: Context) {

    val isFirebaseConfigured: Boolean
        get() = BuildConfig.FIREBASE_CONFIGURED

    private val firebaseAuth: FirebaseAuth?
        get() = if (isFirebaseConfigured) runCatching { FirebaseAuth.getInstance() }.getOrNull() else null

    private fun getDefaultWebClientId(): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        return if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
    }

    fun buildGoogleSignInClient(requestDriveScope: Boolean = false): GoogleSignInClient {
        val webClientId = getDefaultWebClientId()
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()

        if (!webClientId.isNullOrBlank()) {
            builder.requestIdToken(webClientId)
        }
        if (requestDriveScope) {
            builder.requestScopes(Scope(AdminConfig.DRIVE_FILE_SCOPE))
        }
        return GoogleSignIn.getClient(context, builder.build())
    }

    fun getSignInIntent(requestDriveScope: Boolean = false): Intent {
        return buildGoogleSignInClient(requestDriveScope).signInIntent
    }

    fun getCurrentSession(): UserSession? {
        if (!isFirebaseConfigured) return null
        val user = firebaseAuth?.currentUser ?: return null
        val email = user.email.orEmpty()
        val hasDrive = hasDriveScopeGranted()
        return UserSession(
            uid = user.uid,
            email = email,
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
            photoUrl = user.photoUrl?.toString(),
            isDemoMode = false,
            isAdmin = AdminConfig.isAdmin(email),
            hasDriveAccess = hasDrive
        )
    }

    fun hasDriveScopeGranted(): Boolean {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return false
        return GoogleSignIn.hasPermissions(account, Scope(AdminConfig.DRIVE_FILE_SCOPE))
    }

    suspend fun handleGoogleSignInResult(data: Intent?): Result<UserSession> = runCatching {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        val account: GoogleSignInAccount = task.getResult(ApiException::class.java)
            ?: throw IllegalStateException("Google Sign-In returned no account.")

        val email = account.email.orEmpty()
        val isAdmin = AdminConfig.isAdmin(email)

        if (isFirebaseConfigured && !account.idToken.isNullOrBlank()) {
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            val authResult = firebaseAuth?.signInWithCredential(credential)?.await()
            val firebaseUser = authResult?.user
            UserSession(
                uid = firebaseUser?.uid ?: account.id.orEmpty(),
                email = firebaseUser?.email ?: email,
                displayName = firebaseUser?.displayName
                    ?: account.displayName
                    ?: email.substringBefore("@"),
                photoUrl = firebaseUser?.photoUrl?.toString() ?: account.photoUrl?.toString(),
                isDemoMode = false,
                isAdmin = AdminConfig.isAdmin(firebaseUser?.email ?: email),
                hasDriveAccess = GoogleSignIn.hasPermissions(account, Scope(AdminConfig.DRIVE_FILE_SCOPE))
            )
        } else {
            UserSession(
                uid = account.id.orEmpty(),
                email = email,
                displayName = account.displayName ?: email.substringBefore("@"),
                photoUrl = account.photoUrl?.toString(),
                isDemoMode = !isFirebaseConfigured,
                isAdmin = isAdmin,
                hasDriveAccess = GoogleSignIn.hasPermissions(account, Scope(AdminConfig.DRIVE_FILE_SCOPE))
            )
        }
    }

    /**
     * Fetches a live OAuth2 Bearer token for Google Drive REST API v3 directly on-device.
     * Throws [DriveRecoverableAuthException] if user needs to tap the native consent sheet.
     */
    suspend fun getDriveAccessToken(email: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val account = GoogleSignIn.getLastSignedInAccount(context)?.account
                ?: Account(email, "com.google")
            val token = GoogleAuthUtil.getToken(context, account, AdminConfig.DRIVE_OAUTH_SCOPE)
            Result.success(token)
        } catch (recoverable: UserRecoverableAuthException) {
            Result.failure(DriveRecoverableAuthException(recoverable.intent, recoverable.message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun invalidateDriveToken(token: String) = withContext(Dispatchers.IO) {
        runCatching { GoogleAuthUtil.clearToken(context, token) }
    }

    fun createPreviewSession(asAdminPreview: Boolean = false): UserSession {
        val email = if (asAdminPreview) AdminConfig.ADMIN_EMAIL else "guest@aurastore.preview"
        return UserSession(
            uid = if (asAdminPreview) "preview-admin" else "preview-guest",
            email = email,
            displayName = if (asAdminPreview) "Admin Preview" else "Guest Explorer",
            photoUrl = null,
            isDemoMode = true,
            isAdmin = AdminConfig.isAdmin(email),
            hasDriveAccess = false
        )
    }

    suspend fun signOut() {
        runCatching { firebaseAuth?.signOut() }
        runCatching { buildGoogleSignInClient().signOut().await() }
    }
}

class DriveRecoverableAuthException(
    val recoveryIntent: Intent?,
    override val message: String?
) : Exception(message ?: "Google Drive permission required.")
