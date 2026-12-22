package com.bageecha.ui.theme

import androidx.compose.runtime.Composable
import com.bageecha.feature.settings.domain.ThemeMode

/**
 * Matches the phone's own chrome to the app theme: status and navigation bar icons on Android, the
 * window's light or dark style (and so the status bar) on iOS.
 */
@Composable
expect fun SystemAppearance(
    mode: ThemeMode,
    dark: Boolean,
)
