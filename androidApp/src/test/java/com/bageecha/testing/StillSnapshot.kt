package com.bageecha.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import app.cash.paparazzi.Paparazzi
import com.bageecha.ui.motion.LocalReduceMotion
import com.bageecha.ui.theme.BageechaTheme

/**
 * Snapshots [content] the way a preview renders it: inspection mode and reduced motion on, so
 * entrance animations render their final frame. Paparazzi does not set LocalInspectionMode itself.
 * [dark] draws it in the dark theme.
 */
fun Paparazzi.stillSnapshot(
    name: String? = null,
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    snapshot(name = name) {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalReduceMotion provides true,
        ) {
            BageechaTheme(dark = dark, content = content)
        }
    }
}
