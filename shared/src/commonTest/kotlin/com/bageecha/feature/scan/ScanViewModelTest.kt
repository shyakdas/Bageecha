package com.bageecha.feature.scan

import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.ScriptedAssistant
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScanViewModelTest : MainDispatcherTest() {
    @Test
    fun withoutTheModelTheScreenSaysComingSoon() = runTest {
        val vm = ScanViewModel(assistant = null)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAvailable)
        assertNull(vm.uiState.value.result)
    }

    @Test
    fun checkRunsToAResult() = runTest {
        val vm = ScanViewModel(ScriptedAssistant())
        assertTrue(vm.uiState.value.isChecking)
        advanceUntilIdle()

        assertEquals(100, vm.uiState.value.progress)
        assertEquals(ScriptedAssistant.CONFIDENCE, vm.uiState.value.result?.confidencePercent)
    }

    @Test
    fun changingModeStartsAgain() = runTest {
        val vm = ScanViewModel(ScriptedAssistant())
        advanceUntilIdle()
        vm.onModeSelected(ScanMode.Identify)
        assertNull(vm.uiState.value.result)

        advanceUntilIdle()
        assertEquals(false, vm.uiState.value.result?.needsCare)
    }

    @Test
    fun flashToggles() {
        val vm = ScanViewModel(assistant = null)
        vm.onToggleFlash()
        assertTrue(vm.uiState.value.flashOn)
    }
}
