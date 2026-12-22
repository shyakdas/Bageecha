package com.bageecha.feature.appupdate

import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.config.RemoteText
import com.bageecha.feature.appupdate.data.RemoteConfigSoftUpdateController
import com.bageecha.feature.appupdate.domain.CheckForceUpdateUseCase
import com.bageecha.feature.appupdate.domain.InstalledAppInfo
import com.bageecha.feature.appupdate.domain.NoSoftUpdates
import com.bageecha.feature.appupdate.domain.RequiredUpdate
import com.bageecha.feature.appupdate.domain.SoftUpdateState
import com.bageecha.feature.appupdate.presentation.AppUpdateViewModel
import com.bageecha.testing.FakeFeatureFlags
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppUpdateTest : MainDispatcherTest() {
    private val android = InstalledAppInfo.android(versionName = "1.2.0", versionCode = 12)

    @Test
    fun theDefaultNeverBlocks() {
        assertNull(CheckForceUpdateUseCase(FakeFeatureFlags(), android)())
    }

    @Test
    fun aBuildBelowTheMinimumMustUpdate() {
        val flags = FakeFeatureFlags(numbers = mutableMapOf(RemoteNumber.MinSupportedVersionCodeAndroid to 13L))

        assertEquals(RequiredUpdate(RemoteText.StoreUrlAndroid.defaultValue), CheckForceUpdateUseCase(flags, android)())
    }

    @Test
    fun theMinimumItselfIsStillSupported() {
        val flags = FakeFeatureFlags(numbers = mutableMapOf(RemoteNumber.MinSupportedVersionCodeAndroid to 12L))

        assertNull(CheckForceUpdateUseCase(flags, android)())
    }

    @Test
    fun iosWithoutAStoreLinkStillBlocksButOffersNoButton() {
        val ios = InstalledAppInfo.ios(versionName = "1.0", versionCode = 3)
        val flags = FakeFeatureFlags(numbers = mutableMapOf(RemoteNumber.MinSupportedVersionCodeIos to 4L))

        assertEquals(RequiredUpdate(storeUrl = null), CheckForceUpdateUseCase(flags, ios)())
    }

    @Test
    fun freshRemoteValuesCanBlockAfterLaunch() = runTest(dispatcher) {
        val flags = FakeFeatureFlags()
        flags.onRefresh = { flags.numbers[RemoteNumber.MinSupportedVersionCodeAndroid] = 99L }
        val analytics = RecordingAnalyticsTracker()
        val viewModel = AppUpdateViewModel(CheckForceUpdateUseCase(flags, android), flags, NoSoftUpdates, analytics)

        assertNull(viewModel.requiredUpdate.value)
        advanceUntilIdle()
        assertEquals(1, flags.refreshes)
        assertEquals(RemoteText.StoreUrlAndroid.defaultValue, viewModel.requiredUpdate.value?.storeUrl)

        viewModel.onForceUpdateShown()
        viewModel.onForceUpdateShown()
        viewModel.onForceUpdateTapped()
        assertEquals(listOf("force_update_shown", "force_update_tapped"), analytics.names)
    }

    @Test
    fun iosOffersTheAppStoreWhenANewerBuildIsOut() {
        val flags = FakeFeatureFlags(
            numbers = mutableMapOf(RemoteNumber.LatestVersionCodeIos to 5L),
            texts = mutableMapOf(RemoteText.StoreUrlIos to "https://apps.apple.com/app/id1"),
        )
        val controller = RemoteConfigSoftUpdateController(flags, installedVersionCode = 4)

        controller.check()
        assertEquals(SoftUpdateState.Available("https://apps.apple.com/app/id1"), controller.state.value)

        controller.dismiss()
        controller.check()
        assertEquals(SoftUpdateState.None, controller.state.value)
    }

    @Test
    fun iosOffersNothingWithoutAStoreLink() {
        val flags = FakeFeatureFlags(numbers = mutableMapOf(RemoteNumber.LatestVersionCodeIos to 5L))
        val controller = RemoteConfigSoftUpdateController(flags, installedVersionCode = 4)

        controller.check()
        assertEquals(SoftUpdateState.None, controller.state.value)
    }
}
