package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NothingDarkColorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2A0A0C),
    onPrimaryContainer = Color.White,
    secondary = NothingSurface2,
    onSecondary = NothingTextPrimary,
    secondaryContainer = NothingSurface2,
    onSecondaryContainer = NothingTextPrimary,
    background = NothingCanvas,
    onBackground = NothingTextPrimary,
    surface = NothingSurface1,
    onSurface = NothingTextPrimary,
    tertiary = NothingRed,
    surfaceVariant = NothingSurface2,
    onSurfaceVariant = NothingTextSecondary,
    surfaceContainerLowest = NothingCanvas,
    surfaceContainerLow = NothingSurface1,
    surfaceContainer = NothingSurface1,
    surfaceContainerHigh = NothingSurface2,
    surfaceContainerHighest = Color(0xFF242426),
    outline = NothingBorder,
    outlineVariant = Color(0xFF1F1F22)
)

private val NothingShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NothingDarkColorScheme,
        typography = Typography,
        shapes = NothingShapes,
        content = content
    )
}
