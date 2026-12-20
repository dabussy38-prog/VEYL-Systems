package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CadenceDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = DeepVioletContainer,
    onPrimaryContainer = SoftViolet,
    secondary = CobaltBlue,
    onSecondary = Color.White,
    secondaryContainer = DeepBlueContainer,
    onSecondaryContainer = SkyBlue,
    tertiary = CyanAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimaryDark,
    surface = CharcoalBase,
    onSurface = TextPrimaryDark,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalBase,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalBorder,
    outline = CharcoalBorder,
    outlineVariant = Color(0xFF1F2437),
    error = CoralRed,
    onError = Color.White
)

private val CadenceLightColorScheme = lightColorScheme(
    primary = LightViolet,
    onPrimary = Color.White,
    primaryContainer = LightVioletContainer,
    onPrimaryContainer = LightViolet,
    secondary = LightBlue,
    onSecondary = Color.White,
    secondaryContainer = LightBlueContainer,
    onSecondaryContainer = LightBlue,
    tertiary = CyanAccent,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceElevated,
    surfaceContainerHighest = LightBorder,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = CoralRed,
    onError = Color.White
)

val CadenceShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CadenceTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CadenceDarkColorScheme else CadenceLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CadenceTypography,
        shapes = CadenceShapes,
        content = content
    )
}
