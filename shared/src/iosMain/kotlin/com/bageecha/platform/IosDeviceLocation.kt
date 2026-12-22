package com.bageecha.platform

import com.bageecha.feature.weather.domain.DeviceLocation
import com.bageecha.feature.weather.domain.WeatherPlace
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

/** The statuses [LocationBridge.authorization] reports. */
internal object LocationStatus {
    const val GRANTED = "granted"
    const val NOT_ASKED = "not_asked"
}

/** The phone's rough position from the Swift [LocationBridge] (CoreLocation, named by CLGeocoder). */
internal class IosDeviceLocation(private val bridge: LocationBridge) : DeviceLocation {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun locate(): WeatherPlace? {
        if (bridge.authorization() != LocationStatus.GRANTED) return null
        val text = withTimeoutOrNull(FIX_TIMEOUT) {
            suspendCancellableCoroutine<String?> { continuation ->
                bridge.locate { found -> if (continuation.isActive) continuation.resume(found) }
            }
        }
        val fix = text?.let { runCatching { json.decodeFromString(Fix.serializer(), it) }.getOrNull() }
        return fix?.let { WeatherPlace(it.name.orEmpty(), it.region, it.latitude, it.longitude, fromDevice = true) }
    }

    @Serializable
    private data class Fix(
        val latitude: Double,
        val longitude: Double,
        val name: String? = null,
        val region: String? = null,
    )

    private companion object {
        val FIX_TIMEOUT = 20.seconds
    }
}
