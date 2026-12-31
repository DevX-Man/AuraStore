package com.devxman.aurastore.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devxman.aurastore.data.model.DownloadState
import com.devxman.aurastore.data.model.InstallStatus
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.AuroraRose
import com.devxman.aurastore.ui.theme.AuroraViolet
import com.devxman.aurastore.ui.theme.GlassStrokeBright
import com.devxman.aurastore.ui.theme.GlassStrokeDim
import com.devxman.aurastore.ui.theme.GlassWhiteHigh
import com.devxman.aurastore.ui.theme.GlassWhiteLow
import com.devxman.aurastore.ui.theme.GlassWhiteMid
import com.devxman.aurastore.ui.theme.MidnightBase
import com.devxman.aurastore.ui.theme.ObsidianVoid
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-accelerated animated aurora backdrop behind frosted glass surfaces.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, MidnightBase, Color(0xFF060917))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val orb1 = Offset(
                x = w * (0.20f + 0.10f * cos(phase)),
                y = h * (0.14f + 0.06f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraCyan.copy(alpha = 0.24f), Color.Transparent),
                    center = orb1,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = orb1
            )

            val orb2 = Offset(
                x = w * (0.82f + 0.09f * sin(phase * 0.8f)),
                y = h * (0.32f + 0.08f * cos(phase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraViolet.copy(alpha = 0.22f), Color.Transparent),
                    center = orb2,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = orb2
            )

            val orb3 = Offset(
                x = w * (0.30f + 0.14f * sin(phase * 1.1f)),
                y = h * (0.82f + 0.07f * cos(phase * 0.9f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraIndigo.copy(alpha = 0.19f), Color.Transparent),
                    center = orb3,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = orb3
            )

            val orb4 = Offset(
                x = w * (0.84f - 0.08f * cos(phase)),
                y = h * (0.88f - 0.05f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraRose.copy(alpha = 0.12f), Color.Transparent),
                    center = orb4,
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = orb4
            )
        }
        content()
    }
}

/**
 * Primary translucent frosted-glass container with specular hairline border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    borderAccent: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "glass_scale"
    )

    val fillBrush = remember(tintColor) {
        if (tintColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = 0.18f),
                    GlassWhiteMid,
                    GlassWhiteLow
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    GlassWhiteHigh,
                    GlassWhiteMid,
                    GlassWhiteLow
                )
            )
        }
    }

    val borderBrush = remember(borderAccent) {
        Brush.linearGradient(
            colors = listOf(
                borderAccent?.copy(alpha = 0.55f) ?: GlassStrokeBright,
                borderAccent?.copy(alpha = 0.16f) ?: Color(0x20818CF8),
                GlassStrokeDim
            )
        )
    }

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(fillBrush)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .let { mod ->
            if (onClick != null) {
                mod.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else mod
        }
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = AuroraCyan,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(
            listOf(accentColor.copy(alpha = 0.34f), AuroraIndigo.copy(alpha = 0.28f))
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
        )
    }
    val borderColor = if (selected) accentColor.copy(alpha = 0.72f) else GlassStrokeDim

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else accentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                color = if (selected) Color.White else TextSecondary
            ),
            maxLines = 1
        )
    }
}

@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    gradientColors: List<Color> = listOf(AuroraCyan, AuroraIndigo)
) {
    val shape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "btn_scale"
    )

    val alpha = if (enabled) 1f else 0.42f

    Row(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(shape)
            .background(Brush.horizontalGradient(gradientColors))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f))
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = ObsidianVoid,
                strokeWidth = 2.4.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ObsidianVoid,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ObsidianVoid
            ),
            maxLines = 1
        )
    }
}

@Composable
fun GlassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    accentColor: Color = TextPrimary
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = if (enabled) 0.09f else 0.04f))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.22f else 0.10f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                color = accentColor
            ),
            maxLines = 1
        )
    }
}

/**
 * Compact Play Store-style install/download/open/update pill used inside list cards & hero cards.
 */
@Composable
fun AppActionPill(
    appId: String,
    installStatus: InstallStatus,
    downloadState: DownloadState,
    onInstallOrDownload: () -> Unit,
    onOpen: () -> Unit,
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPreparing = downloadState is DownloadState.Preparing && downloadState.appId == appId
    val downloading = downloadState as? DownloadState.Downloading
    val isDownloadingThis = downloading != null && downloading.appId == appId
    val isReady = downloadState is DownloadState.ReadyToInstall && downloadState.appId == appId

    val shape = RoundedCornerShape(50)

    when {
        isPreparing -> {
            Row(
                modifier = modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(AuroraCyan.copy(alpha = 0.18f))
                    .border(1.dp, AuroraCyan.copy(alpha = 0.5f), shape)
                    .clickable(onClick = onCancelDownload)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = AuroraCyan,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Connect…",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary)
                )
            }
        }

        isDownloadingThis -> {
            val pct = if (downloading!!.progress >= 0f) (downloading.progress * 100).toInt() else -1
            Row(
                modifier = modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(AuroraCyan.copy(alpha = 0.16f))
                    .border(1.dp, AuroraCyan.copy(alpha = 0.65f), shape)
                    .clickable(onClick = onCancelDownload)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pct >= 0) {
                    CircularProgressIndicator(
                        progress = { downloading.progress },
                        modifier = Modifier.size(16.dp),
                        color = AuroraCyan,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeWidth = 2.2.dp,
                        strokeCap = StrokeCap.Round
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AuroraCyan,
                        strokeWidth = 2.2.dp
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (pct >= 0) "$pct%" else "Saving",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cancel",
                    tint = TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        isReady -> {
            Row(
                modifier = modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(AuroraEmerald, AuroraCyan)))
                    .clickable(onClick = onInstallOrDownload)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.InstallMobile,
                    contentDescription = null,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Install",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = ObsidianVoid,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        installStatus == InstallStatus.INSTALLED -> {
            Row(
                modifier = modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, AuroraEmerald.copy(alpha = 0.55f), shape)
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = AuroraEmerald,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = AuroraEmerald,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        installStatus == InstallStatus.UPDATE_AVAILABLE -> {
            Row(
                modifier = modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(AuroraIndigo, AuroraCyan)))
                    .clickable(onClick = onInstallOrDownload)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Update,
                    contentDescription = null,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Update",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = ObsidianVoid,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        else -> {
            Row(
                modifier = modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(AuroraCyan, AuroraIndigo)))
                    .clickable(onClick = onInstallOrDownload)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Get",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = ObsidianVoid,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    color: Color = AuroraCyan,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.48f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
        )
    }
}

@Composable
fun GlassLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    colors: List<Color> = listOf(AuroraCyan, AuroraIndigo, AuroraViolet)
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "linear_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(colors))
        )
    }
}
