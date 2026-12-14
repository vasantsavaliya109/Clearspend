package com.vasant.clearspend.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClearSpendLightColorScheme = lightColorScheme(
    primary = ClearSpendColors.SoftIndigo,
    onPrimary = ClearSpendColors.PureWhite,
    primaryContainer = ClearSpendColors.Lavender,
    onPrimaryContainer = ClearSpendColors.DeepIndigo,
    secondary = ClearSpendColors.NavyInk,
    onSecondary = ClearSpendColors.PureWhite,
    secondaryContainer = ClearSpendColors.SurfaceWarm,
    onSecondaryContainer = ClearSpendColors.NavyInk,
    tertiary = ClearSpendColors.SoftRose,
    onTertiary = ClearSpendColors.NavyInk,
    tertiaryContainer = ClearSpendColors.RoseTint,
    onTertiaryContainer = ClearSpendColors.DeepRose,
    background = ClearSpendColors.WarmIvory,
    onBackground = ClearSpendColors.NavyInk,
    surface = ClearSpendColors.PureWhite,
    onSurface = ClearSpendColors.NavyInk,
    surfaceVariant = ClearSpendColors.SurfaceWarm,
    onSurfaceVariant = ClearSpendColors.NeutralGrey,
    outline = ClearSpendColors.BorderSand,
    outlineVariant = ClearSpendColors.Lavender,
    error = ClearSpendColors.DeepRose,
    onError = ClearSpendColors.PureWhite,
    errorContainer = ClearSpendColors.RoseTint,
    onErrorContainer = ClearSpendColors.DeepRose
)

val ClearSpendShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * ClearSpend strictly enforces Light Theme only with the Warm Ivory + Soft Indigo + Navy Ink palette.
 */
@Composable
fun ClearSpendTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClearSpendLightColorScheme,
        typography = ClearSpendTypography,
        shapes = ClearSpendShapes,
        content = content
    )
}
