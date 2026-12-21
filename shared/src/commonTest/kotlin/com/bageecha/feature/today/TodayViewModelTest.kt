package com.bageecha.feature.today

import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.today.presentation.Greeting
import com.bageecha.feature.today.presentation.TodayViewModel
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.TestNetwork
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TodayViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()
    private val network = TestNetwork()

    private fun viewModel() = TodayViewModel(
        garden = testGarden(store, auth),
        auth = auth,
        network = network,
        clock = FixedClock,
        timeZone = TimeZone.UTC,
    )

    @Test
    fun listsWhatIsDueToday() = runTest {
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.hasPlants)
        assertEquals(0, state.doneCount)
        assertEquals(3, state.totalCount)
        assertEquals(listOf(2, 1, 0), state.tabs.map { it.openCount })
        assertEquals(Greeting.Evening, state.greeting)
        assertEquals("A", state.ownerInitial)
        // The late plant comes first.
        assertEquals(listOf("Money plant", "Tulsi"), state.tasks.map { it.plantName })
        assertEquals(1, state.tasks.first().daysLate)
    }

    @Test
    fun aNewGardenOffersTheFirstPlant() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.hasPlants)
        assertEquals(0, vm.uiState.value.totalCount)
    }

    @Test
    fun markingWateredSavesAndCanBeUndone() = runTest {
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val money = vm.uiState.value.tasks.first { it.plantName == "Money plant" }
        vm.onToggleDone(money)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.doneCount)
        assertEquals(money.id, vm.uiState.value.justCompletedTaskId)
        val done = vm.uiState.value.tasks.first { it.id == money.id }
        assertTrue(done.isDone)

        vm.onToggleDone(done)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.doneCount)
        assertNull(vm.uiState.value.justCompletedTaskId)
    }

    @Test
    fun tabsFilterTheList() = runTest {
        store.seedSmallGarden()
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onActionSelected(CareAction.Check)
        advanceUntilIdle()

        assertEquals(listOf("Desi rose"), vm.uiState.value.tasks.map { it.plantName })
        assertEquals(CareAction.Water, vm.uiState.value.busiestOtherTab?.action)
    }

    @Test
    fun aRefusedReadShowsTheErrorAndRetries() = runTest {
        store.seedSmallGarden()
        store.failReads = true
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.loadFailed)

        store.failReads = false
        vm.onRetry()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.loadFailed)
        assertEquals(3, vm.uiState.value.totalCount)
    }

    @Test
    fun goingOfflineShowsTheBanner() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        network.isOnline.value = false
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isOffline)
    }

    @Test
    fun signingOutClearsTheOwner() = runTest {
        val vm = viewModel()
        vm.onSignOut()
        advanceUntilIdle()
        assertNull(auth.owner.value)
    }
}
