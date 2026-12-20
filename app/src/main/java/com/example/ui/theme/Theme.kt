package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TexvaCobalt,
    onPrimary = Color.White,
    primaryContainer = TexvaCobaltContainerLight,
    onPrimaryContainer = TexvaOnCobaltContainerLight,
    secondary = TexvaAmber,
    onSecondary = Color.White,
    secondaryContainer = TexvaAmberContainerLight,
    onSecondaryContainer = TexvaOnAmberContainerLight,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = TexvaErrorLight,
    onError = Color.White,
    errorContainer = TexvaErrorContainerLight,
    onErrorContainer = TexvaErrorLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = TexvaCobaltDark,
    onPrimary = Color(0xFF002A6B),
    primaryContainer = TexvaCobaltContainerDark,
    onPrimaryContainer = TexvaOnCobaltContainerDark,
    secondary = TexvaAmberDark,
    onSecondary = Color(0xFF472100),
    secondaryContainer = TexvaAmberContainerDark,
    onSecondaryContainer = TexvaOnAmberContainerDark,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = Color(0xFF0B0D11),
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = TexvaErrorDark,
    onError = Color(0xFF601410),
    errorContainer = TexvaErrorContainerDark,
    onErrorContainer = Color(0xFFFECDCA),
)

val TexvaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun TexvaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TexvaTypography,
        shapes = TexvaShapes,
        content = content,
    )
}
