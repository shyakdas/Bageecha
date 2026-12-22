package com.bageecha.feature.settings.presentation.screen

import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.TextSize
import com.bageecha.feature.settings.domain.ThemeMode

/** Everything Settings can do, grouped so the screen takes one argument for it. */
data class SettingsActions(
    val onOpenProfile: () -> Unit = {},
    val onOpenPlus: () -> Unit = {},
    val onTextSize: (TextSize) -> Unit = {},
    val onOpenLanguages: () -> Unit = {},
    val onLanguagePicked: (AppLanguage) -> Unit = {},
    val onOpenThemes: () -> Unit = {},
    val onThemePicked: (ThemeMode) -> Unit = {},
    val onCloseSheet: () -> Unit = {},
    val onNotifications: (Boolean) -> Unit = {},
    /** Asks the phone again, or opens its notification settings, when it keeps them off. */
    val onTurnOnPhoneNotifications: () -> Unit = {},
    val onShowTips: () -> Unit = {},
    val onUsageData: (Boolean) -> Unit = {},
    val onCrashReports: (Boolean) -> Unit = {},
    val onSignOut: () -> Unit = {},
)
