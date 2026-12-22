package com.bageecha.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSUserDefaults

actual object LocalAppLocale {
    private const val LANGUAGES_KEY = "AppleLanguages"
    private val current = staticCompositionLocalOf { "en" }

    @Composable
    actual infix fun provides(languageTag: String): ProvidedValue<*> {
        // Compose resources read NSLocale.preferredLanguages, which starts with AppleLanguages.
        NSUserDefaults.standardUserDefaults.setObject(listOf(languageTag), LANGUAGES_KEY)
        return current provides languageTag
    }
}
