package com.bageecha.feature.today

import com.bageecha.feature.auth.data.FakeAuthRepository
import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.today.data.FakeWeatherRepository
import com.bageecha.feature.today.presentation.Greeting
import com.bageecha.feature.today.presentation.TodayViewModel
import com.bageecha.testing.FixedClock
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class TodayViewModelTest : MainDispatcherTest() {
    private fun viewModel() = TodayViewModel(
        garden = FakeGardenRepository(),
        weather = FakeWeatherRepository(),
        auth = FakeAuthRepository(),
        clock = FixedClock,
        timeZone = TimeZone.UTC,
    )

    @Test
    fun startsWithTheSampleDay() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(5, state.doneCount)
        assertEquals(12, state.totalCount)
        assertEquals(listOf(3, 2, 2), state.tabs.map { it.openCount })
        assertEquals(Greeting.Evening, state.greeting)
        assertNotNull(state.weather)
        assertEquals(21, state.minutesLeft)
    }

    @Test
    fun openJobsComeFirst() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val water = vm.uiState.value.tasks
        assertTrue(water.all { it.action == CareAction.Water })
        assertEquals(listOf(false, false, false, true, true, true), water.map { it.isDone })
    }

    @Test
    fun markingWateredMovesTheRing() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val money = vm.uiState.value.tasks.first { it.plantName == "Money plant" }
        vm.onToggleDone(money)
        advanceUntilIdle()

        assertEquals(6, vm.uiState.value.doneCount)
        assertEquals(2, vm.uiState.value.tabs.first { it.action == CareAction.Water }.openCount)
        assertEquals(money.id, vm.uiState.value.justCompletedTaskId)

        vm.onToggleDone(vm.uiState.value.tasks.first { it.id == money.id })
        advanceUntilIdle()
        assertEquals(5, vm.uiState.value.doneCount)
    }

    @Test
    fun tabsFilterTheList() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onActionSelected(CareAction.Check)
        advanceUntilIdle()

        val names = vm.uiState.value.tasks.map { it.plantName }
        assertEquals(listOf("Hibiscus", "Desi rose", "Jasmine"), names)
    }
}
