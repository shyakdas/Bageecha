package com.bageecha.feature.weather.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.data.KeyValueStore
import com.bageecha.feature.weather.data.LocationMemory
import com.bageecha.feature.weather.domain.DeviceLocation
import com.bageecha.feature.weather.domain.LocationAskRule
import com.bageecha.feature.weather.domain.Weather
import com.bageecha.feature.weather.domain.WeatherPlace
import com.bageecha.feature.weather.domain.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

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
    /** Reading the phone's location for a first place. */
    val isLocating: Boolean = false,
    /** Show the short note that asks for the phone's location. */
    val askLocation: Boolean = false,
    val showSheet: Boolean = false,
    val search: TownSearch = TownSearch(),
)

private data class LocalState(
    val sheetOpen: Boolean = false,
    val search: TownSearch = TownSearch(),
    val isLocating: Boolean = false,
    val askLocation: Boolean = false,
)

/**
 * Today's weather line, for the phone's rough location when the owner allows it, or a town picked
 * by name. Without permission and without a town it asks again at most twice a week ([LocationAskRule]).
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val location: DeviceLocation,
    store: KeyValueStore,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val memory = LocationMemory(store)
    private val local = MutableStateFlow(LocalState())
    private var locating: Job? = null

    val uiState: StateFlow<WeatherUiState> = combine(
        repository.place,
        repository.observeWeather().catch { emit(null) },
        local,
    ) { place, weather, state ->
        WeatherUiState(
            hasPlace = place != null,
            weather = weather,
            isLocating = state.isLocating,
            askLocation = state.askLocation,
            showSheet = state.sheetOpen,
            search = state.search,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WeatherUiState())

    /**
     * Today opened, or location permission changed. Allowed: read the location when there is no
     * place yet, and at most once a day for a place that came from the phone (a town picked by hand
     * stays). Not allowed and no place at all: maybe ask again.
     */
    fun onLocationAccess(allowed: Boolean) {
        val place = repository.place.value
        when {
            allowed && place == null -> locate(showProgress = true)
            allowed && place?.fromDevice == true && isLocationStale() -> locate(showProgress = false)
            !allowed && place == null -> maybeAsk()
        }
    }

    /** The owner answered the location note (Allow goes on to the phone's own prompt or Settings). */
    fun onLocationAskAnswered() = local.update { it.copy(askLocation = false) }

    fun onOpenSheet() {
        analytics.logEvent(AnalyticsEvent.SheetOpened(AnalyticsEvent.Sheet.Town))
        local.update { it.copy(sheetOpen = true, search = TownSearch()) }
    }

    fun onCloseSheet() = local.update { it.copy(sheetOpen = false) }

    fun onQueryChanged(query: String) = local.update {
        it.copy(search = it.search.copy(query = query, searchFailed = false, nothingFound = false))
    }

    fun onSearch() {
        val query = local.value.search.query
        if (query.isBlank()) return
        local.update { it.copy(search = it.search.copy(isSearching = true, searchFailed = false)) }
        viewModelScope.launch {
            val found = runCatching { repository.searchPlaces(query) }
            local.update { state ->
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
        analytics.logEvent(AnalyticsEvent.WeatherTownPicked)
        repository.setPlace(place)
        local.update { it.copy(sheetOpen = false, search = TownSearch()) }
    }

    private fun maybeAsk() {
        val now = clock.now().toEpochMilliseconds()
        val asked = memory.askedAt()
        if (!LocationAskRule.shouldAsk(now, asked, timeZone)) return
        memory.saveAsks(LocationAskRule.recentAsks(now, asked) + now)
        local.update { it.copy(askLocation = true) }
    }

    private fun isLocationStale(): Boolean {
        val last = memory.locatedAt() ?: return true
        return clock.now().toEpochMilliseconds() - last >= REFRESH_EVERY.inWholeMilliseconds
    }

    private fun locate(showProgress: Boolean) {
        if (locating?.isActive == true) return
        if (showProgress) local.update { it.copy(isLocating = true) }
        locating = viewModelScope.launch {
            val found = runCatching { location.locate() }.getOrNull()
            if (found != null) {
                // A town picked by hand while the phone was looking wins.
                val current = repository.place.value
                if (current == null || current.fromDevice) repository.setPlace(found)
                memory.saveLocatedAt(clock.now().toEpochMilliseconds())
            }
            local.update { it.copy(isLocating = false) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        val REFRESH_EVERY = 1.days
    }
}
