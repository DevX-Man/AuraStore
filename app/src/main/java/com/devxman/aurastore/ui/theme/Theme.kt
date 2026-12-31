package com.devxman.aurastore.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = ObsidianVoid,
    secondary = AuroraIndigo,
    onSecondary = TextPrimary,
    tertiary = AuroraViolet,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = MidnightBase,
    onSurface = TextPrimary,
    surfaceVariant = DeepSlate,
    onSurfaceVariant = TextSecondary,
    error = AuroraRed,
    onError = ObsidianVoid,
    outline = GlassStrokeDim
)

@Composable
fun AuraStoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        typography = AuraTypography,
        content = content
    )
}
