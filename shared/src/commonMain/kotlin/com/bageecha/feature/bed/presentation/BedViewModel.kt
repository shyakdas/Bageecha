package com.bageecha.feature.bed.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.BedWithPlants
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class BedUiState(
    val bed: BedWithPlants? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
) {
    val isMissing: Boolean get() = !isLoading && !loadFailed && bed == null
}

/** One bed and every plant in it. */
class BedViewModel(
    bedId: String,
    garden: GardenRepository,
) : ViewModel() {
    private val retry = Retry()

    val uiState: StateFlow<BedUiState> = retry.observe { garden.observeBed(bedId) }
        .map { load ->
            BedUiState(bed = load.valueOrNull, isLoading = load is Load.Loading, loadFailed = load is Load.Failed)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BedUiState())

    fun onRetry() = retry.restart()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
