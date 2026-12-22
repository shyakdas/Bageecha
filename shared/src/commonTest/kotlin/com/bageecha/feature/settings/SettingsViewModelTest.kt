package com.bageecha.feature.settings

import com.bageecha.feature.plus.data.FirestorePlusRepository
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.TextSize
import com.bageecha.feature.settings.domain.ThemeMode
import com.bageecha.feature.settings.presentation.SettingsViewModel
import com.bageecha.feature.tips.data.StoredTipsRepository
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val phone = MemoryKeyValueStore()
    private val settings = StoredSettingsRepository(phone)
    private val tips = StoredTipsRepository(phone)

    private fun viewModel() = SettingsViewModel(
        settings,
        auth,
        testGarden(store, auth),
        FirestorePlusRepository(store, auth, FixedClock),
        tips,
    )

    @Test
    fun showsTheOwnerAndTheirGarden() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        assertEquals("Asha", vm.uiState.value.owner?.name)
        assertEquals(3, vm.uiState.value.plantCount)
        assertFalse(vm.uiState.value.isPlus)
    }

    @Test
    fun changesAreSavedOnThePhone() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onTextSize(TextSize.Largest)
        vm.onNotifications(false)
        advanceUntilIdle()

        val reopened = StoredSettingsRepository(phone).settings.value
        assertEquals(TextSize.Largest, reopened.textSize)
        assertFalse(reopened.notificationsOn)
    }

    @Test
    fun pickingALanguageClosesTheSheet() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onOpenLanguages()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showLanguageSheet)

        vm.onLanguagePicked(AppLanguage.Bengali)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showLanguageSheet)
        assertEquals(AppLanguage.Bengali, vm.uiState.value.settings.language)
    }

    @Test
    fun signOutClearsTheOwner() = runTest {
        val vm = viewModel()
        vm.onSignOut()
        vm.signedOut.first()
        assertNull(auth.owner.value)
    }

    @Test
    fun pickingAThemeSavesItAndClosesTheSheet() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        assertEquals(ThemeMode.System, vm.uiState.value.settings.themeMode)
        vm.onOpenThemes()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showThemeSheet)
        assertFalse(vm.uiState.value.showLanguageSheet)

        vm.onThemePicked(ThemeMode.Dark)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showThemeSheet)
        assertEquals(ThemeMode.Dark, vm.uiState.value.settings.themeMode)
    }

    @Test
    fun showTipsAgainStartsTheGuideOver() = runTest {
        tips.markDone(TipStep.AddPlant)
        tips.finish()
        val vm = viewModel()
        vm.onShowTipsAgain()

        val reopened = StoredTipsRepository(phone).progress.value
        assertTrue(reopened.started)
        assertFalse(reopened.finished)
        assertTrue(reopened.done.isEmpty())
    }
}
