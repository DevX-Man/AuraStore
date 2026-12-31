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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.devxman.aurastore.data.model.AppCategory
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.data.model.DownloadState
import com.devxman.aurastore.data.model.InstallStatus
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.categoryIcon
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.AuroraRose
import com.devxman.aurastore.ui.theme.AuroraViolet
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import com.devxman.aurastore.ui.theme.TextTertiary

@Composable
fun SearchScreen(
    query: String,
    results: List<AppListing>,
    allApps: List<AppListing>,
    downloadState: DownloadState,
    getInstallStatus: (AppListing) -> InstallStatus,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppListing) -> Unit,
    onInstallOrDownload: (AppListing) -> Unit,
    onOpenApp: (AppListing) -> Unit,
    onCancelDownload: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "Explore & Search",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Frosted Glass Search Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.06f))
                            )
                        )
                        .border(
                            1.dp,
                            if (query.isNotBlank()) AuroraCyan.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = AuroraCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isBlank()) {
                            Text(
                                text = "Search apps, games, tools, developer…",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextTertiary)
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            cursorBrush = SolidColor(AuroraCyan),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onQueryChange("") }
                        )
                    }
                }
            }
        }

        if (query.isBlank()) {
            item {
                Text(
                    text = "Browse Categories",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            val categories = AppCategory.entries.filter { it != AppCategory.ALL }
            val accentPairs = listOf(
                AuroraCyan, AuroraViolet, AuroraRose, AuroraEmerald, AuroraIndigo, AuroraCyan, AuroraViolet
            )

            items(categories.chunked(2)) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEachIndexed { idx, cat ->
                        val color = accentPairs[(categories.indexOf(cat) + idx) % accentPairs.size]
                        val count = allApps.count { it.isPublished && it.category == cat }
                        GlassCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 20.dp,
                            tintColor = color,
                            contentPadding = PaddingValues(14.dp),
                            onClick = { onQueryChange(cat.label) }
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = cat.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "$count apps",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        item {
            Text(
                text = if (query.isBlank()) "All Published Apps" else "Results (${results.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        if (results.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Text(text = "No matching apps found", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try searching with a shorter keyword or category name.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(results, key = { it.id }) { app ->
                AppListRowCard(
                    app = app,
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
