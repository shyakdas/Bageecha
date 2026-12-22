package com.bageecha.feature.onboarding.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class WelcomeUiState(
    val languages: List<AppLanguage> = AppLanguage.entries,
    val selected: AppLanguage = AppLanguage.English,
)

class WelcomeViewModel(
    private val settings: SettingsRepository,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    val uiState: StateFlow<WelcomeUiState> = settings.settings
        .map { WelcomeUiState(selected = it.language) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WelcomeUiState())

    fun onLanguagePicked(language: AppLanguage) {
        analytics.logEvent(AnalyticsEvent.WelcomeLanguagePicked(language.tag))
        settings.setLanguage(language)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
