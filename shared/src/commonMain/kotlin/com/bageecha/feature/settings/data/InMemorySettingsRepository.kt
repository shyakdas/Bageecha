package com.bageecha.feature.settings.data

import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.AppSettings
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.settings.domain.TextSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class InMemorySettingsRepository(
    initial: AppSettings = AppSettings(),
) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<AppSettings> = state.asStateFlow()

    override fun setLanguage(language: AppLanguage) = state.update { it.copy(language = language) }

    override fun setTextSize(textSize: TextSize) = state.update { it.copy(textSize = textSize) }

    override fun setNotificationsOn(on: Boolean) = state.update { it.copy(notificationsOn = on) }

    override fun setOwnAiKeyAdded(added: Boolean) = state.update { it.copy(ownAiKeyAdded = added) }
}
