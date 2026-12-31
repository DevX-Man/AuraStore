package com.devxman.aurastore.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.data.model.DownloadState
import com.devxman.aurastore.data.model.InstallStatus
import com.devxman.aurastore.data.model.formatBytes
import com.devxman.aurastore.ui.components.GlassBadge
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.GlassSecondaryButton
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraViolet
import com.devxman.aurastore.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    apps: List<AppListing>,
    cachedApkBytes: Long,
    downloadState: DownloadState,
    getInstallStatus: (AppListing) -> InstallStatus,
    onRefresh: () -> Unit,
    onClearCache: () -> Unit,
    onAppClick: (AppListing) -> Unit,
    onInstallOrDownload: (AppListing) -> Unit,
    onOpenApp: (AppListing) -> Unit,
    onCancelDownload: () -> Unit
) {
    val updates = apps.filter { getInstallStatus(it) == InstallStatus.UPDATE_AVAILABLE }
    val installed = apps.filter { getInstallStatus(it) == InstallStatus.INSTALLED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "My Library", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Manage installed apps & APK cache",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                GlassSecondaryButton(
                    text = "Scan",
                    icon = Icons.Rounded.Refresh,
                    accentColor = AuroraCyan,
                    onClick = onRefresh
                )
            }
        }

        // Storage cache summary card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                tintColor = AuroraViolet,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = AuroraCyan
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = "Downloaded APK Cache", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${formatBytes(cachedApkBytes)} stored inside AuraStore",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                    }
                }
                if (cachedApkBytes > 0L) {
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassSecondaryButton(
                        text = "Clean Cached APKs",
                        icon = Icons.Rounded.CleaningServices,
                        accentColor = AuroraCyan,
                        onClick = onClearCache,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Updates Available section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Updates Available", style = MaterialTheme.typography.titleLarge)
                GlassBadge(text = "${updates.size}", color = AuroraCyan)
            }
        }

        if (updates.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "All your AuraStore apps are up to date ✨",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(updates, key = { "upd_${it.id}" }) { app ->
                AppListRowCard(
                    app = app,
                    installStatus = InstallStatus.UPDATE_AVAILABLE,
                    downloadState = downloadState,
                    onClick = { onAppClick(app) },
                    onInstallOrDownload = { onInstallOrDownload(app) },
                    onOpen = { onOpenApp(app) },
                    onCancel = onCancelDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        // Installed apps section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Installed on Device", style = MaterialTheme.typography.titleLarge)
                GlassBadge(text = "${installed.size}", color = AuroraEmerald)
            }
        }

        if (installed.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Apps you install through AuraStore will automatically show up here.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(installed, key = { "inst_${it.id}" }) { app ->
                AppListRowCard(
                    app = app,
                    installStatus = InstallStatus.INSTALLED,
                    downloadState = downloadState,
                    onClick = { onAppClick(app) },
                    onInstallOrDownload = { onInstallOrDownload(app) },
                    onOpen = { onOpenApp(app) },
                    onCancel = onCancelDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }
    }
}
