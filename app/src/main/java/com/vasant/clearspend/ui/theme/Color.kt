package com.vasant.clearspend.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ClearSpend Editorial Light Palette.
 * Strict rules: Light theme only. Zero green anywhere in the app.
 */
object ClearSpendColors {
    val WarmIvory = Color(0xFFF8F6F1)
    val PureWhite = Color(0xFFFFFFFF)
    val SoftIndigo = Color(0xFF6658B5)
    val DeepIndigo = Color(0xFF4A3D94)
    val Lavender = Color(0xFFECE8FA)
    val LavenderSoft = Color(0xFFF5F3FC)
    val SoftRose = Color(0xFFE9A5A5)
    val DeepRose = Color(0xFFC25963)
    val RoseTint = Color(0xFFFDF1F1)
    val WarmAmber = Color(0xFFD99B4E)
    val AmberTint = Color(0xFFFEF6EA)
    val NavyInk = Color(0xFF29364D)
    val NeutralGrey = Color(0xFF8A8A95)
    val BorderSand = Color(0xFFE7E3DC)
    val SurfaceWarm = Color(0xFFF2EFE8)
    val ScrimInk = Color(0x6629364D)

    // Chart palette — curated indigo, plum, amber, slate, and rose tones (strictly no green)
    val ChartPalette = listOf(
        Color(0xFF6658B5), // Soft Indigo
        Color(0xFFC25963), // Deep Rose
        Color(0xFFD99B4E), // Warm Amber
        Color(0xFF29364D), // Navy Ink
        Color(0xFF8C5E8A), // Plum
        Color(0xFF5A6FA8), // Slate Blue
        Color(0xFFE9A5A5), // Soft Rose
        Color(0xFF9B7AB8), // Amethyst
        Color(0xFFB87A52), // Terracotta
        Color(0xFF6C7AA1)  // Steel Lavender
    )
}
