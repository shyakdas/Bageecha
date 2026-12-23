package com.bageecha.feature.settings.domain

import kotlinx.coroutines.flow.StateFlow

/** App settings, kept on this phone. */
interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    fun setLanguage(language: AppLanguage)

    fun setTextSize(textSize: TextSize)

    fun setThemeMode(mode: ThemeMode)

    fun setNotificationsOn(on: Boolean)

    /** The language the plant helper's mic listens for, kept apart from the app language. */
    fun setSpeechLanguage(language: AppLanguage)
}
