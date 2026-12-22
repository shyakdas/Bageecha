package com.bageecha.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A main tab to open from outside the screens, such as a tapped reminder notification. */
object TabRequests {
    private val pending = MutableStateFlow<MainTab?>(null)

    /** The tab waiting to be opened, or null. */
    val requested: StateFlow<MainTab?> = pending.asStateFlow()

    fun request(tab: MainTab) {
        pending.value = tab
    }

    /** Called once the tab is open. */
    fun handled() {
        pending.value = null
    }
}
