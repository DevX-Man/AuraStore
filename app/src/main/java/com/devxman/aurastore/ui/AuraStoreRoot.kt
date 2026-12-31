package com.devxman.aurastore.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devxman.aurastore.data.AdminConfig
import com.devxman.aurastore.ui.components.AuroraBackground
import com.devxman.aurastore.ui.screens.AdminScreen
import com.devxman.aurastore.ui.screens.AppDetailScreen
import com.devxman.aurastore.ui.screens.AuthScreen
import com.devxman.aurastore.ui.screens.HomeScreen
import com.devxman.aurastore.ui.screens.LibraryScreen
import com.devxman.aurastore.ui.screens.ProfileBottomSheet
import com.devxman.aurastore.ui.screens.SearchScreen
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.MidnightBase
import com.devxman.aurastore.ui.theme.ObsidianVoid
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import com.devxman.aurastore.viewmodel.MainViewModel
import com.devxman.aurastore.viewmodel.StoreEvent

enum class StoreTab(val label: String, val icon: ImageVector) {
    DISCOVER("Discover", Icons.Rounded.AutoAwesome),
    SEARCH("Search", Icons.Rounded.Search),
    LIBRARY("Library", Icons.Rounded.Inventory2),
    ADMIN("Admin", Icons.Rounded.AdminPanelSettings)
}

@Composable
fun AuraStoreRoot(
    viewModel: MainViewModel,
    onLaunchGoogleSignIn: () -> Unit,
    onLaunchDriveConsent: (android.content.Intent) -> Unit
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isSigningIn by viewModel.isSigningIn.collectAsStateWithLifecycle()
    val featuredApps by viewModel.featuredApps.collectAsStateWithLifecycle()
    val homeApps by viewModel.filteredHomeApps.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val selectedApp by viewModel.selectedApp.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()
    val parsedApk by viewModel.parsedApk.collectAsStateWithLifecycle()
    val cachedApkBytes by viewModel.cachedApkBytes.collectAsStateWithLifecycle()
    @Suppress("UNUSED_VARIABLE")
    val installTick by viewModel.installCheckTick.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(StoreTab.DISCOVER) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var installPermissionPrompt by remember { mutableStateOf<Pair<String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Safety: bounce away from Admin tab immediately if session changes to non-admin
    val isCurrentAdmin = session?.let { AdminConfig.isAdmin(it.email) } == true
    LaunchedEffect(isCurrentAdmin) {
        if (!isCurrentAdmin && currentTab == StoreTab.ADMIN) {
            currentTab = StoreTab.DISCOVER
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StoreEvent.Toast -> snackbarHostState.showSnackbar(event.message)
                is StoreEvent.RequestDriveConsent -> onLaunchDriveConsent(event.intent)
                is StoreEvent.RequestInstallPermissionDialog -> {
                    installPermissionPrompt = event.apkPath to event.appName
                }
            }
        }
    }

    BackHandler(enabled = selectedApp != null) {
        viewModel.closeAppDetail()
    }

    AuroraBackground {
        val currentUser = session
        if (currentUser == null) {
            AuthScreen(
                isFirebaseConfigured = viewModel.isFirebaseConfigured,
                isSigningIn = isSigningIn,
                onGoogleSignInClick = onLaunchGoogleSignIn,
                onPreviewModeClick = { viewModel.enterPreviewMode(asAdminPreview = false) }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                val activeDetail = selectedApp
                AnimatedContent(
                    targetState = activeDetail,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 12 }) togetherWith
                            (fadeOut() + slideOutVertically { it / 16 })
                    },
                    label = "detail_transition"
                ) { detail ->
                    if (detail != null) {
                        AppDetailScreen(
                            app = detail,
                            installStatus = viewModel.getInstallStatus(detail),
                            downloadState = downloadState,
                            onBack = { viewModel.closeAppDetail() },
                            onInstallOrDownload = { viewModel.startInAppDownloadAndInstall(detail) },
                            onOpen = { viewModel.openInstalledApp(detail) },
                            onCancelDownload = { viewModel.cancelDownload() }
                        )
                    } else {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_transition"
                        ) { tab ->
                            when (tab) {
                                StoreTab.DISCOVER -> HomeScreen(
                                    session = currentUser,
                                    featuredApps = featuredApps,
                                    apps = homeApps,
                                    selectedCategory = selectedCategory,
                                    downloadState = downloadState,
                                    getInstallStatus = { viewModel.getInstallStatus(it) },
                                    onCategorySelected = { viewModel.selectCategory(it) },
                                    onAppClick = { viewModel.openAppDetail(it) },
                                    onInstallOrDownload = { viewModel.startInAppDownloadAndInstall(it) },
                                    onOpenApp = { viewModel.openInstalledApp(it) },
                                    onCancelDownload = { viewModel.cancelDownload() },
                                    onProfileClick = { showProfileSheet = true }
                                )

                                StoreTab.SEARCH -> SearchScreen(
                                    query = searchQuery,
                                    results = searchResults,
                                    allApps = allApps,
                                    downloadState = downloadState,
                                    getInstallStatus = { viewModel.getInstallStatus(it) },
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onAppClick = { viewModel.openAppDetail(it) },
                                    onInstallOrDownload = { viewModel.startInAppDownloadAndInstall(it) },
                                    onOpenApp = { viewModel.openInstalledApp(it) },
                                    onCancelDownload = { viewModel.cancelDownload() }
                                )

                                StoreTab.LIBRARY -> LibraryScreen(
                                    apps = allApps.filter { it.isPublished },
                                    cachedApkBytes = cachedApkBytes,
                                    downloadState = downloadState,
                                    getInstallStatus = { viewModel.getInstallStatus(it) },
                                    onRefresh = { viewModel.refreshInstalledStatuses() },
                                    onClearCache = { viewModel.clearCachedApks() },
                                    onAppClick = { viewModel.openAppDetail(it) },
                                    onInstallOrDownload = { viewModel.startInAppDownloadAndInstall(it) },
                                    onOpenApp = { viewModel.openInstalledApp(it) },
                                    onCancelDownload = { viewModel.cancelDownload() }
                                )

                                StoreTab.ADMIN -> {
                                    // Admin tab is ONLY accessible to Johnny18boyfck@gmail.com
                                    if (AdminConfig.isAdmin(currentUser.email)) {
                                        AdminScreen(
                                            session = currentUser,
                                            allApps = allApps,
                                            parsedApk = parsedApk,
                                            uploadState = uploadState,
                                            onConnectDrive = { viewModel.connectAdminDriveAccess() },
                                            onApkPicked = { viewModel.inspectPickedApk(it) },
                                            onClearParsedApk = { viewModel.clearParsedApk() },
                                            onPublishApp = { apkUri, iconUri, link, name, pkg, dev, tag, desc, log, cat, vName, vCode, minSdk, sizeBytes, feat, pub, sHex, eHex ->
                                                viewModel.uploadApkToDriveAndPublish(
                                                    apkUri = apkUri,
                                                    iconUri = iconUri,
                                                    existingDriveLinkOrId = link,
                                                    existingAppId = null,
                                                    name = name,
                                                    packageName = pkg,
                                                    developer = dev,
                                                    tagline = tag,
                                                    description = desc,
                                                    changelog = log,
                                                    category = cat,
                                                    versionName = vName,
                                                    versionCode = vCode,
                                                    minSdk = minSdk,
                                                    sizeBytes = sizeBytes,
                                                    isFeatured = feat,
                                                    isPublished = pub,
                                                    accentStartHex = sHex,
                                                    accentEndHex = eHex
                                                )
                                            },
                                            onCancelUpload = { viewModel.cancelUpload() },
                                            onResetUploadState = { viewModel.resetUploadState() },
                                            onTogglePublished = { viewModel.toggleAppPublished(it) },
                                            onToggleFeatured = { viewModel.toggleAppFeatured(it) },
                                            onDeleteApp = { app, deleteDrive -> viewModel.deleteHostedApp(app, deleteDrive) }
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Frosted-Glass Bottom Navigation Pill
                        val visibleTabs = if (isCurrentAdmin) {
                            listOf(StoreTab.DISCOVER, StoreTab.SEARCH, StoreTab.LIBRARY, StoreTab.ADMIN)
                        } else {
                            // Admin tab is COMPLETELY invisible to everyone else
                            listOf(StoreTab.DISCOVER, StoreTab.SEARCH, StoreTab.LIBRARY)
                        }

                        GlassFloatingBottomBar(
                            tabs = visibleTabs,
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 22.dp, vertical = 14.dp)
                        )
                    }
                }

                // Profile bottom sheet
                if (showProfileSheet) {
                    ProfileBottomSheet(
                        session = currentUser,
                        isFirebaseConfigured = viewModel.isFirebaseConfigured,
                        cachedApkBytes = cachedApkBytes,
                        onDismiss = { showProfileSheet = false },
                        onSignOut = { viewModel.signOut() }
                    )
                }

                // One-time Android "Install unknown apps" permission guide dialog
                installPermissionPrompt?.let { (_, appName) ->
                    AlertDialog(
                        onDismissRequest = { installPermissionPrompt = null },
                        containerColor = MidnightBase,
                        title = { Text("Allow In-App Installs", color = TextPrimary) },
                        text = {
                            Text(
                                "To install $appName directly inside AuraStore without opening a browser, enable 'Allow from this source' once in Settings.",
                                color = TextSecondary
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    installPermissionPrompt = null
                                    viewModel.openInstallPermissionSettings()
                                }
                            ) {
                                Text("Open Settings", color = AuroraCyan, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { installPermissionPrompt = null }) {
                                Text("Later", color = TextSecondary)
                            }
                        }
                    )
                }
            }
        }

        // Glassy Snackbar notifications
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 54.dp, start = 18.dp, end = 18.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(18.dp),
                containerColor = MidnightBase.copy(alpha = 0.94f),
                contentColor = TextPrimary,
                modifier = Modifier.border(
                    1.dp,
                    AuroraCyan.copy(alpha = 0.45f),
                    RoundedCornerShape(18.dp)
                )
            ) {
                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
            }
        }
    }
}

@Composable
private fun GlassFloatingBottomBar(
    tabs: List<StoreTab>,
    currentTab: StoreTab,
    onSelectTab: (StoreTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xD9101833),
                        Color(0xD90B1024),
                        Color(0xD9121936)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.34f), AuroraCyan.copy(alpha = 0.22f), Color.White.copy(alpha = 0.12f))
                ),
                shape = RoundedCornerShape(34.dp)
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val selected = tab == currentTab
            val accent = if (tab == StoreTab.ADMIN) AuroraEmerald else AuroraCyan

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.28f), AuroraIndigo.copy(alpha = 0.22f))
                            )
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .let {
                        if (selected) it.border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                        else it
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectTab(tab) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) accent else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (selected) Color.White else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
