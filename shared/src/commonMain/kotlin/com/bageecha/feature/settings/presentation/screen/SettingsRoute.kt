package com.bageecha.feature.settings.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.settings.presentation.SettingsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoute(
    onOpenProfile: () -> Unit,
    onOpenPlus: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
            onNotifications = viewModel::onNotifications,
            onShowTips = viewModel::onShowTipsAgain,
        ),
    )
}
