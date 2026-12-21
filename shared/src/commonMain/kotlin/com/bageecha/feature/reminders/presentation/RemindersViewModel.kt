package com.bageecha.feature.reminders.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** The choices in the New reminder sheet. */
data class NewReminderDraft(
    val type: ReminderType = ReminderType.Water,
    val bedName: String = RemindersViewModel.BedOptions.first(),
    val time: LocalTime = RemindersViewModel.TimeOptions.first(),
)

data class RemindersUiState(
    val days: List<LocalDate> = emptyList(),
    val selectedDay: Int = 0,
    val reminders: List<Reminder> = emptyList(),
    val showSheet: Boolean = false,
    val draft: NewReminderDraft = NewReminderDraft(),
) {
    val onCount: Int get() = reminders.count { it.isOn }
}

private data class LocalState(
    val selectedDay: Int = 0,
    val showSheet: Boolean = false,
    val draft: NewReminderDraft = NewReminderDraft(),
)

@OptIn(ExperimentalTime::class)
class RemindersViewModel(
    private val repository: ReminderRepository,
    clock: Clock = Clock.System,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
    private val today = clock.now().toLocalDateTime(timeZone).date
    private val week = (0 until DAYS_IN_WEEK).map { today.plus(DatePeriod(days = it)) }
    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<RemindersUiState> = combine(repository.observeReminders(), local) { all, ui ->
        val day = week[ui.selectedDay]
        RemindersUiState(
            days = week,
            selectedDay = ui.selectedDay,
            reminders = all.filter { day.dayOfWeek in it.days }.sortedBy { it.time },
            showSheet = ui.showSheet,
            draft = ui.draft,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RemindersUiState(days = week))

    fun onDaySelected(index: Int) = local.update { it.copy(selectedDay = index.coerceIn(0, DAYS_IN_WEEK - 1)) }

    fun onToggle(reminder: Reminder) {
        viewModelScope.launch { repository.setOn(reminder.id, !reminder.isOn) }
    }

    fun onOpenSheet() = local.update { it.copy(showSheet = true, draft = NewReminderDraft()) }

    fun onCloseSheet() = local.update { it.copy(showSheet = false) }

    fun onDraftChanged(draft: NewReminderDraft) = local.update { it.copy(draft = draft) }

    fun onSave() {
        val draft = local.value.draft
        local.update { it.copy(showSheet = false) }
        viewModelScope.launch { repository.add(draft.type, draft.bedName, draft.time) }
    }

    companion object {
        val BedOptions = listOf("Front garden", "Terrace pots", "Kitchen herbs", "Back fence")

        @Suppress("MagicNumber")
        val TimeOptions = listOf(LocalTime(7, 0), LocalTime(8, 0), LocalTime(18, 0))
        private const val DAYS_IN_WEEK = 7
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
