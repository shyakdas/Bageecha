package com.bageecha.feature.plus

import com.bageecha.feature.plus.data.FakePlusRepository
import com.bageecha.feature.plus.domain.BillingPeriod
import com.bageecha.feature.plus.presentation.PlusViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlusViewModelTest : MainDispatcherTest() {
    @Test
    fun yearlyIsPickedFirstAndCanChange() = runTest {
        val vm = PlusViewModel(FakePlusRepository())
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertEquals(BillingPeriod.Yearly, vm.uiState.value.period)
        assertEquals(7, vm.uiState.value.status.checksUsed)

        vm.onPeriodSelected(BillingPeriod.Monthly)
        vm.onToggleAdvanced()
        advanceUntilIdle()
        assertEquals(BillingPeriod.Monthly, vm.uiState.value.period)
        assertTrue(vm.uiState.value.showAdvanced)
    }

    @Test
    fun startTurnsPlusOn() = runTest {
        val vm = PlusViewModel(FakePlusRepository())
        keepCollecting(vm.uiState)
        vm.onStart()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.status.isSubscribed)
    }
}
