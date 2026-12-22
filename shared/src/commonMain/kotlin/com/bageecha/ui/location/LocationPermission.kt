package com.bageecha.ui.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** Whether Bageecha may read the phone's rough location, and how to ask for it. Values are Compose state. */
@Stable
interface LocationPermission {
    val isGranted: Boolean

    /**
     * True while the phone's own permission prompt can still be shown. Android stops showing it
     * after two refusals, iOS after one; then only the app's page in Settings can allow it.
     */
    val canAskPhone: Boolean

    /** Shows the phone's own prompt for approximate location. */
    fun request()

    /** Opens Bageecha's page in the phone's Settings. */
    fun openSettings()
}

/** The location permission, kept up to date (also after a visit to Settings). */
@Composable
expect fun rememberLocationPermission(): LocationPermission
