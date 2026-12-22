package com.bageecha.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.privacy.DataSharing
import com.bageecha.core.privacy.DataSharingRepository
import com.bageecha.core.privacy.InMemoryDataSharingRepository
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.AppSettings
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.settings.domain.TextSize
import com.bageecha.feature.settings.domain.ThemeMode
import com.bageecha.feature.tips.domain.TipsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val owner: Owner? = null,
    val plantCount: Int = 0,
    val settings: AppSettings = AppSettings(),
    val dataSharing: DataSharing = DataSharing(),
    val isPlus: Boolean = false,
    val showLanguageSheet: Boolean = false,
    val showThemeSheet: Boolean = false,
)

/** The bottom sheet open over Settings, if any. */
enum class SettingsSheet { Language, Theme }

@Suppress("LongParameterList", "TooManyFunctions") // Defaults keep the tests short; Koin passes every dependency.
class SettingsViewModel(
    private val settings: SettingsRepository,
    private val auth: AuthRepository,
    garden: GardenRepository,
    plus: PlusRepository,
    private val tips: TipsRepository,
    private val dataSharing: DataSharingRepository = InMemoryDataSharingRepository(),
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val openSheet = MutableStateFlow<SettingsSheet?>(null)
    private val signedOutChannel = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the owner has signed out. */
    val signedOut: Flow<Unit> = signedOutChannel.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        auth.owner,
        garden.observeStats(),
        combine(settings.settings, dataSharing.sharing) { current, sharing -> current to sharing },
        plus.status,
        openSheet,
    ) { owner, stats, (current, sharing), plusStatus, sheet ->
        SettingsUiState(
            owner = owner,
            plantCount = stats.plants,
            settings = current,
            dataSharing = sharing,
            isPlus = plusStatus.isSubscribed,
            showLanguageSheet = sheet == SettingsSheet.Language,
            showThemeSheet = sheet == SettingsSheet.Theme,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState())

    fun onTextSize(textSize: TextSize) {
        if (settings.settings.value.textSize != textSize) {
            analytics.logEvent(AnalyticsEvent.TextSizeChanged(textSize.name.lowercase()))
        }
        settings.setTextSize(textSize)
    }

    fun onOpenLanguages() {
        analytics.logEvent(AnalyticsEvent.SheetOpened(AnalyticsEvent.Sheet.Language))
        openSheet.value = SettingsSheet.Language
    }

    fun onLanguagePicked(language: AppLanguage) {
        analytics.logEvent(AnalyticsEvent.LanguageChanged(language.tag))
        settings.setLanguage(language)
        openSheet.value = null
    }

    fun onOpenThemes() {
        analytics.logEvent(AnalyticsEvent.SheetOpened(AnalyticsEvent.Sheet.Theme))
        openSheet.value = SettingsSheet.Theme
    }

    fun onThemePicked(mode: ThemeMode) {
        analytics.logEvent(AnalyticsEvent.ThemeChanged(mode.name.lowercase()))
        settings.setThemeMode(mode)
        openSheet.value = null
    }

    fun onCloseSheet() {
        openSheet.value = null
    }

    fun onNotifications(on: Boolean) {
        analytics.logEvent(AnalyticsEvent.NotificationsToggled(on))
        settings.setNotificationsOn(on)
    }

    /** Usage data (Analytics, Performance Monitoring). Not logged, so switching it off sends nothing. */
    fun onUsageData(enabled: Boolean) = dataSharing.setUsageData(enabled)

    /** Crash reports (Crashlytics). Not logged, like the usage data switch. */
    fun onCrashReports(enabled: Boolean) = dataSharing.setCrashReports(enabled)

    /** Starts the first-run tips over; the first one shows straight away. */
    fun onShowTipsAgain() {
        analytics.logEvent(AnalyticsEvent.TipsRestarted)
        tips.reset()
    }

    fun onSignOut() {
        analytics.logEvent(AnalyticsEvent.SignedOut)
        viewModelScope.launch {
            auth.signOut()
            signedOutChannel.send(Unit)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
