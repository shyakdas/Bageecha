package com.bageecha.feature.auth.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.auth.presentation.SignInEvent
import com.bageecha.feature.auth.presentation.SignInViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SignInRoute(
    onBack: () -> Unit,
    onCodeSent: (String) -> Unit,
    onSignedIn: () -> Unit,
    viewModel: SignInViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SignInEvent.CodeSent -> onCodeSent(event.phoneNumber)
                SignInEvent.SignedIn -> onSignedIn()
            }
        }
    }
    SignInScreen(
        state = state,
        onBack = onBack,
        onPhoneChanged = viewModel::onPhoneChanged,
        onSendCode = viewModel::onSendCode,
        onSignInWithGoogle = viewModel::onSignInWithGoogle,
    )
}
