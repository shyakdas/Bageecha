package com.bageecha.feature.settings.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.settings.presentation.SettingsViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Profile: who is signed in, the privacy policy and data sharing switches, the app version and Sign out. */
@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The app root sends everyone back to Welcome when the owner signs out.
    ProfileScreen(
        state = state,
        onBack = onBack,
        onSignOut = viewModel::onSignOut,
        onUsageData = viewModel::onUsageData,
        onCrashReports = viewModel::onCrashReports,
    )
}
