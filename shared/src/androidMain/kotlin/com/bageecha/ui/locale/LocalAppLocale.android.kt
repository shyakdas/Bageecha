package com.bageecha.ui.locale

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

actual object LocalAppLocale {
    @Composable
    actual infix fun provides(languageTag: String): ProvidedValue<*> {
        val base = LocalConfiguration.current
        val locale = remember(languageTag) { Locale.forLanguageTag(languageTag) }
        // Compose resources and date or number formatting read the default locale.
        useResourceLanguage(languageTag)
        val configuration = remember(base, locale) {
            Configuration(base).apply {
                setLocale(locale)
                setLayoutDirection(locale)
            }
        }
        return LocalConfiguration provides configuration
    }
}

actual fun useResourceLanguage(languageTag: String) {
    Locale.setDefault(Locale.forLanguageTag(languageTag))
}
