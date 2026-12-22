package com.bageecha.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bageecha.feature.settings.domain.ThemeMode

@Composable
actual fun SystemAppearance(
    mode: ThemeMode,
    dark: Boolean,
) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(activity, mode, dark) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
