package com.bageecha.feature.settings.domain

import kotlinx.coroutines.flow.StateFlow

/** App settings, kept on this phone. */
interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    fun setLanguage(language: AppLanguage)

    fun setTextSize(textSize: TextSize)

    fun setNotificationsOn(on: Boolean)
}
