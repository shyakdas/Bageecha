package com.bageecha.feature.plus

import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.toFields
import com.bageecha.feature.plus.data.FirestorePlusRepository
import com.bageecha.feature.plus.data.PlusDocument
import com.bageecha.feature.plus.domain.BillingPeriod
import com.bageecha.feature.plus.presentation.PlusViewModel
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class PlusViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()

    private fun viewModel() = PlusViewModel(FirestorePlusRepository(store, auth, FixedClock))

    @Test
    fun withoutPlusNothingCanBeBoughtYet() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val status = vm.uiState.value.status
        assertFalse(status.isSubscribed)
        assertFalse(status.canBuy)
        assertEquals(BillingPeriod.Yearly, vm.uiState.value.period)
    }

    @Test
    fun plusGivenInFirestoreIsShown() = runTest {
        store.merge(
            OwnerPaths.plus(TestAuthRepository.Asha.uid),
            PlusDocument(
                plusUntil = (FixedClock.now() + 30.days).toEpochMilliseconds(),
                checksUsed = 7,
            ).toFields(),
        )
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.status.isSubscribed)
        assertEquals(7, vm.uiState.value.status.checksUsed)
    }

    @Test
    fun periodAndDetailsCanChange() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onPeriodSelected(BillingPeriod.Monthly)
        vm.onToggleAdvanced()
        advanceUntilIdle()
        assertEquals(BillingPeriod.Monthly, vm.uiState.value.period)
        assertTrue(vm.uiState.value.showAdvanced)
    }
}
