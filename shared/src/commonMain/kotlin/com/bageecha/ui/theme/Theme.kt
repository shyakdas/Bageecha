package com.bageecha.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.bageecha.feature.settings.domain.ThemeMode

private fun BageechaPalette.colorScheme(): ColorScheme {
    val scheme = if (isDark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = forestFill,
        onPrimary = Color.White,
        primaryContainer = leafWash,
        onPrimaryContainer = forest,
        secondary = leaf,
        onSecondary = Color.White,
        secondaryContainer = Lime,
        onSecondaryContainer = OnLime,
        tertiary = care,
        onTertiary = OnLime,
        tertiaryContainer = careWash,
        onTertiaryContainer = careInk,
        background = paper,
        onBackground = ink,
        surface = card,
        onSurface = ink,
        surfaceVariant = paper,
        onSurfaceVariant = inkSoft,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        outline = outline,
        outlineVariant = line,
        error = danger,
    )
}

/** Whether the app shows the dark theme for this [ThemeMode]: the phone's choice unless set by hand. */
@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/** Bageecha's garden theme, light or dark. */
@Composable
fun BageechaTheme(
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (dark) DarkPalette else LightPalette
    // Set before the screens below read the colour names, so this frame already draws in the theme.
    if (ActivePalette.current != palette) ActivePalette.current = palette
    MaterialTheme(
        colorScheme = palette.colorScheme(),
        typography = bageechaTypography(),
    ) {
        // Text takes the colour of what it sits on, so it reads as white on deep green buttons and
        // cards; on the paper background it falls back to ink.
        CompositionLocalProvider(LocalContentColor provides palette.ink, content = content)
    }
}
