package com.bageecha.feature.onboarding.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.onboarding.presentation.WelcomeViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WelcomeRoute(
    onGetStarted: () -> Unit,
    viewModel: WelcomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WelcomeScreen(
        state = state,
        onLanguagePicked = viewModel::onLanguagePicked,
        onGetStarted = onGetStarted,
    )
}
