package com.bageecha.feature.weather

import com.bageecha.feature.weather.data.OpenMeteoWeatherRepository
import com.bageecha.feature.weather.domain.Weather
import com.bageecha.feature.weather.domain.WeatherPlace
import com.bageecha.feature.weather.domain.WeatherReading
import com.bageecha.feature.weather.domain.WeatherRepository
import com.bageecha.feature.weather.domain.WeatherTip
import com.bageecha.feature.weather.domain.WeatherTips
import com.bageecha.feature.weather.presentation.WeatherViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.keepCollecting
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeatherTest : MainDispatcherTest() {
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val engine = MockEngine { request ->
        when (request.url.host) {
            "geocoding-api.open-meteo.com" -> respond(GEOCODING, HttpStatusCode.OK, json)
            else -> respond(FORECAST, HttpStatusCode.OK, json)
        }
    }
    private val store = MemoryKeyValueStore()
    private val repository = OpenMeteoWeatherRepository(HttpClient(engine), store)

    @Test
    fun tipsPutRainFirstThenHeatThenDryAir() {
        val mild = WeatherReading(28.0, 60, 10, 0.0, 30.0)
        assertEquals(WeatherTip.Mild, WeatherTips.tipFor(mild))
        assertEquals(WeatherTip.Dry, WeatherTips.tipFor(mild.copy(humidityPercent = 30)))
        assertEquals(WeatherTip.Hot, WeatherTips.tipFor(mild.copy(todayHighCelsius = 37.0, humidityPercent = 30)))
        assertEquals(WeatherTip.Rain, WeatherTips.tipFor(mild.copy(todayHighCelsius = 37.0, rainChancePercent = 80)))
        assertEquals(WeatherTip.Rain, WeatherTips.tipFor(mild.copy(rainMillimetres = 4.5)))
    }

    @Test
    fun findsATownAndReadsItsWeather() = runTest {
        val town = repository.searchPlaces("Kolkata").first()
        assertEquals("Kolkata", town.name)
        assertEquals("West Bengal, India", town.region)

        repository.setPlace(town)
        val weather = repository.observeWeather().filterNotNull().first()
        assertEquals(31, weather.temperatureCelsius)
        assertEquals(WeatherTip.Rain, weather.tip)
    }

    @Test
    fun theTownAndLastReadingStayOnThePhone() = runTest {
        val town = repository.searchPlaces("Kolkata").first()
        repository.setPlace(town)
        repository.observeWeather().filterNotNull().first()

        val offline = OpenMeteoWeatherRepository(
            HttpClient(MockEngine { respond("", HttpStatusCode.ServiceUnavailable) }),
            store,
        )
        assertEquals(town, offline.place.value)
        assertEquals(31, offline.observeWeather().filterNotNull().first().temperatureCelsius)
    }

    /** Answers at once on the test dispatcher; Ktor's mock engine runs on real threads. */
    private class FakeWeather : WeatherRepository {
        override val place = MutableStateFlow<WeatherPlace?>(null)

        override fun observeWeather(): Flow<Weather?> = flowOf(null)

        override suspend fun searchPlaces(query: String): List<WeatherPlace> =
            listOf(WeatherPlace("Kolkata", "West Bengal, India", 22.5, 88.3))

        override fun setPlace(place: WeatherPlace) {
            this.place.value = place
        }
    }

    @Test
    fun theSheetSearchesAndPicksATown() = runTest {
        val vm = WeatherViewModel(FakeWeather())
        keepCollecting(vm.uiState)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasPlace)

        vm.onOpenSheet()
        vm.onQueryChanged("Kolkata")
        vm.onSearch()
        advanceUntilIdle()
        val found = vm.uiState.value.search.results
        assertEquals(1, found.size)

        vm.onPlacePicked(found.single())
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasPlace)
        assertFalse(vm.uiState.value.showSheet)
    }

    private companion object {
        val GEOCODING = """
            {"results":[{"id":1275004,"name":"Kolkata","latitude":22.56263,"longitude":88.36304,
            "country":"India","admin1":"West Bengal"}],"generationtime_ms":0.5}
        """.trimIndent()
        val FORECAST = """
            {"latitude":22.5,"longitude":88.375,"current":{"time":"2026-12-22T14:00","interval":900,
            "temperature_2m":30.6,"relative_humidity_2m":55},"daily":{"time":["2026-12-22","2026-12-23"],
            "temperature_2m_max":[32.1,31.0],"precipitation_sum":[0.0,6.2],
            "precipitation_probability_max":[20,75]}}
        """.trimIndent()
    }
}
