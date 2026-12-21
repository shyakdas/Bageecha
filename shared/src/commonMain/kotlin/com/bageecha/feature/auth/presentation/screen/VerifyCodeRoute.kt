package com.bageecha.feature.auth.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.auth.presentation.VerifyCodeViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun VerifyCodeRoute(
    phoneNumber: String,
    onBack: () -> Unit,
    onVerified: () -> Unit,
    viewModel: VerifyCodeViewModel = koinViewModel { parametersOf(phoneNumber) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.verified.collect { onVerified() } }
    LaunchedEffect(state.isComplete) { if (state.isComplete) viewModel.onVerify() }
    VerifyCodeScreen(
        state = state,
        onBack = onBack,
        onKey = viewModel::onKey,
        onUseSuggestedCode = viewModel::onUseSuggestedCode,
        onResend = viewModel::onResend,
        onVerify = viewModel::onVerify,
    )
}
