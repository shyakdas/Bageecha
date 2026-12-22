package com.bageecha.feature.reminders

import com.bageecha.feature.reminders.data.FirestoreReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.reminders.presentation.NewReminderDraft
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import com.bageecha.testing.keepCollecting
import com.bageecha.testing.seedSmallGarden
import com.bageecha.testing.testGarden
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RemindersViewModelTest : MainDispatcherTest() {
    private val store = InMemoryDocumentStore().apply { seedSmallGarden() }
    private val auth = TestAuthRepository()
    private val reminders = FirestoreReminderRepository(store, auth, FixedClock)

    private fun viewModel() = RemindersViewModel(reminders, testGarden(store, auth), FixedClock, TimeZone.UTC)

    @Test
    fun startsEmptyWithTheWeekAndTheBeds() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(7, state.days.size)
        assertEquals(DayOfWeek.MONDAY, state.days.first().dayOfWeek)
        assertFalse(state.isLoading)
        assertFalse(state.hasAny)
        assertEquals(setOf("Terrace pots", "Front garden"), state.bedNames.toSet())
    }

    @Test
    fun savingTheSheetAddsADailyReminder() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onOpenSheet()
        vm.onDraftChanged(NewReminderDraft(ReminderType.Mist, "Front garden", LocalTime(8, 0)))
        vm.onSave()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.showSheet)
        val saved = state.reminders.single()
        assertEquals(ReminderType.Mist, saved.type)
        assertEquals("Front garden", saved.bedName)
        assertTrue(saved.isDaily)
        assertEquals(1, state.onCount)
    }

    @Test
    fun switchingOffAReminderLowersTheCount() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        vm.onToggle(vm.uiState.value.reminders.first())
        advanceUntilIdle()
        assertFalse(vm.uiState.value.reminders.first().isOn)
        assertEquals(0, vm.uiState.value.onCount)
    }

    @Test
    fun aDayWithoutRemindersIsEmptyButNotTheWholeList() = runTest {
        reminders.add(ReminderType.Feed, null, LocalTime(7, 0), days = setOf(DayOfWeek.SUNDAY))
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isDayEmpty)

        vm.onDaySelected(6)
        advanceUntilIdle()
        assertEquals(DayOfWeek.SUNDAY, vm.uiState.value.days[6].dayOfWeek)
        assertEquals(1, vm.uiState.value.reminders.size)
    }

    @Test
    fun aRefusedReadShowsTheError() = runTest {
        store.failReads = true
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.loadFailed)
    }

    @Test
    fun editingAReminderChangesItAndKeepsItOn() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        vm.onEdit(vm.uiState.value.reminders.single())
        advanceUntilIdle()
        val draft = vm.uiState.value.draft
        assertTrue(vm.uiState.value.showSheet)
        assertTrue(draft.isEditing)
        val changed = draft.copy(type = ReminderType.Feed, bedName = "Front garden", days = setOf(DayOfWeek.MONDAY))
        vm.onDraftChanged(changed)
        vm.onSave()
        advanceUntilIdle()

        val saved = vm.uiState.value.reminders.single()
        assertEquals(ReminderType.Feed, saved.type)
        assertEquals("Front garden", saved.bedName)
        assertEquals(setOf(DayOfWeek.MONDAY), saved.days)
        assertTrue(saved.isOn)
    }

    @Test
    fun aReminderWithNoDaysCanNotBeSaved() = runTest {
        val vm = viewModel()
        keepCollecting(vm.uiState)
        vm.onOpenSheet()
        vm.onDraftChanged(NewReminderDraft(days = emptySet()))
        vm.onSave()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showSheet)
        assertFalse(vm.uiState.value.hasAny)
    }

    @Test
    fun deletingAReminderRemovesIt() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        val vm = viewModel()
        keepCollecting(vm.uiState)
        advanceUntilIdle()

        vm.onEdit(vm.uiState.value.reminders.single())
        vm.onDelete()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showSheet)
        assertFalse(vm.uiState.value.hasAny)
    }
}
