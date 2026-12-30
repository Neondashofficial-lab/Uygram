package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UygramColorScheme = darkColorScheme(
    primary = TgBlue,
    onPrimary = TgDarkText,
    primaryContainer = TgActive,
    onPrimaryContainer = TgText,
    secondary = TgAmber,
    onSecondary = TgDarkText,
    secondaryContainer = TgHover,
    onSecondaryContainer = TgText,
    background = TgBg,
    onBackground = TgText,
    surface = TgPanel,
    onSurface = TgText,
    surfaceVariant = TgIn,
    onSurfaceVariant = TgMuted,
    outline = TgBorder,
    error = TgRoseText,
    errorContainer = TgRoseBg,
)

private val UygramShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun UygramTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UygramColorScheme,
        typography = UygramTypography,
        shapes = UygramShapes,
        content = content,
    )
}
