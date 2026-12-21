package com.bageecha.feature.reminders

import com.bageecha.feature.reminders.data.FakeReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.reminders.presentation.NewReminderDraft
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.testing.FixedClock
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.keepCollecting
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class RemindersViewModelTest : MainDispatcherTest() {
    private fun viewModel() = RemindersViewModel(FakeReminderRepository(), FixedClock, TimeZone.UTC)

    @Test
    fun showsTodaysRemindersInTimeOrder() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(7, state.days.size)
        assertEquals(DayOfWeek.MONDAY, state.days.first().dayOfWeek)
        assertEquals(
            listOf("Water terrace pots", "Check the hibiscus", "Mist the ferns"),
            state.reminders.map {
                it.title
            },
        )
        assertEquals(3, state.onCount)
    }

    @Test
    fun pickingADayShowsThatDay() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onDaySelected(6)
        advanceUntilIdle()

        assertEquals(DayOfWeek.SUNDAY, vm.uiState.value.days[6].dayOfWeek)
        assertTrue(vm.uiState.value.reminders.any { it.title == "Feed the roses" })
    }

    @Test
    fun switchingOffAReminderLowersTheCount() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        vm.onToggle(vm.uiState.value.reminders.first())
        advanceUntilIdle()
        assertFalse(vm.uiState.value.reminders.first().isOn)
        assertEquals(2, vm.uiState.value.onCount)
    }

    @Test
    fun savingTheSheetAddsADailyReminder() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onOpenSheet()
        vm.onDraftChanged(NewReminderDraft(ReminderType.Mist, "Back fence", LocalTime(8, 0)))
        vm.onSave()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.showSheet)
        assertTrue(state.reminders.any { it.title == "Mist back fence" && it.time == LocalTime(8, 0) })
    }
}
