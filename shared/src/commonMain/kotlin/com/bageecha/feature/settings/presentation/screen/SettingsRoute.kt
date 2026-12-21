package com.bageecha.feature.settings.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.settings.presentation.SettingsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoute(
    onOpenPlus: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.signedOut.collect { onSignedOut() } }
    SettingsScreen(
        state = state,
        actions = SettingsActions(
            onOpenPlus = onOpenPlus,
            onTextSize = viewModel::onTextSize,
            onOpenLanguages = viewModel::onOpenLanguages,
            onCloseLanguages = viewModel::onCloseLanguages,
            onLanguagePicked = viewModel::onLanguagePicked,
            onNotifications = viewModel::onNotifications,
            onToggleOwnKey = viewModel::onToggleOwnKey,
            onSignOut = viewModel::onSignOut,
        ),
    )
}
