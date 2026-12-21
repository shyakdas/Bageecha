package com.bageecha.feature.today.data

import com.bageecha.feature.today.domain.WeatherRepository
import com.bageecha.feature.today.domain.WeatherTip

class FakeWeatherRepository : WeatherRepository {
    override suspend fun todayTip(): WeatherTip = WeatherTip(
        temperatureCelsius = SAMPLE_TEMPERATURE,
        tip = "Dry today. Water before 10 AM tomorrow.",
    )

    private companion object {
        const val SAMPLE_TEMPERATURE = 31
    }
}
