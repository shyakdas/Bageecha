package com.bageecha.feature.weather.domain

/**
 * The phone's rough (network) position, named as a town. Android reads it from LocationManager and
 * names it with Geocoder; iOS uses CoreLocation through a Swift bridge. It needs location permission.
 */
interface DeviceLocation {
    /**
     * One rough fix as a place with [WeatherPlace.fromDevice] set; its name is blank when the phone
     * couldn't name the town. Null when there is no permission or no fix.
     */
    suspend fun locate(): WeatherPlace?
}
