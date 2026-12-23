package com.bageecha.ui.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** True in debug builds (Android debuggable APKs, iOS Debug), false in store builds. */
@Composable
expect fun rememberIsDebugBuild(): Boolean

/**
 * Set at the app root from [rememberIsDebugBuild]. When true, screens show developer details such as
 * the real error behind an AI failure. Previews and snapshot tests leave it false.
 */
val LocalShowDebugDetails = staticCompositionLocalOf { false }
