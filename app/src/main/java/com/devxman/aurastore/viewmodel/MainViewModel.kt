package com.devxman.aurastore.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devxman.aurastore.data.AdminConfig
import com.devxman.aurastore.data.apk.ApkMetadataParser
import com.devxman.aurastore.data.auth.AuthRepository
import com.devxman.aurastore.data.auth.DriveRecoverableAuthException
import com.devxman.aurastore.data.download.ApkDownloadManager
import com.devxman.aurastore.data.drive.GoogleDriveRepository
import com.devxman.aurastore.data.install.ApkInstaller
import com.devxman.aurastore.data.model.AppCategory
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.data.model.DownloadState
import com.devxman.aurastore.data.model.InstallStatus
import com.devxman.aurastore.data.model.ParsedApkMetadata
import com.devxman.aurastore.data.model.UploadState
import com.devxman.aurastore.data.model.UserSession
import com.devxman.aurastore.data.store.AppCatalogRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface StoreEvent {
    data class Toast(val message: String) : StoreEvent
    data class RequestDriveConsent(val intent: Intent) : StoreEvent
    data class RequestInstallPermissionDialog(val apkPath: String, val appName: String) : StoreEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    val authRepo = AuthRepository(context)
    private val catalogRepo = AppCatalogRepository()
    private val downloadManager = ApkDownloadManager()

    private val _session = MutableStateFlow<UserSession?>(authRepo.getCurrentSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    private val _selectedCategory = MutableStateFlow(AppCategory.ALL)
    val selectedCategory: StateFlow<AppCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedApp = MutableStateFlow<AppListing?>(null)
    val selectedApp: StateFlow<AppListing?> = _selectedApp.asStateFlow()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private val _uploadState = MutableStateFlow<UploadState>(UploadState.Idle)
    val uploadState: StateFlow<UploadState> = _uploadState.asStateFlow()

    private val _cachedApkBytes = MutableStateFlow(ApkInstaller.getTotalCachedApkBytes(context))
    val cachedApkBytes: StateFlow<Long> = _cachedApkBytes.asStateFlow()

    private val _parsedApk = MutableStateFlow<ParsedApkMetadata?>(null)
    val parsedApk: StateFlow<ParsedApkMetadata?> = _parsedApk.asStateFlow()

    private val _installCheckTick = MutableStateFlow(0)
    val installCheckTick: StateFlow<Int> = _installCheckTick.asStateFlow()

    private val _events = MutableSharedFlow<StoreEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<StoreEvent> = _events.asSharedFlow()

    private val _allApps = MutableStateFlow<List<AppListing>>(emptyList())
    val allApps: StateFlow<List<AppListing>> = _allApps.asStateFlow()

    private var catalogJob: Job? = null
    private var downloadJob: Job? = null
    private var uploadJob: Job? = null

    val isFirebaseConfigured: Boolean
        get() = authRepo.isFirebaseConfigured

    val visibleApps: StateFlow<List<AppListing>> = combine(_allApps, _session) { apps, currentSession ->
        if (currentSession?.isAdmin == true) apps else apps.filter { it.isPublished }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredHomeApps: StateFlow<List<AppListing>> = combine(
        visibleApps,
        _selectedCategory
    ) { apps, cat ->
        val published = apps.filter { it.isPublished }
        if (cat == AppCategory.ALL) published else published.filter { it.category == cat }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<List<AppListing>> = combine(
        visibleApps,
        _searchQuery
    ) { apps, query ->
        val published = apps.filter { it.isPublished }
        if (query.isBlank()) published
        else {
            val q = query.trim().lowercase()
            published.filter {
                it.name.lowercase().contains(q) ||
                    it.developer.lowercase().contains(q) ||
                    it.packageName.lowercase().contains(q) ||
                    it.tagline.lowercase().contains(q) ||
                    it.category.label.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val featuredApps: StateFlow<List<AppListing>> = visibleApps.combine(_selectedCategory) { apps, _ ->
        val published = apps.filter { it.isPublished }
        published.filter { it.isFeatured }.ifEmpty { published.take(3) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        startCatalogListener()
    }

    private fun startCatalogListener() {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            catalogRepo.observeApps(includeUnpublished = true).collect { apps ->
                _allApps.value = apps
                // Refresh selectedApp reference if open
                _selectedApp.value?.let { open ->
                    apps.firstOrNull { it.id == open.id }?.let { _selectedApp.value = it }
                }
            }
        }
    }

    fun getGoogleSignInIntent(requestDriveScope: Boolean = false): Intent {
        return authRepo.getSignInIntent(requestDriveScope)
    }

    fun onGoogleSignInResult(data: Intent?) {
        viewModelScope.launch {
            _isSigningIn.value = true
            authRepo.handleGoogleSignInResult(data)
                .onSuccess { user ->
                    _session.value = user
                    startCatalogListener()
                    val roleNote = if (user.isAdmin) " (Admin Access Unlocked)" else ""
                    _events.emit(StoreEvent.Toast("Welcome, ${user.displayName}$roleNote"))
                }
                .onFailure { err ->
                    _events.emit(StoreEvent.Toast(err.message ?: "Google Sign-In cancelled or failed."))
                }
            _isSigningIn.value = false
        }
    }

    fun enterPreviewMode(asAdminPreview: Boolean = false) {
        val preview = authRepo.createPreviewSession(asAdminPreview)
        _session.value = preview
        viewModelScope.launch {
            _events.emit(
                StoreEvent.Toast(
                    if (asAdminPreview) "Preview Admin mode active (Connect Firebase for live uploads)"
                    else "Preview Mode active — add google-services.json for live Google Sign-In"
                )
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepo.signOut()
            _session.value = null
            _selectedApp.value = null
            _uploadState.value = UploadState.Idle
            _events.emit(StoreEvent.Toast("Signed out"))
        }
    }

    fun refreshInstalledStatuses() {
        _installCheckTick.value += 1
        _cachedApkBytes.value = ApkInstaller.getTotalCachedApkBytes(context)
    }

    fun selectCategory(category: AppCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openAppDetail(app: AppListing) {
        _selectedApp.value = app
    }

    fun closeAppDetail() {
        _selectedApp.value = null
    }

    fun getInstallStatus(app: AppListing): InstallStatus {
        return ApkInstaller.getInstallStatus(context, app.packageName, app.versionCode)
    }

    fun openInstalledApp(app: AppListing) {
        val launched = ApkInstaller.openApp(context, app.packageName)
        if (!launched) {
            viewModelScope.launch {
                _events.emit(StoreEvent.Toast("Could not launch ${app.name}"))
            }
        }
    }

    fun startInAppDownloadAndInstall(app: AppListing) {
        // Check if already downloaded and ready for this exact version
        val existing = ApkInstaller.getApkFileForApp(context, app.id, app.versionCode)
        if (existing.exists() && existing.length() > 1024L && !app.isDemoOnly) {
            triggerInstall(existing, app.name)
            return
        }

        // Prevent launching overlapping download
        downloadJob?.cancel()

        // Smooth simulated in-app preview download for demo apps (never leaves the app!)
        if (app.isDemoOnly) {
            downloadJob = viewModelScope.launch {
                _downloadState.value = DownloadState.Preparing(app.id)
                delay(450)
                val total = app.sizeBytes.coerceAtLeast(10_000_000L)
                val steps = 20
                for (i in 1..steps) {
                    delay(120)
                    val sent = (total * i) / steps
                    _downloadState.value = DownloadState.Downloading(
                        appId = app.id,
                        bytesDownloaded = sent,
                        totalBytes = total,
                        speedBytesPerSec = (total / 2.4).toLong()
                    )
                }
                _downloadState.value = DownloadState.Idle
                catalogRepo.incrementDownloads(app.id)
                _events.emit(
                    StoreEvent.Toast("Preview APK simulated! Host a real APK in Admin Panel to install.")
                )
            }
            return
        }

        // Real in-app Google Drive download with live progress + virus-scan confirm handling
        downloadJob = viewModelScope.launch {
            _downloadState.value = DownloadState.Preparing(app.id)
            downloadManager.downloadApkFromDrive(context, app) { downloaded, total, speed ->
                _downloadState.value = DownloadState.Downloading(
                    appId = app.id,
                    bytesDownloaded = downloaded,
                    totalBytes = total,
                    speedBytesPerSec = speed
                )
            }.onSuccess { apkFile ->
                _cachedApkBytes.value = ApkInstaller.getTotalCachedApkBytes(context)
                _downloadState.value = DownloadState.ReadyToInstall(app.id, apkFile.absolutePath)
                catalogRepo.incrementDownloads(app.id)
                triggerInstall(apkFile, app.name)
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) {
                    _downloadState.value = DownloadState.Idle
                } else {
                    val msg = err.message ?: "Download failed."
                    _downloadState.value = DownloadState.Failed(app.id, msg)
                    _events.emit(StoreEvent.Toast(msg))
                }
            }
        }
    }

    fun cancelDownload() {
        downloadManager.cancelCurrent()
        downloadJob?.cancel()
        _downloadState.value = DownloadState.Idle
    }

    private fun triggerInstall(apkFile: File, appName: String) {
        if (!ApkInstaller.canRequestPackageInstalls(context)) {
            viewModelScope.launch {
                _events.emit(StoreEvent.RequestInstallPermissionDialog(apkFile.absolutePath, appName))
            }
            return
        }
        ApkInstaller.installApk(context, apkFile)
            .onFailure { err ->
                viewModelScope.launch {
                    _events.emit(StoreEvent.Toast(err.message ?: "Could not start installer."))
                }
            }
    }

    fun openInstallPermissionSettings() {
        ApkInstaller.openInstallPermissionSettings(context)
    }

    fun clearCachedApks() {
        val freed = ApkInstaller.clearCachedApks(context)
        _cachedApkBytes.value = 0L
        viewModelScope.launch {
            _events.emit(StoreEvent.Toast("Cleared ${com.devxman.aurastore.data.model.formatBytes(freed)} of cached APKs"))
        }
    }

    // -------------------------------------------------------------------------
    // Admin Panel Functions (STRICTLY guarded by AdminConfig.isAdmin)
    // -------------------------------------------------------------------------

    private fun requireAdmin(): UserSession? {
        val current = _session.value ?: return null
        return if (AdminConfig.isAdmin(current.email)) current else null
    }

    fun inspectPickedApk(uri: Uri) {
        if (requireAdmin() == null) return
        viewModelScope.launch {
            _uploadState.value = UploadState.Preparing("Reading APK manifest & icon…")
            ApkMetadataParser.parseApk(context, uri)
                .onSuccess { metadata ->
                    _parsedApk.value = metadata
                    _uploadState.value = UploadState.Idle
                    _events.emit(StoreEvent.Toast("Loaded ${metadata.appName} v${metadata.versionName}"))
                }
                .onFailure { err ->
                    _parsedApk.value = null
                    _uploadState.value = UploadState.Idle
                    _events.emit(StoreEvent.Toast(err.message ?: "Invalid APK file"))
                }
        }
    }

    fun clearParsedApk() {
        _parsedApk.value = null
    }

    fun resetUploadState() {
        _uploadState.value = UploadState.Idle
    }

    fun cancelUpload() {
        uploadJob?.cancel()
        _uploadState.value = UploadState.Idle
    }

    fun connectAdminDriveAccess() {
        val admin = requireAdmin() ?: return
        if (admin.isDemoMode) {
            viewModelScope.launch {
                _events.emit(StoreEvent.Toast("Add google-services.json and sign in with Google to link live Drive."))
            }
            return
        }
        viewModelScope.launch {
            authRepo.getDriveAccessToken(admin.email)
                .onSuccess {
                    _session.value = admin.copy(hasDriveAccess = true)
                    _events.emit(StoreEvent.Toast("Google Drive connected! Ready for in-app APK uploads."))
                }
                .onFailure { err ->
                    if (err is DriveRecoverableAuthException && err.recoveryIntent != null) {
                        _events.emit(StoreEvent.RequestDriveConsent(err.recoveryIntent))
                    } else {
                        _events.emit(StoreEvent.Toast(err.message ?: "Could not connect Drive access."))
                    }
                }
        }
    }

    fun onDriveConsentGranted() {
        val admin = requireAdmin() ?: return
        _session.value = admin.copy(hasDriveAccess = true)
        viewModelScope.launch {
            _events.emit(StoreEvent.Toast("Google Drive access authorized!"))
        }
    }

    fun uploadApkToDriveAndPublish(
        apkUri: Uri?,
        iconUri: Uri?,
        existingDriveLinkOrId: String,
        existingAppId: String?,
        name: String,
        packageName: String,
        developer: String,
        tagline: String,
        description: String,
        changelog: String,
        category: AppCategory,
        versionName: String,
        versionCode: Long,
        minSdk: Int,
        sizeBytes: Long,
        isFeatured: Boolean,
        isPublished: Boolean,
        accentStartHex: String,
        accentEndHex: String
    ) {
        val admin = requireAdmin() ?: run {
            viewModelScope.launch { _events.emit(StoreEvent.Toast("Unauthorized admin action")) }
            return
        }

        if (name.isBlank()) {
            viewModelScope.launch { _events.emit(StoreEvent.Toast("App name is required.")) }
            return
        }

        val cleanManualFileId = GoogleDriveRepository.extractFileId(existingDriveLinkOrId)
        if (apkUri == null && cleanManualFileId.isBlank()) {
            viewModelScope.launch { _events.emit(StoreEvent.Toast("Pick an APK file or provide a Drive link.")) }
            return
        }

        uploadJob?.cancel()
        uploadJob = viewModelScope.launch {
            try {
                var finalDriveFileId = cleanManualFileId
                var finalSizeBytes = sizeBytes
                var finalIconUrl = ""

                if (admin.isDemoMode && apkUri != null && cleanManualFileId.isBlank()) {
                    // Simulated upload in preview mode so admin UI can be tested before Firebase is linked
                    _uploadState.value = UploadState.Preparing("Preview Mode: Simulating Drive upload…")
                    delay(400)
                    val total = sizeBytes.coerceAtLeast(8_000_000L)
                    for (step in 1..15) {
                        delay(100)
                        _uploadState.value = UploadState.Uploading(
                            stage = "Simulating Drive Upload",
                            bytesSent = (total * step) / 15,
                            totalBytes = total,
                            speedBytesPerSec = (total / 1.5).toLong()
                        )
                    }
                    finalDriveFileId = "DEMO_${UUID.randomUUID().toString().take(8)}"
                } else if (apkUri != null || iconUri != null) {
                    _uploadState.value = UploadState.Preparing("Connecting to Google Drive…")
                    val tokenResult = authRepo.getDriveAccessToken(admin.email)
                    val token = tokenResult.getOrElse { err ->
                        if (err is DriveRecoverableAuthException && err.recoveryIntent != null) {
                            _uploadState.value = UploadState.Idle
                            _events.emit(StoreEvent.RequestDriveConsent(err.recoveryIntent))
                            return@launch
                        }
                        throw err
                    }
                    _session.value = admin.copy(hasDriveAccess = true)

                    _uploadState.value = UploadState.Preparing("Preparing ${AdminConfig.DRIVE_FOLDER_NAME} folder…")
                    val folderId = GoogleDriveRepository.resolveStorageFolderId(token).getOrThrow()

                    // Optional icon upload directly to Drive
                    if (iconUri != null) {
                        _uploadState.value = UploadState.Preparing("Uploading app icon to Drive…")
                        val safeName = name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        val iconResult = GoogleDriveRepository.uploadFileResumable(
                            context = context,
                            accessToken = token,
                            folderId = folderId,
                            fileUri = iconUri,
                            fileName = "${safeName}_icon_${System.currentTimeMillis()}.png",
                            mimeType = "image/png",
                            expectedSizeBytes = -1L,
                            onProgress = { sent, total, speed ->
                                _uploadState.value = UploadState.Uploading("Uploading Icon", sent, total, speed)
                            }
                        ).getOrThrow()
                        finalIconUrl = GoogleDriveRepository.directImageUrl(iconResult.fileId)
                    }

                    // APK upload directly to Drive with live progress
                    if (apkUri != null) {
                        val safeName = name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        val apkFileName = "${safeName}_v${versionName.ifBlank { "1.0.0" }}.apk"
                        val apkResult = GoogleDriveRepository.uploadFileResumable(
                            context = context,
                            accessToken = token,
                            folderId = folderId,
                            fileUri = apkUri,
                            fileName = apkFileName,
                            mimeType = "application/vnd.android.package-archive",
                            expectedSizeBytes = sizeBytes,
                            onProgress = { sent, total, speed ->
                                _uploadState.value = UploadState.Uploading("Uploading APK to Drive", sent, total, speed)
                            }
                        ).getOrThrow()
                        finalDriveFileId = apkResult.fileId
                        if (apkResult.sizeBytes > 0L) finalSizeBytes = apkResult.sizeBytes
                    }
                }

                _uploadState.value = UploadState.Preparing("Publishing app to AuraStore catalog…")

                val listing = AppListing(
                    id = existingAppId.orEmpty(),
                    name = name.trim(),
                    packageName = packageName.trim(),
                    developer = developer.trim().ifBlank { "DevX-Man" },
                    tagline = tagline.trim().ifBlank { "${category.label} app hosted on AuraStore" },
                    description = description.trim().ifBlank { tagline.trim() },
                    changelog = changelog.trim().ifBlank { "Initial release." },
                    category = category,
                    versionName = versionName.trim().ifBlank { "1.0.0" },
                    versionCode = versionCode.coerceAtLeast(1L),
                    minSdk = minSdk.coerceAtLeast(21),
                    sizeBytes = finalSizeBytes,
                    driveFileId = finalDriveFileId,
                    iconUrl = finalIconUrl,
                    rating = 4.9f,
                    downloadsCount = 0L,
                    isFeatured = isFeatured,
                    isPublished = isPublished,
                    isVerified = true,
                    accentStartHex = accentStartHex,
                    accentEndHex = accentEndHex,
                    createdByEmail = admin.email
                )

                catalogRepo.publishOrUpdateApp(listing).getOrThrow()
                _parsedApk.value = null
                _uploadState.value = UploadState.Completed(listing.name, finalDriveFileId)
                _events.emit(StoreEvent.Toast("${listing.name} published successfully!"))
            } catch (err: Exception) {
                if (err is kotlinx.coroutines.CancellationException) {
                    _uploadState.value = UploadState.Idle
                } else {
                    val msg = err.message ?: "Upload failed."
                    _uploadState.value = UploadState.Failed(msg)
                    _events.emit(StoreEvent.Toast(msg))
                }
            }
        }
    }

    fun toggleAppPublished(app: AppListing) {
        if (requireAdmin() == null) return
        viewModelScope.launch {
            catalogRepo.togglePublished(app.id, !app.isPublished)
                .onSuccess {
                    _events.emit(
                        StoreEvent.Toast(if (!app.isPublished) "${app.name} is now live" else "${app.name} hidden from users")
                    )
                }
                .onFailure { _events.emit(StoreEvent.Toast(it.message ?: "Update failed")) }
        }
    }

    fun toggleAppFeatured(app: AppListing) {
        if (requireAdmin() == null) return
        viewModelScope.launch {
            catalogRepo.toggleFeatured(app.id, !app.isFeatured)
                .onSuccess {
                    _events.emit(
                        StoreEvent.Toast(if (!app.isFeatured) "${app.name} added to Featured carousel" else "Removed from Featured")
                    )
                }
                .onFailure { _events.emit(StoreEvent.Toast(it.message ?: "Update failed")) }
        }
    }

    fun deleteHostedApp(app: AppListing, alsoDeleteFromDrive: Boolean) {
        val admin = requireAdmin() ?: return
        viewModelScope.launch {
            if (alsoDeleteFromDrive && !app.isDemoOnly && !admin.isDemoMode && app.driveFileId.isNotBlank()) {
                val token = authRepo.getDriveAccessToken(admin.email).getOrNull()
                if (!token.isNullOrBlank()) {
                    GoogleDriveRepository.deleteFile(token, app.driveFileId)
                }
            }
            catalogRepo.deleteApp(app.id)
                .onSuccess { _events.emit(StoreEvent.Toast("Deleted ${app.name}")) }
                .onFailure { _events.emit(StoreEvent.Toast(it.message ?: "Delete failed")) }
        }
    }
}
