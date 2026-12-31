package com.devxman.aurastore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.devxman.aurastore.data.model.AppCategory
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.parseHexColor

fun categoryIcon(category: AppCategory): ImageVector = when (category) {
    AppCategory.ALL -> Icons.Rounded.Apps
    AppCategory.TOOLS -> Icons.Rounded.Build
    AppCategory.GAMES -> Icons.Rounded.SportsEsports
    AppCategory.MEDIA -> Icons.Rounded.PlayCircle
    AppCategory.PRODUCTIVITY -> Icons.Rounded.EditNote
    AppCategory.SOCIAL -> Icons.Rounded.Group
    AppCategory.UTILITIES -> Icons.Rounded.Widgets
    AppCategory.DEV -> Icons.Rounded.Code
}

@Composable
fun AppIconArtwork(
    app: AppListing,
    size: Dp = 56.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val startColor = parseHexColor(app.accentStartHex, AuroraCyan)
    val endColor = parseHexColor(app.accentEndHex, AuroraIndigo)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (app.iconUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = app.iconUrl,
                contentDescription = app.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { FallbackIconGlyph(app, size) },
                loading = { FallbackIconGlyph(app, size) }
            )
        } else {
            FallbackIconGlyph(app, size)
        }
    }
}

@Composable
private fun FallbackIconGlyph(app: AppListing, size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.25f), Color.Transparent)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val initials = app.name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(1)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "A" }
        if (size >= 44.dp) {
            Icon(
                imageVector = categoryIcon(app.category),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.50f)
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GlassScreenshotPlaceholder(
    app: AppListing,
    index: Int,
    modifier: Modifier = Modifier
) {
    val start = parseHexColor(app.accentStartHex, AuroraCyan)
    val end = parseHexColor(app.accentEndHex, AuroraIndigo)
    val labels = listOf("Fluid Glass Home", "Smart Controls", "Ultra-Fast Engine")
    val label = labels[index % labels.size]

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    when (index % 3) {
                        0 -> listOf(start.copy(alpha = 0.55f), end.copy(alpha = 0.35f), Color(0xFF0A0F22))
                        1 -> listOf(end.copy(alpha = 0.55f), Color(0xFF141B38), start.copy(alpha = 0.30f))
                        else -> listOf(Color(0xFF0D142B), start.copy(alpha = 0.45f), end.copy(alpha = 0.45f))
                    }
                )
            )
            .border(
                1.dp,
                Color.White.copy(alpha = 0.22f),
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Icon(
            imageVector = categoryIcon(app.category),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.TopEnd)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}
