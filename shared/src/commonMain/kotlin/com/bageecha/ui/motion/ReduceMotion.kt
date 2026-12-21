package com.bageecha.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** True when the person asked the phone to cut down on animation (Android animator scale 0, iOS Reduce Motion). */
@Composable
expect fun systemReduceMotion(): Boolean

/** Set once at the app root; snapshot tests set it to true so frames are stable. */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun motionEnabled(): Boolean = !LocalReduceMotion.current
