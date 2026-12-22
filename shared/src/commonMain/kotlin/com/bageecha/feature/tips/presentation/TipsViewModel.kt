package com.bageecha.feature.tips.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.tips.domain.GardenCounts
import com.bageecha.feature.tips.domain.TipGuide
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.feature.tips.domain.TipsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TipsUiState(
    /** The tip to show, or null for none. */
    val step: TipStep? = null,
    /** The garden already shows this step done (after "Show tips again"), so the card offers Next. */
    val stepAlreadyDone: Boolean = false,
) {
    val stepNumber: Int get() = (step?.ordinal ?: 0) + 1
    val stepCount: Int get() = TipStep.entries.size
    val isLastStep: Boolean get() = step == TipStep.entries.last()
}

/**
 * Drives the first-run guide from the saved progress and the garden: it starts on a new garden,
 * moves on by itself when the person adds a plant, saves a reminder or marks a job done, and
 * remembers Skip tips.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TipsViewModel(
    private val tips: TipsRepository,
    auth: AuthRepository,
    garden: GardenRepository,
    reminders: ReminderRepository,
) : ViewModel() {
    /** The signed-in owner's garden numbers, or null while signed out. */
    private val counts: StateFlow<GardenCounts?> = auth.owner
        .map { it?.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) {
                flowOf(null)
            } else {
                combine(
                    garden.observeStats(),
                    garden.observeTodayTasks(),
                    reminders.observeReminders(),
                ) { stats, tasks, list ->
                    GardenCounts(plants = stats.plants, reminders = list.size, doneToday = tasks.count { it.isDone })
                }.catch { /* Tips wait quietly; the screens show the load problem. */ }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val uiState: StateFlow<TipsUiState> = combine(tips.progress, counts) { progress, now ->
        val step = if (now == null) null else TipGuide.currentStep(progress)
        TipsUiState(
            step = step,
            stepAlreadyDone = step != null && now != null && TipGuide.isAlreadyDone(step, now),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TipsUiState())

    init {
        viewModelScope.launch {
            var before: GardenCounts? = null
            counts.collect { now ->
                if (now != null) {
                    if (TipGuide.shouldStart(tips.progress.value, now)) tips.start()
                    before?.let { old -> TipGuide.stepsDoneBetween(old, now).forEach(tips::markDone) }
                }
                before = now
            }
        }
    }

    /** Got it or Next: this step is done. */
    fun onNext() {
        TipGuide.currentStep(tips.progress.value)?.let(tips::markDone)
    }

    /** The person opened what the tip pointed at. */
    fun onTargetUsed(target: TipId) {
        TipGuide.stepDoneByOpening(target)?.let(tips::markDone)
    }

    fun onSkip() = tips.finish()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
