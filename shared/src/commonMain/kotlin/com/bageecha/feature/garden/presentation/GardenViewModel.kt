package com.bageecha.feature.garden.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.GardenStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class BedFilter { All, NeedsCare }

data class GardenUiState(
    val stats: GardenStats = GardenStats(0, 0, 0),
    val beds: List<Bed> = emptyList(),
    val query: String = "",
    val filter: BedFilter = BedFilter.All,
) {
    val isEmpty: Boolean get() = beds.isEmpty()
}

class GardenViewModel(
    garden: GardenRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(BedFilter.All)

    val uiState: StateFlow<GardenUiState> = combine(garden.observeStats(), garden.observeBeds(), query, filter) {
            stats,
            beds,
            text,
            pick,
        ->
        val needle = text.trim()
        GardenUiState(
            stats = stats,
            beds = beds.filter { bed ->
                (pick == BedFilter.All || bed.needCare > 0) &&
                    (
                        needle.isEmpty() || bed.name.contains(needle, ignoreCase = true) ||
                            bed.kind.name.contains(needle, ignoreCase = true)
                        )
            },
            query = text,
            filter = pick,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GardenUiState())

    fun onQueryChanged(text: String) {
        query.value = text
    }

    fun onFilterSelected(pick: BedFilter) {
        filter.value = pick
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
