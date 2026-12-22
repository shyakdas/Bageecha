package com.bageecha.feature.appupdate.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.config.FeatureFlags
import com.bageecha.feature.appupdate.domain.CheckForceUpdateUseCase
import com.bageecha.feature.appupdate.domain.RequiredUpdate
import com.bageecha.feature.appupdate.domain.SoftUpdateController
import com.bageecha.feature.appupdate.domain.SoftUpdateState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Both kinds of update for the app root: the blocking "Update Bageecha" screen when Remote Config says
 * this build is too old ([requiredUpdate]), and the "new version" banner otherwise ([softUpdate]).
 * Decides first from the values already on the phone, then again once fresh ones arrive.
 */
class AppUpdateViewModel(
    private val checkForceUpdate: CheckForceUpdateUseCase,
    private val featureFlags: FeatureFlags,
    private val softUpdates: SoftUpdateController,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val required = MutableStateFlow(checkForceUpdate())
    val requiredUpdate: StateFlow<RequiredUpdate?> = required.asStateFlow()
    val softUpdate: StateFlow<SoftUpdateState> = softUpdates.state

    private var forceShownLogged = false
    private var softShownLogged = false

    init {
        softUpdates.check()
        viewModelScope.launch {
            refreshRemoteSettings()
            required.value = checkForceUpdate()
            softUpdates.check()
        }
    }

    /** The blocking screen appeared; logged once per launch. */
    fun onForceUpdateShown() {
        if (forceShownLogged) return
        forceShownLogged = true
        analytics.logEvent(AnalyticsEvent.ForceUpdateShown)
    }

    fun onForceUpdateTapped() = analytics.logEvent(AnalyticsEvent.ForceUpdateTapped)

    /** The banner first appeared; logged once per launch. */
    fun onSoftUpdateShown() {
        if (softShownLogged) return
        softShownLogged = true
        analytics.logEvent(AnalyticsEvent.SoftUpdateShown)
    }

    fun onSoftUpdate() {
        analytics.logEvent(AnalyticsEvent.SoftUpdateAccepted)
        softUpdates.startUpdate()
    }

    fun onSoftUpdateRestart() {
        analytics.logEvent(AnalyticsEvent.SoftUpdateRestarted)
        softUpdates.completeUpdate()
    }

    fun onSoftUpdateLater() {
        analytics.logEvent(AnalyticsEvent.SoftUpdateLater)
        softUpdates.dismiss()
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun refreshRemoteSettings() {
        try {
            featureFlags.refresh()
        } catch (exception: CancellationException) {
            throw exception
        } catch (expected: Exception) {
            // Offline or throttled: the values already on the phone stay in use.
        }
    }
}
