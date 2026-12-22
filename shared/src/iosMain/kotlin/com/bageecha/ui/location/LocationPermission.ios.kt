package com.bageecha.ui.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bageecha.platform.LocationBridge
import com.bageecha.platform.LocationStatus
import org.koin.compose.koinInject

@Composable
actual fun rememberLocationPermission(): LocationPermission {
    val bridge = koinInject<LocationBridge>()
    val permission = remember(bridge) { IosLocationPermission(bridge) }
    DisposableEffect(permission) {
        val listener = bridge.listenAuthorization { permission.status = it }
        onDispose { listener.remove() }
    }
    return permission
}

/** iOS shows its prompt once; after a "Don't Allow" only Settings can turn location on. */
private class IosLocationPermission(private val bridge: LocationBridge) : LocationPermission {
    var status by mutableStateOf(bridge.authorization())

    override val isGranted: Boolean get() = status == LocationStatus.GRANTED
    override val canAskPhone: Boolean get() = status == LocationStatus.NOT_ASKED

    override fun request() = bridge.requestPermission()

    override fun openSettings() = bridge.openSettings()
}
