package com.bageecha.feature.settings.presentation.screen

import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.TextSize

/** Everything Settings can do, grouped so the screen takes one argument for it. */
data class SettingsActions(
    val onOpenPlus: () -> Unit = {},
    val onTextSize: (TextSize) -> Unit = {},
    val onOpenLanguages: () -> Unit = {},
    val onCloseLanguages: () -> Unit = {},
    val onLanguagePicked: (AppLanguage) -> Unit = {},
    val onNotifications: (Boolean) -> Unit = {},
    val onToggleOwnKey: () -> Unit = {},
    val onSignOut: () -> Unit = {},
)
