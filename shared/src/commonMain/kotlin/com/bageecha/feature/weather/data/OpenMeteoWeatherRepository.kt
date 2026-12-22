package com.bageecha.feature.weather.data

import com.bageecha.core.data.KeyValueStore
import com.bageecha.core.data.enumOrDefault
import com.bageecha.feature.weather.domain.Weather
import com.bageecha.feature.weather.domain.WeatherPlace
import com.bageecha.feature.weather.domain.WeatherReading
import com.bageecha.feature.weather.domain.WeatherRepository
import com.bageecha.feature.weather.domain.WeatherTip
import com.bageecha.feature.weather.domain.WeatherTips
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Weather from Open-Meteo (open-meteo.com), which needs no account or key. The town is kept on this
 * phone with its last reading, so Today shows the weather straight away and offline.
 */
class OpenMeteoWeatherRepository(
    private val client: HttpClient,
    private val store: KeyValueStore,
    private val refreshEvery: Duration = 1.hours,
) : WeatherRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val chosen = MutableStateFlow(loadPlace())

    override val place: StateFlow<WeatherPlace?> = chosen.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeWeather(): Flow<Weather?> = chosen.flatMapLatest { place ->
        if (place == null) {
            flowOf(null)
        } else {
            flow {
                loadLast(place)?.let { emit(it) }
                while (true) {
                    val fresh = runCatching { fetch(place) }.getOrNull()
                    if (fresh != null) {
                        saveLast(fresh)
                        emit(fresh)
                    }
                    delay(refreshEvery)
                }
            }
        }
    }

    override suspend fun searchPlaces(query: String): List<WeatherPlace> {
        val name = query.trim()
        if (name.length < MIN_QUERY) return emptyList()
        val response = client.get(GEOCODING_URL) {
            parameter("name", name)
            parameter("count", MAX_RESULTS)
            parameter("language", "en")
            parameter("format", "json")
        }
        check(response.status.isSuccess()) { "Town search failed: ${response.status}" }
        val body = json.decodeFromString(GeocodingResponse.serializer(), response.bodyAsText())
        return body.results.orEmpty().map { result ->
            WeatherPlace(
                name = result.name,
                region = listOfNotNull(result.admin1, result.country).distinct().joinToString(", ").ifEmpty { null },
                latitude = result.latitude,
                longitude = result.longitude,
            )
        }
    }

    override fun setPlace(place: WeatherPlace) {
        store.putString(KEY_PLACE, json.encodeToString(StoredPlace.serializer(), StoredPlace.from(place)))
        chosen.value = place
    }

    private suspend fun fetch(place: WeatherPlace): Weather {
        val response = client.get(FORECAST_URL) {
            parameter("latitude", place.latitude)
            parameter("longitude", place.longitude)
            parameter("current", "temperature_2m,relative_humidity_2m")
            parameter("daily", "temperature_2m_max,precipitation_sum,precipitation_probability_max")
            parameter("forecast_days", FORECAST_DAYS)
            parameter("timezone", "auto")
        }
        check(response.status.isSuccess()) { "Weather failed: ${response.status}" }
        val body = json.decodeFromString(ForecastResponse.serializer(), response.bodyAsText())
        val reading = WeatherReading(
            temperatureCelsius = body.current.temperature,
            humidityPercent = body.current.humidity.roundToInt(),
            rainChancePercent = body.daily.rainChance.filterNotNull().maxOrNull()?.roundToInt() ?: 0,
            rainMillimetres = body.daily.rainSum.filterNotNull().sum(),
            todayHighCelsius = body.daily.high.firstOrNull() ?: body.current.temperature,
        )
        return Weather(place, reading.temperatureCelsius.roundToInt(), WeatherTips.tipFor(reading))
    }

    private fun loadPlace(): WeatherPlace? = store.getString(KEY_PLACE)?.let { text ->
        runCatching { json.decodeFromString(StoredPlace.serializer(), text).toPlace() }.getOrNull()
    }

    private fun loadLast(place: WeatherPlace): Weather? = store.getString(KEY_LAST)?.let { text ->
        runCatching { json.decodeFromString(StoredWeather.serializer(), text) }.getOrNull()
            ?.takeIf { it.place.toPlace() == place }
            ?.let { Weather(place, it.temperatureCelsius, enumOrDefault(it.tip, WeatherTip.Mild)) }
    }

    private fun saveLast(weather: Weather) {
        val stored = StoredWeather(StoredPlace.from(weather.place), weather.temperatureCelsius, weather.tip.name)
        store.putString(KEY_LAST, json.encodeToString(StoredWeather.serializer(), stored))
    }

    @Serializable
    private data class StoredPlace(
        val name: String,
        val region: String? = null,
        val latitude: Double,
        val longitude: Double,
        val fromDevice: Boolean = false,
    ) {
        fun toPlace() = WeatherPlace(name, region, latitude, longitude, fromDevice)

        companion object {
            fun from(place: WeatherPlace) =
                StoredPlace(place.name, place.region, place.latitude, place.longitude, place.fromDevice)
        }
    }

    @Serializable
    private data class StoredWeather(val place: StoredPlace, val temperatureCelsius: Int, val tip: String)

    @Serializable
    private data class GeocodingResponse(val results: List<GeocodingResult>? = null)

    @Serializable
    private data class GeocodingResult(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val country: String? = null,
        val admin1: String? = null,
    )

    @Serializable
    private data class ForecastResponse(val current: Current, val daily: Daily)

    @Serializable
    private data class Current(
        @SerialName("temperature_2m") val temperature: Double,
        @SerialName("relative_humidity_2m") val humidity: Double,
    )

    @Serializable
    private data class Daily(
        @SerialName("temperature_2m_max") val high: List<Double?> = emptyList(),
        @SerialName("precipitation_sum") val rainSum: List<Double?> = emptyList(),
        @SerialName("precipitation_probability_max") val rainChance: List<Double?> = emptyList(),
    )

    private companion object {
        const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
        const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
        const val KEY_PLACE = "weather_place"
        const val KEY_LAST = "weather_last"
        const val MIN_QUERY = 2
        const val MAX_RESULTS = 5
        const val FORECAST_DAYS = 2
    }
}
