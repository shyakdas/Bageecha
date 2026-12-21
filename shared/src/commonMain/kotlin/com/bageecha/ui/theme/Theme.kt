package com.bageecha.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val BageechaColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = LeafWash,
    onPrimaryContainer = Forest,
    secondary = Leaf,
    onSecondary = Color.White,
    secondaryContainer = Lime,
    onSecondaryContainer = Forest,
    tertiary = Care,
    onTertiary = Forest,
    tertiaryContainer = CareWash,
    onTertiaryContainer = CareInk,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Paper,
    onSurfaceVariant = InkSoft,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    outline = Outline,
    outlineVariant = Line,
    error = Danger,
)

/** Bageecha's light garden theme. A dark theme is planned once the screens are signed off. */
@Composable
fun BageechaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BageechaColors,
        typography = bageechaTypography(),
    ) {
        // Text takes the colour of what it sits on, so it reads as white on deep green buttons and
        // cards; on the paper background it falls back to ink.
        CompositionLocalProvider(LocalContentColor provides Ink, content = content)
    }
}
