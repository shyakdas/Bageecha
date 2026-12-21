package com.bageecha.feature.settings

import com.bageecha.feature.auth.data.FakeAuthRepository
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.plus.data.FakePlusRepository
import com.bageecha.feature.settings.data.InMemorySettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.TextSize
import com.bageecha.feature.settings.presentation.SettingsViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsViewModelTest : MainDispatcherTest() {
    private val auth = FakeAuthRepository()
    private val settings = InMemorySettingsRepository()

    private fun viewModel() = SettingsViewModel(settings, auth, FakeGardenRepository(), FakePlusRepository())

    @Test
    fun showsTheOwnerAndTheirGarden() = runTest {
        auth.signInWith(SignInMethod.Google)
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        assertEquals("Ruchira", vm.uiState.value.owner?.name)
        assertEquals(500, vm.uiState.value.plantCount)
    }

    @Test
    fun changesAreSaved() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onTextSize(TextSize.Largest)
        vm.onNotifications(false)
        vm.onToggleOwnKey()
        advanceUntilIdle()

        val saved = settings.settings.value
        assertEquals(TextSize.Largest, saved.textSize)
        assertFalse(saved.notificationsOn)
        assertTrue(saved.ownAiKeyAdded)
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
        auth.signInWith(SignInMethod.Phone)
        val vm = viewModel()
        vm.onSignOut()
        vm.signedOut.first()
        assertNull(auth.owner.value)
    }
}
