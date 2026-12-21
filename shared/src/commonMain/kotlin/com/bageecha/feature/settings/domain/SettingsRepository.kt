package com.bageecha.feature.settings.domain

import kotlinx.coroutines.flow.StateFlow

/** App settings. Kept in memory for the UI build; DataStore comes with the backend work. */
interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    fun setLanguage(language: AppLanguage)

    fun setTextSize(textSize: TextSize)

    fun setNotificationsOn(on: Boolean)

    fun setOwnAiKeyAdded(added: Boolean)
}
