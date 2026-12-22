package com.bageecha.feature.today.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.today.presentation.TodayViewModel
import com.bageecha.feature.weather.presentation.WeatherCard
import com.bageecha.ui.notifications.AskNotificationsOnce
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TodayRoute(
    onOpenPlant: (String) -> Unit,
    onScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddPlant: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AskNotificationsOnce()
    TodayScreen(
        state = state,
        onActionSelected = viewModel::onActionSelected,
        onToggleDone = viewModel::onToggleDone,
        onOpenPlant = onOpenPlant,
        onScan = onScan,
        onOpenSettings = onOpenSettings,
        onAddPlant = onAddPlant,
        onRetry = viewModel::onRetry,
        onSignOut = viewModel::onSignOut,
        weather = { modifier -> WeatherCard(modifier) },
    )
}
