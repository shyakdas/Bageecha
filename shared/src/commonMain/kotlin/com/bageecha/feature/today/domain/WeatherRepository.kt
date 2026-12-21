package com.bageecha.feature.today.domain

/** Today's weather in a line, with the watering tip it leads to. */
data class WeatherTip(
    val temperatureCelsius: Int,
    val tip: String,
)

interface WeatherRepository {
    suspend fun todayTip(): WeatherTip
}
