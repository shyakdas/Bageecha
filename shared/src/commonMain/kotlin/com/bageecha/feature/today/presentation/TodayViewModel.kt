package com.bageecha.feature.today.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.data.NetworkMonitor
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.feature.review.domain.NoReviewMoments
import com.bageecha.feature.review.domain.ReviewMoments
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

enum class Greeting { Morning, Afternoon, Evening }

/** One tab on Today, with how many jobs of that kind are still open. */
data class ActionTab(val action: CareAction, val openCount: Int)

data class TodayUiState(
    val now: LocalDateTime? = null,
    val greeting: Greeting = Greeting.Morning,
    val doneCount: Int = 0,
    val totalCount: Int = 0,
    val selectedAction: CareAction = CareAction.Water,
    val tabs: List<ActionTab> = CareAction.entries.map { ActionTab(it, 0) },
    val tasks: List<CareTask> = emptyList(),
    val justCompletedTaskId: String? = null,
    val ownerInitial: String = "",
    /** False until the garden has its first plant, so Today can offer to add one. */
    val hasPlants: Boolean = true,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val isOffline: Boolean = false,
) {
    val openCount: Int get() = totalCount - doneCount
    val progress: Float get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount

    /** The prototype's estimate: about three minutes a plant. */
    val minutesLeft: Int get() = openCount * MINUTES_PER_TASK

    /** Another tab that still has open jobs, to point to when this one is empty. */
    val busiestOtherTab: ActionTab? get() = tabs.filter { it.action != selectedAction && it.openCount > 0 }
        .maxByOrNull { it.openCount }

    private companion object {
        const val MINUTES_PER_TASK = 3
    }
}

private data class TodayData(val tasks: List<CareTask>, val plantCount: Int)

@Suppress("LongParameterList") // Defaults keep the tests short; Koin passes every dependency.
class TodayViewModel(
    private val garden: GardenRepository,
    private val auth: AuthRepository,
    network: NetworkMonitor,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    private val reviewMoments: ReviewMoments = NoReviewMoments,
) : ViewModel() {
    private val selectedAction = MutableStateFlow(CareAction.Water)
    private val justCompleted = MutableStateFlow<String?>(null)
    private val retry = Retry()
    private val data = retry.observe {
        combine(garden.observeTodayTasks(), garden.observeStats()) { tasks, stats -> TodayData(tasks, stats.plants) }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        data,
        selectedAction,
        justCompleted,
        auth.owner,
        network.isOnline,
    ) { load, action, completedId, owner, online ->
        val now = clock.now().toLocalDateTime(timeZone)
        val tasks = load.valueOrNull?.tasks.orEmpty()
        TodayUiState(
            now = now,
            greeting = greetingFor(now.hour),
            doneCount = tasks.count { it.isDone },
            totalCount = tasks.size,
            selectedAction = action,
            tabs = CareAction.entries.map { tab -> ActionTab(tab, tasks.count { it.action == tab && !it.isDone }) },
            // Open jobs first, so the list reads as what is left to do.
            tasks = tasks.filter { it.action == action }.sortedBy { it.isDone },
            justCompletedTaskId = completedId,
            ownerInitial = owner?.name?.take(1)?.uppercase().orEmpty(),
            hasPlants = (load.valueOrNull?.plantCount ?: 0) > 0,
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
            isOffline = !online,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TodayUiState())

    fun onActionSelected(action: CareAction) {
        if (selectedAction.value != action) analytics.logEvent(AnalyticsEvent.CareTabSelected(action.analyticsName))
        selectedAction.value = action
    }

    fun onToggleDone(task: CareTask) {
        justCompleted.value = if (task.isDone) null else task.id
        viewModelScope.launch {
            if (task.isDone) {
                garden.undo(task)
                analytics.logEvent(AnalyticsEvent.CareTaskUndone(task.action.analyticsName))
            } else {
                garden.markDone(task)
                analytics.logEvent(AnalyticsEvent.CareTaskDone(task.action.analyticsName))
                reviewMoments.onCareTaskDone()
            }
        }
    }

    fun onRetry() = retry.restart()

    /** Signing out takes the app back to Welcome (the app watches the signed-in owner). */
    fun onSignOut() {
        analytics.logEvent(AnalyticsEvent.SignedOut)
        viewModelScope.launch { auth.signOut() }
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

/** `water`, `check` or `feed`, for analytics. */
private val CareAction.analyticsName: String get() = name.lowercase()
