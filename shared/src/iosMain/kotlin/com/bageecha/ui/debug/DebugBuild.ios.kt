package com.bageecha.ui.debug

import androidx.compose.runtime.Composable
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

@OptIn(ExperimentalNativeApi::class)
@Composable
actual fun rememberIsDebugBuild(): Boolean = Platform.isDebugBinary
