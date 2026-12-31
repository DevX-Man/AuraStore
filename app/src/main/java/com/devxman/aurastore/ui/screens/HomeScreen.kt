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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.devxman.aurastore.data.model.AppCategory
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.data.model.DownloadState
import com.devxman.aurastore.data.model.InstallStatus
import com.devxman.aurastore.data.model.UserSession
import com.devxman.aurastore.data.model.formatBytes
import com.devxman.aurastore.data.model.formatSpeed
import com.devxman.aurastore.ui.components.AppActionPill
import com.devxman.aurastore.ui.components.AppIconArtwork
import com.devxman.aurastore.ui.components.GlassBadge
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.GlassLinearProgress
import com.devxman.aurastore.ui.components.GlassPill
import com.devxman.aurastore.ui.components.categoryIcon
import com.devxman.aurastore.ui.theme.AuroraAmber
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import com.devxman.aurastore.ui.theme.TextTertiary
import com.devxman.aurastore.ui.theme.parseHexColor

@Composable
fun HomeScreen(
    session: UserSession,
    featuredApps: List<AppListing>,
    apps: List<AppListing>,
    selectedCategory: AppCategory,
    downloadState: DownloadState,
    getInstallStatus: (AppListing) -> InstallStatus,
    onCategorySelected: (AppCategory) -> Unit,
    onAppClick: (AppListing) -> Unit,
    onInstallOrDownload: (AppListing) -> Unit,
    onOpenApp: (AppListing) -> Unit,
    onCancelDownload: () -> Unit,
    onProfileClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        // Glassy Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(AuroraCyan.copy(alpha = 0.35f), AuroraIndigo.copy(alpha = 0.30f))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "AuraStore",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                        )
                        Text(
                            text = if (session.isDemoMode) "Curated Preview Catalog" else "Direct Drive APK Hub",
                            style = MaterialTheme.typography.labelSmall.copy(color = AuroraCyan)
                        )
                    }
                }

                // User Avatar Button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    if (session.isAdmin) AuroraEmerald else AuroraCyan,
                                    AuroraIndigo
                                )
                            ),
                            shape = CircleShape
                        )
                        .clickable(onClick = onProfileClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (!session.photoUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = session.photoUrl,
                            contentDescription = "Profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = TextPrimary
                                )
                            }
                        )
                    } else {
                        Text(
                            text = session.displayName.firstOrNull()?.uppercase() ?: "A",
                            style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                        )
                    }
                }
            }
        }

        // Featured Hero Carousel
        if (featuredApps.isNotEmpty()) {
            item {
                val pagerState = rememberPagerState(pageCount = { featuredApps.size })
                Column {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSpacing = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                    ) { page ->
                        val app = featuredApps[page]
                        FeaturedHeroCard(
                            app = app,
                            installStatus = getInstallStatus(app),
                            downloadState = downloadState,
                            onClick = { onAppClick(app) },
                            onInstallOrDownload = { onInstallOrDownload(app) },
                            onOpen = { onOpenApp(app) },
                            onCancel = onCancelDownload
                        )
                    }

                    // Minimal dot indicator
                    if (featuredApps.size > 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            repeat(featuredApps.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (active) 22.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) AuroraCyan else Color.White.copy(alpha = 0.24f)
                                        )
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // Category filter chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AppCategory.entries) { category ->
                    GlassPill(
                        text = category.label,
                        icon = categoryIcon(category),
                        selected = selectedCategory == category,
                        onClick = { onCategorySelected(category) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Section Heading
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (selectedCategory == AppCategory.ALL) "Top Charts & Releases"
                        else "${selectedCategory.label} Apps",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Tap any app for screenshots & details",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                GlassBadge(text = "${apps.size} apps", color = AuroraCyan)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (apps.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Text(
                        text = "No apps in this category yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try switching categories or check back soon for new releases.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            itemsIndexed(apps, key = { _, item -> item.id }) { index, app ->
                AppListRowCard(
                    app = app,
                    rank = index + 1,
                    installStatus = getInstallStatus(app),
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

@Composable
private fun FeaturedHeroCard(
    app: AppListing,
    installStatus: InstallStatus,
    downloadState: DownloadState,
    onClick: () -> Unit,
    onInstallOrDownload: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit
) {
    val start = parseHexColor(app.accentStartHex, AuroraCyan)
    val end = parseHexColor(app.accentEndHex, AuroraIndigo)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        start.copy(alpha = 0.42f),
                        end.copy(alpha = 0.36f),
                        Color(0xFF0A1024)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), start.copy(alpha = 0.25f), Color.White.copy(alpha = 0.08f))
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassBadge(text = "Featured • ${app.category.label}", color = Color.White)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = AuroraAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format("%.1f", app.rating),
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                    )
                }
            }

            Column {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = app.tagline,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.85f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconArtwork(app = app, size = 42.dp, cornerRadius = 12.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = app.developer,
                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                            maxLines = 1
                        )
                        Text(
                            text = "v${app.versionName} • ${app.sizeFormatted}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.72f))
                        )
                    }
                }

                AppActionPill(
                    appId = app.id,
                    installStatus = installStatus,
                    downloadState = downloadState,
                    onInstallOrDownload = onInstallOrDownload,
                    onOpen = onOpen,
                    onCancelDownload = onCancel
                )
            }
        }
    }
}

@Composable
fun AppListRowCard(
    app: AppListing,
    rank: Int? = null,
    installStatus: InstallStatus,
    downloadState: DownloadState,
    onClick: () -> Unit,
    onInstallOrDownload: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDownload = (downloadState as? DownloadState.Downloading)?.takeIf { it.appId == app.id }

    GlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rank != null) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (rank <= 3) AuroraCyan else TextTertiary,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.width(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            AppIconArtwork(app = app, size = 54.dp, cornerRadius = 16.dp)
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified",
                            tint = AuroraCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = app.tagline.ifBlank { app.developer },
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = AuroraAmber,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format("%.1f", app.rating),
                        style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary)
                    )
                    Text(
                        text = "  •  ${app.sizeFormatted}  •  ${app.downloadsFormatted}",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            AppActionPill(
                appId = app.id,
                installStatus = installStatus,
                downloadState = downloadState,
                onInstallOrDownload = onInstallOrDownload,
                onOpen = onOpen,
                onCancelDownload = onCancel
            )
        }

        if (activeDownload != null) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassLinearProgress(
                progress = if (activeDownload.progress >= 0f) activeDownload.progress else 0.5f,
                height = 5.dp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatBytes(activeDownload.bytesDownloaded)}" +
                        if (activeDownload.totalBytes > 0L) " / ${formatBytes(activeDownload.totalBytes)}" else "",
                    style = MaterialTheme.typography.labelSmall.copy(color = AuroraCyan)
                )
                Text(
                    text = formatSpeed(activeDownload.speedBytesPerSec),
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                )
            }
        }
    }
}
