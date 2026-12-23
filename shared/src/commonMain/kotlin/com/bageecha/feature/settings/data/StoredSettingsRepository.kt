package com.bageecha.feature.settings.data

import com.bageecha.core.data.KeyValueStore
import com.bageecha.core.data.enumOrDefault
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.AppSettings
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.settings.domain.TextSize
import com.bageecha.feature.settings.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Settings saved on this phone, so they are there before sign-in and survive a restart. */
class StoredSettingsRepository(
    private val store: KeyValueStore,
) : SettingsRepository {
    private val state = MutableStateFlow(load())
    override val settings: StateFlow<AppSettings> = state.asStateFlow()

    override fun setLanguage(language: AppLanguage) {
        store.putString(KEY_LANGUAGE, language.name)
        state.update { it.copy(language = language) }
    }

    override fun setTextSize(textSize: TextSize) {
        store.putString(KEY_TEXT_SIZE, textSize.name)
        state.update { it.copy(textSize = textSize) }
    }

    override fun setThemeMode(mode: ThemeMode) {
        store.putString(KEY_THEME, mode.name)
        state.update { it.copy(themeMode = mode) }
    }

    override fun setNotificationsOn(on: Boolean) {
        store.putString(KEY_NOTIFICATIONS, on.toString())
        state.update { it.copy(notificationsOn = on) }
    }

    override fun setSpeechLanguage(language: AppLanguage) {
        store.putString(KEY_SPEECH_LANGUAGE, language.name)
        state.update { it.copy(speechLanguage = language) }
    }

    private fun load(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            language = enumOrDefault(store.getString(KEY_LANGUAGE), defaults.language),
            textSize = enumOrDefault(store.getString(KEY_TEXT_SIZE), defaults.textSize),
            themeMode = enumOrDefault(store.getString(KEY_THEME), defaults.themeMode),
            notificationsOn = store.getString(KEY_NOTIFICATIONS)?.toBooleanStrictOrNull() ?: defaults.notificationsOn,
            speechLanguage = store.getString(KEY_SPEECH_LANGUAGE)?.let { saved ->
                AppLanguage.entries.firstOrNull { it.name == saved }
            },
        )
    }

    private companion object {
        const val KEY_LANGUAGE = "language"
        const val KEY_TEXT_SIZE = "text_size"
        const val KEY_THEME = "theme"
        const val KEY_NOTIFICATIONS = "notifications_on"
        const val KEY_SPEECH_LANGUAGE = "speech_language"
    }
}
