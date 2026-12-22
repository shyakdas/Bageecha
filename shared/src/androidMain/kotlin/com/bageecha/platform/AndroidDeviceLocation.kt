package com.bageecha.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.bageecha.feature.weather.domain.DeviceLocation
import com.bageecha.feature.weather.domain.WeatherPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/**
 * The phone's rough position from the network location provider (no Play services): a recent last
 * known fix, else one fresh fix, else any older one. Geocoder names the town off the main thread.
 */
internal class AndroidDeviceLocation(private val context: Context) : DeviceLocation {
    override suspend fun locate(): WeatherPlace? {
        val manager = context.getSystemService(LocationManager::class.java)
        val fix = if (manager != null && hasPermission()) readFix(manager) else null
        return fix?.let { named(it) }
    }

    private suspend fun readFix(manager: LocationManager): Location? {
        val last = lastKnown(manager)
        val isFresh = last != null && System.currentTimeMillis() - last.time < FRESH_FOR.inWholeMilliseconds
        return if (isFresh) last else currentFix(manager) ?: last
    }

    private suspend fun named(fix: Location): WeatherPlace {
        val address = withContext(Dispatchers.IO) { addressOf(fix) }
        val name = address?.locality ?: address?.subAdminArea ?: address?.adminArea.orEmpty()
        val region = listOfNotNull(address?.adminArea, address?.countryName)
            .filter { it != name }
            .distinct()
            .joinToString(", ")
            .ifEmpty { null }
        return WeatherPlace(name, region, fix.latitude, fix.longitude, fromDevice = true)
    }

    private fun hasPermission(): Boolean = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ).any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission")
    private fun lastKnown(manager: LocationManager): Location? = PROVIDERS
        .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time }

    @SuppressLint("MissingPermission")
    private suspend fun currentFix(manager: LocationManager): Location? {
        if (!manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return null
        return withTimeoutOrNull(FIX_TIMEOUT) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancel = CancellationSignal()
                continuation.invokeOnCancellation { cancel.cancel() }
                runCatching {
                    LocationManagerCompat.getCurrentLocation(
                        manager,
                        LocationManager.NETWORK_PROVIDER,
                        cancel,
                        ContextCompat.getMainExecutor(context),
                    ) { fix -> if (continuation.isActive) continuation.resume(fix) }
                }.onFailure { if (continuation.isActive) continuation.resume(null) }
            }
        }
    }

    // getFromLocation's listener form needs API 33; this one is fine off the main thread.
    @Suppress("DEPRECATION")
    private fun addressOf(fix: Location): Address? = if (Geocoder.isPresent()) {
        runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocation(fix.latitude, fix.longitude, 1)?.firstOrNull()
        }.getOrNull()
    } else {
        null
    }

    private companion object {
        val PROVIDERS = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        val FRESH_FOR = 6.hours
        val FIX_TIMEOUT = 20.seconds
    }
}
