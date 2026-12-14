package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FleeFortDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = SlateBackground,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = TacticalAmber,
    onSecondary = SlateBackground,
    secondaryContainer = TacticalAmberDim,
    onSecondaryContainer = TextPrimary,
    tertiary = RarityEpic,
    onTertiary = TextPrimary,
    background = SlateBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

private val FleeFortShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun FleeFortTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FleeFortDarkScheme,
        typography = FleeFortTypography,
        shapes = FleeFortShapes,
        content = content
    )
}
