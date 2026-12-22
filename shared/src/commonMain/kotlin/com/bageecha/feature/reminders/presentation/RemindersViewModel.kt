package com.bageecha.feature.reminders.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The choices in the reminder sheet. A null bed means the whole garden. [editingId] is the
 * reminder being changed, or null for a new one.
 */
data class NewReminderDraft(
    val type: ReminderType = ReminderType.Water,
    val bedName: String? = null,
    val time: LocalTime = RemindersViewModel.TimeOptions.first(),
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val editingId: String? = null,
) {
    val isEditing: Boolean get() = editingId != null

    /** A reminder has to repeat on at least one day. */
    val canSave: Boolean get() = days.isNotEmpty()
}

data class RemindersUiState(
    val days: List<LocalDate> = emptyList(),
    val selectedDay: Int = 0,
    val reminders: List<Reminder> = emptyList(),
    /** The owner's beds, offered as places in the New reminder sheet. */
    val bedNames: List<String> = emptyList(),
    val showSheet: Boolean = false,
    val draft: NewReminderDraft = NewReminderDraft(),
    /** Whether the owner has any reminder at all, on any day. */
    val hasAny: Boolean = false,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
) {
    val onCount: Int get() = reminders.count { it.isOn }

    /** The owner has reminders, just none on the picked day. */
    val isDayEmpty: Boolean get() = !isLoading && !loadFailed && hasAny && reminders.isEmpty()
}

private data class LocalState(
    val selectedDay: Int = 0,
    val showSheet: Boolean = false,
    val draft: NewReminderDraft = NewReminderDraft(),
)

class RemindersViewModel(
    private val repository: ReminderRepository,
    garden: GardenRepository,
    clock: Clock = Clock.System,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val today = clock.now().toLocalDateTime(timeZone).date
    private val week = (0 until DAYS_IN_WEEK).map { today.plus(DatePeriod(days = it)) }
    private val local = MutableStateFlow(LocalState())
    private val retry = Retry()

    val uiState: StateFlow<RemindersUiState> = combine(
        retry.observe { repository.observeReminders() },
        garden.observeBeds().catch { emit(emptyList()) },
        local,
    ) { load, beds, ui ->
        val day = week[ui.selectedDay]
        val all = load.valueOrNull.orEmpty()
        RemindersUiState(
            days = week,
            selectedDay = ui.selectedDay,
            reminders = all.filter { day.dayOfWeek in it.days }.sortedBy { it.time },
            bedNames = beds.map { it.name },
            showSheet = ui.showSheet,
            draft = ui.draft,
            hasAny = all.isNotEmpty(),
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RemindersUiState(days = week))

    fun onRetry() = retry.restart()

    fun onDaySelected(index: Int) = local.update { it.copy(selectedDay = index.coerceIn(0, DAYS_IN_WEEK - 1)) }

    fun onToggle(reminder: Reminder) {
        analytics.logEvent(AnalyticsEvent.ReminderToggled(enabled = !reminder.isOn))
        viewModelScope.launch { repository.setOn(reminder.id, !reminder.isOn) }
    }

    fun onOpenSheet() {
        analytics.logEvent(AnalyticsEvent.SheetOpened(AnalyticsEvent.Sheet.Reminder))
        local.update { it.copy(showSheet = true, draft = NewReminderDraft()) }
    }

    fun onCloseSheet() = local.update { it.copy(showSheet = false) }

    /** Opens the sheet on an existing reminder, to change or delete it. */
    fun onEdit(reminder: Reminder) = local.update {
        it.copy(
            showSheet = true,
            draft = NewReminderDraft(
                type = reminder.type,
                bedName = reminder.bedName,
                time = reminder.time,
                days = reminder.days,
                editingId = reminder.id,
            ),
        )
    }

    fun onDraftChanged(draft: NewReminderDraft) = local.update { it.copy(draft = draft) }

    fun onSave() {
        val draft = local.value.draft
        if (!draft.canSave) return
        analytics.logEvent(
            AnalyticsEvent.ReminderSaved(
                type = draft.type.name.lowercase(),
                isNew = draft.editingId == null,
                days = draft.days.size,
            ),
        )
        local.update { it.copy(showSheet = false) }
        viewModelScope.launch {
            runCatching {
                val id = draft.editingId
                if (id == null) {
                    repository.add(draft.type, draft.bedName, draft.time, draft.days)
                } else {
                    repository.update(id, draft.type, draft.bedName, draft.time, draft.days)
                }
            }
        }
    }

    fun onDelete() {
        val id = local.value.draft.editingId ?: return
        analytics.logEvent(AnalyticsEvent.ReminderDeleted)
        local.update { it.copy(showSheet = false) }
        viewModelScope.launch { runCatching { repository.delete(id) } }
    }

    companion object {
        @Suppress("MagicNumber")
        val TimeOptions = listOf(LocalTime(7, 0), LocalTime(8, 0), LocalTime(18, 0))
        private const val DAYS_IN_WEEK = 7
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
