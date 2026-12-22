package com.bageecha.feature.garden.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.Bed
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.Plant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class BedFilter { All, NeedsCare }

/**
 * Plants saved before the AI had named them from their photo, that it is still naming ([waiting]),
 * or couldn't name ([failed]).
 */
data class NamingProgress(
    val waiting: Int = 0,
    val failed: Int = 0,
) {
    companion object {
        fun of(plants: List<Plant>) = NamingProgress(
            waiting = plants.count { it.namingState == NamingState.Pending },
            failed = plants.count { it.namingState == NamingState.Failed },
        )
    }
}

data class GardenUiState(
    val stats: GardenStats = GardenStats(0, 0, 0),
    val beds: List<Bed> = emptyList(),
    val query: String = "",
    val filter: BedFilter = BedFilter.All,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val naming: NamingProgress = NamingProgress(),
) {
    /** The garden has no plants at all yet. */
    val isGardenEmpty: Boolean get() = !isLoading && !loadFailed && stats.plants == 0 && stats.beds == 0

    /** The garden has beds, but none match the search or filter. */
    val noMatches: Boolean get() = !isLoading && !loadFailed && !isGardenEmpty && beds.isEmpty()
}

private data class GardenData(val stats: GardenStats, val beds: List<Bed>, val naming: NamingProgress)

class GardenViewModel(
    garden: GardenRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(BedFilter.All)
    private val retry = Retry()
    private val data = retry.observe {
        combine(garden.observeStats(), garden.observeBeds(), garden.observePlants()) { stats, beds, plants ->
            GardenData(stats, beds, NamingProgress.of(plants))
        }
    }

    val uiState: StateFlow<GardenUiState> = combine(data, query, filter) { load, text, pick ->
        val needle = text.trim()
        val loaded = load.valueOrNull
        GardenUiState(
            stats = loaded?.stats ?: GardenStats(0, 0, 0),
            beds = loaded?.beds.orEmpty().filter { bed ->
                (pick == BedFilter.All || bed.needCare > 0) &&
                    (needle.isEmpty() || bed.name.contains(needle, ignoreCase = true))
            },
            query = text,
            filter = pick,
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
            naming = loaded?.naming ?: NamingProgress(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GardenUiState())

    fun onQueryChanged(text: String) {
        query.value = text
    }

    fun onFilterSelected(pick: BedFilter) {
        filter.value = pick
    }

    fun onRetry() = retry.restart()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
