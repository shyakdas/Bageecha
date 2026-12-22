package com.bageecha.feature.settings.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.settings.presentation.SettingsViewModel
import com.bageecha.ui.notifications.askIfNeeded
import com.bageecha.ui.notifications.rememberNotificationPermission
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoute(
    onOpenProfile: () -> Unit,
    onOpenPlus: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notifications = rememberNotificationPermission()
    SettingsScreen(
        state = state,
        actions = SettingsActions(
            onOpenProfile = onOpenProfile,
            onOpenPlus = onOpenPlus,
            onTextSize = viewModel::onTextSize,
            onOpenLanguages = viewModel::onOpenLanguages,
            onLanguagePicked = viewModel::onLanguagePicked,
            onOpenThemes = viewModel::onOpenThemes,
            onThemePicked = viewModel::onThemePicked,
            onCloseSheet = viewModel::onCloseSheet,
            onNotifications = { on ->
                viewModel.onNotifications(on)
                // Switching reminders on is the moment to ask the phone to let them show.
                if (on) notifications.askIfNeeded()
            },
            onTurnOnPhoneNotifications = {
                if (notifications.canAskPhone) notifications.request() else notifications.openSettings()
            },
            onShowTips = viewModel::onShowTipsAgain,
            onUsageData = viewModel::onUsageData,
            onCrashReports = viewModel::onCrashReports,
        ),
        notificationsBlocked = !notifications.isGranted,
    )
}
