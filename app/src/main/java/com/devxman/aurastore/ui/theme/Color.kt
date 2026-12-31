package com.devxman.aurastore.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianVoid = Color(0xFF050711)
val MidnightBase = Color(0xFF090E1E)
val DeepSlate = Color(0xFF10172F)

val AuroraCyan = Color(0xFF22D3EE)
val AuroraSky = Color(0xFF38BDF8)
val AuroraIndigo = Color(0xFF818CF8)
val AuroraViolet = Color(0xFFA855F7)
val AuroraRose = Color(0xFFF472B6)
val AuroraEmerald = Color(0xFF34D399)
val AuroraAmber = Color(0xFFFBBF24)
val AuroraRed = Color(0xFFFB7185)

val GlassWhiteHigh = Color(0x1EFFFFFF)
val GlassWhiteMid = Color(0x12FFFFFF)
val GlassWhiteLow = Color(0x08FFFFFF)
val GlassStrokeBright = Color(0x47FFFFFF)
val GlassStrokeDim = Color(0x14FFFFFF)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFB4C0D8)
val TextTertiary = Color(0xFF7B8AA8)

fun parseHexColor(hex: String, fallback: Color = AuroraCyan): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> fallback
        }
    }.getOrDefault(fallback)
}
