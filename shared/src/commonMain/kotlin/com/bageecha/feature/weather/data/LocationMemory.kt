package com.bageecha.feature.weather.data

import com.bageecha.core.data.KeyValueStore

/**
 * What this phone remembers about the location ask: when Bageecha last asked for the phone's location
 * (for [com.bageecha.feature.weather.domain.LocationAskRule]) and when it last read it. Epoch milliseconds.
 */
class LocationMemory(private val store: KeyValueStore) {
    fun askedAt(): List<Long> = store.getString(KEY_ASKS).orEmpty().split(SEPARATOR).mapNotNull { it.toLongOrNull() }

    fun saveAsks(times: List<Long>) = store.putString(KEY_ASKS, times.joinToString(SEPARATOR))

    fun locatedAt(): Long? = store.getString(KEY_LOCATED)?.toLongOrNull()

    fun saveLocatedAt(millis: Long) = store.putString(KEY_LOCATED, millis.toString())

    private companion object {
        const val KEY_ASKS = "weather_location_asks"
        const val KEY_LOCATED = "weather_location_read"
        const val SEPARATOR = ","
    }
}
