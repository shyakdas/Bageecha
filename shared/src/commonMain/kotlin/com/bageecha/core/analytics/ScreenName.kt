package com.bageecha.core.analytics

/**
 * Turns a navigation route into a screen name without the package or arguments, so the type-safe
 * route `com.bageecha.navigation.AppDestination.PlantDetail/{plantId}` becomes `plant-detail`, the
 * same shape as Picmorrow's screen names. Returns null for a missing or blank route.
 */
fun screenNameFor(route: String?): String? {
    val name = route
        ?.substringBefore('/')
        ?.substringBefore('?')
        ?.substringAfterLast('.')
        ?.takeIf { it.isNotBlank() }
        ?: return null
    return buildString {
        name.forEachIndexed { index, char ->
            if (char.isUpperCase() && index > 0) append('-')
            append(char.lowercaseChar())
        }
    }
}
