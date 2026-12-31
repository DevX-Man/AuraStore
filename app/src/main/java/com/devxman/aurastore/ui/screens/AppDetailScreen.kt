package com.devxman.aurastore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.data.model.DownloadState
import com.devxman.aurastore.data.model.InstallStatus
import com.devxman.aurastore.data.model.formatBytes
import com.devxman.aurastore.data.model.formatSpeed
import com.devxman.aurastore.ui.components.AppIconArtwork
import com.devxman.aurastore.ui.components.GlassBadge
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.GlassLinearProgress
import com.devxman.aurastore.ui.components.GlassPrimaryButton
import com.devxman.aurastore.ui.components.GlassScreenshotPlaceholder
import com.devxman.aurastore.ui.components.GlassSecondaryButton
import com.devxman.aurastore.ui.theme.AuroraAmber
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.AuroraRed
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import com.devxman.aurastore.ui.theme.TextTertiary
import com.devxman.aurastore.ui.theme.parseHexColor

@Composable
fun AppDetailScreen(
    app: AppListing,
    installStatus: InstallStatus,
    downloadState: DownloadState,
    onBack: () -> Unit,
    onInstallOrDownload: () -> Unit,
    onOpen: () -> Unit,
    onCancelDownload: () -> Unit
) {
    val start = parseHexColor(app.accentStartHex, AuroraCyan)
    val end = parseHexColor(app.accentEndHex, AuroraIndigo)
    val isPreparing = downloadState is DownloadState.Preparing && downloadState.appId == app.id
    val activeDownload = (downloadState as? DownloadState.Downloading)?.takeIf { it.appId == app.id }
    val isReady = downloadState is DownloadState.ReadyToInstall && downloadState.appId == app.id
    val errorState = (downloadState as? DownloadState.Failed)?.takeIf { it.appId == app.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        // Top Navigation Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }

            GlassBadge(
                text = if (app.isDemoOnly) "Preview Listing" else "Drive Hosted • In-App",
                color = if (app.isDemoOnly) AuroraCyan else AuroraEmerald
            )
        }

        // Hero Glass Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            cornerRadius = 28.dp,
            tintColor = start,
            borderAccent = start,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconArtwork(app = app, size = 76.dp, cornerRadius = 22.dp)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (app.isVerified) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified",
                                tint = AuroraCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = app.developer,
                        style = MaterialTheme.typography.titleSmall.copy(color = AuroraCyan)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassBadge(text = app.category.label, color = Color.White)
                        GlassBadge(text = "v${app.versionName}", color = end)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Stats Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatCell(
                    value = String.format("%.1f ★", app.rating),
                    label = "Rating",
                    valueColor = AuroraAmber
                )
                StatCell(
                    value = app.downloadsFormatted,
                    label = "Downloads",
                    valueColor = TextPrimary
                )
                StatCell(
                    value = app.sizeFormatted,
                    label = "APK Size",
                    valueColor = AuroraCyan
                )
                StatCell(
                    value = "API ${app.minSdk}+",
                    label = "Android",
                    valueColor = AuroraEmerald
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary In-App Download / Install / Progress CTA
            when {
                isPreparing -> {
                    GlassPrimaryButton(
                        text = "Connecting to Drive…",
                        loading = true,
                        onClick = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassSecondaryButton(
                        text = "Cancel",
                        icon = Icons.Rounded.Cancel,
                        accentColor = AuroraRed,
                        onClick = onCancelDownload,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                activeDownload != null -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val pct = if (activeDownload.progress >= 0f) {
                            "${(activeDownload.progress * 100).toInt()}%"
                        } else "Downloading…"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Downloading inside AuraStore • $pct",
                                style = MaterialTheme.typography.labelLarge.copy(color = AuroraCyan)
                            )
                            Text(
                                text = formatSpeed(activeDownload.speedBytesPerSec),
                                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassLinearProgress(
                            progress = if (activeDownload.progress >= 0f) activeDownload.progress else 0.5f,
                            height = 10.dp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${formatBytes(activeDownload.bytesDownloaded)}" +
                                if (activeDownload.totalBytes > 0L) " of ${formatBytes(activeDownload.totalBytes)}" else "",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassSecondaryButton(
                            text = "Cancel Download",
                            icon = Icons.Rounded.Cancel,
                            accentColor = AuroraRed,
                            onClick = onCancelDownload,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                isReady -> {
                    GlassPrimaryButton(
                        text = "Install APK Now",
                        icon = Icons.Rounded.InstallMobile,
                        gradientColors = listOf(AuroraEmerald, AuroraCyan),
                        onClick = onInstallOrDownload,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                installStatus == InstallStatus.INSTALLED -> {
                    GlassPrimaryButton(
                        text = "Open ${app.name}",
                        icon = Icons.Rounded.OpenInNew,
                        gradientColors = listOf(AuroraEmerald, AuroraCyan),
                        onClick = onOpen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                installStatus == InstallStatus.UPDATE_AVAILABLE -> {
                    GlassPrimaryButton(
                        text = "Update to v${app.versionName} (${app.sizeFormatted})",
                        icon = Icons.Rounded.Update,
                        onClick = onInstallOrDownload,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                else -> {
                    GlassPrimaryButton(
                        text = "Install (${app.sizeFormatted})",
                        icon = Icons.Rounded.Download,
                        gradientColors = listOf(start, end),
                        onClick = onInstallOrDownload,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (errorState != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorState.message,
                    style = MaterialTheme.typography.bodySmall.copy(color = AuroraRed)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Screenshots Carousel
        Text(
            text = "Preview",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        val screenshots = app.screenshotUrls
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (screenshots.isNotEmpty()) {
                itemsIndexed(screenshots) { idx, url ->
                    Box(
                        modifier = Modifier
                            .width(240.dp)
                            .height(145.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                    ) {
                        SubcomposeAsyncImage(
                            model = url,
                            contentDescription = "Screenshot ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                GlassScreenshotPlaceholder(app, idx, Modifier.fillMaxSize())
                            }
                        )
                    }
                }
            } else {
                itemsIndexed(listOf(0, 1, 2)) { _, idx ->
                    GlassScreenshotPlaceholder(
                        app = app,
                        index = idx,
                        modifier = Modifier
                            .width(220.dp)
                            .height(138.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // About this app
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(text = "About this app", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.description.ifBlank { app.tagline },
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, lineHeight = 21.sp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // What's New
        if (app.changelog.isNotBlank()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                tintColor = AuroraIndigo,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "What's New", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "v${app.versionName}",
                        style = MaterialTheme.typography.labelMedium.copy(color = AuroraCyan)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.changelog,
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, lineHeight = 21.sp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Package & Hosting Info
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudDone, null, tint = AuroraEmerald, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "App Info & Delivery", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
            InfoRow("Package ID", app.packageName.ifBlank { "Custom APK" })
            InfoRow("Version", "${app.versionName} (${app.versionCode})")
            InfoRow("Delivery", "100% In-App Google Drive Stream")
            InfoRow("Security", "Verified APK ZIP Integrity Check")
        }
    }
}

@Composable
private fun StatCell(value: String, label: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary, fontWeight = FontWeight.Medium))
    }
}
