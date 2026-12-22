package com.bageecha.feature.appupdate.data

import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.config.RemoteText
import com.bageecha.feature.appupdate.domain.SoftUpdateController
import com.bageecha.feature.appupdate.domain.SoftUpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Soft update for iOS, which has no in-app update API: when Remote Config's
 * `latest_version_code_ios` is above this build, offer the App Store page from `store_url_ios`.
 * Without a store link there is nothing to open, so nothing is offered.
 */
class RemoteConfigSoftUpdateController(
    private val featureFlags: FeatureFlags,
    private val installedVersionCode: Int,
    private val latestVersionCode: RemoteNumber = RemoteNumber.LatestVersionCodeIos,
    private val storeUrl: RemoteText = RemoteText.StoreUrlIos,
) : SoftUpdateController {
    private val mutableState = MutableStateFlow<SoftUpdateState>(SoftUpdateState.None)
    override val state: StateFlow<SoftUpdateState> = mutableState.asStateFlow()

    private var dismissed = false

    override fun check() {
        if (dismissed) return
        val latest = featureFlags.number(latestVersionCode)
        val url = featureFlags.text(storeUrl).trim()
        mutableState.value = if (installedVersionCode < latest && url.isNotEmpty()) {
            SoftUpdateState.Available(storeUrl = url)
        } else {
            SoftUpdateState.None
        }
    }

    /** The banner opens the store link itself; hide the offer while the gardener is away. */
    override fun startUpdate() {
        mutableState.value = SoftUpdateState.None
    }

    override fun completeUpdate() = Unit

    override fun dismiss() {
        dismissed = true
        mutableState.value = SoftUpdateState.None
    }
}
