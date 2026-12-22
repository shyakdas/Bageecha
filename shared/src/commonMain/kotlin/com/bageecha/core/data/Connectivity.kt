package com.bageecha.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Whether the phone can reach the internet right now. */
interface NetworkMonitor {
    val isOnline: StateFlow<Boolean>
}

/**
 * Changes the cloud refused (for example after a sign-out on another phone). Changes made offline
 * are not failures: they wait on the phone and sync later, also from the background.
 */
interface SaveProblems {
    /** Emits each time a change could not be saved to the cloud. */
    val failures: Flow<Unit>

    /** Sends the refused changes again. */
    fun retry()
}
