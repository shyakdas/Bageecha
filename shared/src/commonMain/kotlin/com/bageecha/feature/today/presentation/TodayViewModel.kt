package com.bageecha.feature.today.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.today.domain.WeatherRepository
import com.bageecha.feature.today.domain.WeatherTip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

enum class Greeting { Morning, Afternoon, Evening }

/** One tab on Today, with how many jobs of that kind are still open. */
data class ActionTab(val action: CareAction, val openCount: Int)

data class TodayUiState(
    val now: LocalDateTime? = null,
    val greeting: Greeting = Greeting.Morning,
    val weather: WeatherTip? = null,
    val doneCount: Int = 0,
    val totalCount: Int = 0,
    val selectedAction: CareAction = CareAction.Water,
    val tabs: List<ActionTab> = CareAction.entries.map { ActionTab(it, 0) },
    val tasks: List<CareTask> = emptyList(),
    val justCompletedTaskId: String? = null,
    val ownerInitial: String = "",
) {
    val openCount: Int get() = totalCount - doneCount
    val progress: Float get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount

    /** The prototype's estimate: about three minutes a plant. */
    val minutesLeft: Int get() = openCount * MINUTES_PER_TASK

    private companion object {
        const val MINUTES_PER_TASK = 3
    }
}

@OptIn(ExperimentalTime::class)
class TodayViewModel(
    private val garden: GardenRepository,
    private val weather: WeatherRepository,
    private val auth: AuthRepository,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
    private val selectedAction = MutableStateFlow(CareAction.Water)
    private val weatherTip = MutableStateFlow<WeatherTip?>(null)
    private val justCompleted = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TodayUiState> = combine(
        garden.observeTodayTasks(),
        selectedAction,
        weatherTip,
        justCompleted,
        auth.owner,
    ) { tasks, action, tip, completedId, owner ->
        val now = clock.now().toLocalDateTime(timeZone)
        TodayUiState(
            now = now,
            greeting = greetingFor(now.hour),
            weather = tip,
            doneCount = tasks.count { it.isDone },
            totalCount = tasks.size,
            selectedAction = action,
            tabs = CareAction.entries.map { tab -> ActionTab(tab, tasks.count { it.action == tab && !it.isDone }) },
            // Open jobs first, so the list reads as what is left to do.
            tasks = tasks.filter { it.action == action }.sortedBy { it.isDone },
            justCompletedTaskId = completedId,
            ownerInitial = owner?.name?.take(1)?.uppercase().orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TodayUiState())

    init {
        viewModelScope.launch { weatherTip.value = weather.todayTip() }
    }

    fun onActionSelected(action: CareAction) {
        selectedAction.value = action
    }

    fun onToggleDone(task: CareTask) {
        justCompleted.value = if (task.isDone) null else task.id
        viewModelScope.launch { garden.setTaskDone(task.id, !task.isDone) }
    }

    private fun greetingFor(hour: Int): Greeting = when (hour) {
        in MORNING_START until AFTERNOON_START -> Greeting.Morning
        in AFTERNOON_START until EVENING_START -> Greeting.Afternoon
        else -> Greeting.Evening
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val MORNING_START = 4
        const val AFTERNOON_START = 12
        const val EVENING_START = 17
    }
}
