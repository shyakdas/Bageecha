package com.bageecha.feature.plant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.Plant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class PlantDetailUiState(
    val plant: Plant? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val doneSteps: Set<Int> = emptySet(),
) {
    /** Loaded, and there is no such plant: removed, or an old link. */
    val isMissing: Boolean get() = !isLoading && !loadFailed && plant == null
}

class PlantDetailViewModel(
    plantId: String,
    garden: GardenRepository,
) : ViewModel() {
    private val doneSteps = MutableStateFlow(emptySet<Int>())
    private val retry = Retry()

    val uiState: StateFlow<PlantDetailUiState> = combine(
        retry.observe { garden.observePlant(plantId) },
        doneSteps,
    ) { load, steps ->
        PlantDetailUiState(
            plant = load.valueOrNull,
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
            doneSteps = steps,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlantDetailUiState())

    fun onToggleStep(index: Int) = doneSteps.update { if (index in it) it - index else it + index }

    fun onRetry() = retry.restart()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
