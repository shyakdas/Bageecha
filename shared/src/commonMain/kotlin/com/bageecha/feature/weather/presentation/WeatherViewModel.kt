package com.bageecha.feature.weather.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.weather.domain.Weather
import com.bageecha.feature.weather.domain.WeatherPlace
import com.bageecha.feature.weather.domain.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The town sheet: what was typed and the towns found for it. */
data class TownSearch(
    val query: String = "",
    val results: List<WeatherPlace> = emptyList(),
    val isSearching: Boolean = false,
    val searchFailed: Boolean = false,
    /** True once a search came back with no town. */
    val nothingFound: Boolean = false,
)

data class WeatherUiState(
    val hasPlace: Boolean = false,
    val weather: Weather? = null,
    val showSheet: Boolean = false,
    val search: TownSearch = TownSearch(),
)

private data class SheetState(val open: Boolean = false, val search: TownSearch = TownSearch())

/** Today's weather line and the sheet to pick the town it is for. */
class WeatherViewModel(
    private val repository: WeatherRepository,
) : ViewModel() {
    private val sheet = MutableStateFlow(SheetState())

    val uiState: StateFlow<WeatherUiState> = combine(
        repository.place,
        repository.observeWeather().catch { emit(null) },
        sheet,
    ) { place, weather, sheetState ->
        WeatherUiState(
            hasPlace = place != null,
            weather = weather,
            showSheet = sheetState.open,
            search = sheetState.search,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WeatherUiState())

    fun onOpenSheet() = sheet.update { SheetState(open = true) }

    fun onCloseSheet() = sheet.update { it.copy(open = false) }

    fun onQueryChanged(query: String) = sheet.update {
        it.copy(search = it.search.copy(query = query, searchFailed = false, nothingFound = false))
    }

    fun onSearch() {
        val query = sheet.value.search.query
        if (query.isBlank()) return
        sheet.update { it.copy(search = it.search.copy(isSearching = true, searchFailed = false)) }
        viewModelScope.launch {
            val found = runCatching { repository.searchPlaces(query) }
            sheet.update { state ->
                state.copy(
                    search = state.search.copy(
                        results = found.getOrDefault(emptyList()),
                        isSearching = false,
                        searchFailed = found.isFailure,
                        nothingFound = found.getOrNull()?.isEmpty() == true,
                    ),
                )
            }
        }
    }

    fun onPlacePicked(place: WeatherPlace) {
        repository.setPlace(place)
        sheet.value = SheetState()
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
