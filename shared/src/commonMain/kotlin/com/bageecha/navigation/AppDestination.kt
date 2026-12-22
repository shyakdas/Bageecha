package com.bageecha.navigation

import kotlinx.serialization.Serializable

/** Every screen in the app, as type-safe navigation routes. */
sealed interface AppDestination {
    @Serializable
    data object Welcome : AppDestination

    @Serializable
    data object SignIn : AppDestination

    @Serializable
    data class VerifyCode(val phoneNumber: String) : AppDestination

    @Serializable
    data object Today : AppDestination

    @Serializable
    data object Garden : AppDestination

    @Serializable
    data object Reminders : AppDestination

    @Serializable
    data object Settings : AppDestination

    @Serializable
    data object Scan : AppDestination

    @Serializable
    data class PlantDetail(val plantId: String) : AppDestination

    @Serializable
    data class Bed(val bedId: String) : AppDestination

    @Serializable
    data class Talk(val plantId: String) : AppDestination

    @Serializable
    data object AddPlant : AppDestination

    @Serializable
    data object Plus : AppDestination

    @Serializable
    data object Profile : AppDestination
}
