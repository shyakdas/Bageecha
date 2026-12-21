package com.bageecha.feature.scan

import com.bageecha.feature.assistant.data.FakeCareAssistant
import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.testing.MainDispatcherTest
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScanViewModelTest : MainDispatcherTest() {
    @Test
    fun checkRunsToAResult() = runTest {
        val vm = ScanViewModel(FakeCareAssistant())
        advanceTimeBy(500)
        assertTrue(vm.uiState.value.isChecking)
        assertTrue(vm.uiState.value.progress in 1..99)

        advanceUntilIdle()
        val result = vm.uiState.value.result
        assertEquals(100, vm.uiState.value.progress)
        assertEquals(92, result?.confidencePercent)
        assertTrue(result?.needsCare == true)
    }

    @Test
    fun changingModeStartsAgain() = runTest {
        val vm = ScanViewModel(FakeCareAssistant())
        advanceUntilIdle()
        vm.onModeSelected(ScanMode.Identify)
        assertNull(vm.uiState.value.result)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.result?.needsCare ?: true)
        assertEquals(ScanMode.Identify, vm.uiState.value.mode)
    }

    @Test
    fun flashToggles() {
        val vm = ScanViewModel(FakeCareAssistant())
        vm.onToggleFlash()
        assertTrue(vm.uiState.value.flashOn)
    }
}
