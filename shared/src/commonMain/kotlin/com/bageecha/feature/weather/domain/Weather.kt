package com.bageecha.feature.weather.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** A town picked for the weather, as the geocoder names it. */
data class WeatherPlace(
    /** The town's name; blank when the phone's location couldn't be named (the app then says "Your area"). */
    val name: String,
    /** State or country, to tell two towns of the same name apart. */
    val region: String?,
    val latitude: Double,
    val longitude: Double,
    /** True when it came from the phone's location rather than a town picked by name. */
    val fromDevice: Boolean = false,
)

/** What today's weather means for the garden. */
enum class WeatherTip { Rain, Hot, Dry, Mild }

data class Weather(
    val place: WeatherPlace,
    val temperatureCelsius: Int,
    val tip: WeatherTip,
)

/** The raw readings the tip is worked out from. */
data class WeatherReading(
    val temperatureCelsius: Double,
    val humidityPercent: Int,
    /** Today's and tomorrow's highest chance of rain, 0 to 100. */
    val rainChancePercent: Int,
    /** Rain expected today and tomorrow together, in millimetres. */
    val rainMillimetres: Double,
    val todayHighCelsius: Double,
)

object WeatherTips {
    private const val RAIN_CHANCE = 60
    private const val RAIN_MM = 2.0
    private const val HOT_CELSIUS = 35.0
    private const val DRY_HUMIDITY = 40

    /** Rain first (skip watering), then heat (water early), then dry air (check small pots). */
    fun tipFor(reading: WeatherReading): WeatherTip = when {
        reading.rainChancePercent >= RAIN_CHANCE || reading.rainMillimetres >= RAIN_MM -> WeatherTip.Rain
        reading.todayHighCelsius >= HOT_CELSIUS -> WeatherTip.Hot
        reading.humidityPercent < DRY_HUMIDITY -> WeatherTip.Dry
        else -> WeatherTip.Mild
    }
}

/** Weather for the owner's town, from Open-Meteo: free, no account, no key. */
interface WeatherRepository {
    /** The town picked on this phone, or null until one is picked. */
    val place: StateFlow<WeatherPlace?>

    /** Weather for [place], refreshed now and then; null with no town, or before the first reading. */
    fun observeWeather(): Flow<Weather?>

    /** Towns matching [query], best first. */
    suspend fun searchPlaces(query: String): List<WeatherPlace>

    fun setPlace(place: WeatherPlace)
}
