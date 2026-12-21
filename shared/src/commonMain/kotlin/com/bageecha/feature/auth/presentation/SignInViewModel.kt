package com.bageecha.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.SignInMethod
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInUiState(
    val phoneNumber: String = "",
    val isBusy: Boolean = false,
    val showError: Boolean = false,
) {
    val canSendCode: Boolean get() = phoneNumber.length == PHONE_DIGITS && !isBusy

    companion object {
        const val PHONE_DIGITS = 10
    }
}

sealed interface SignInEvent {
    data class CodeSent(val phoneNumber: String) : SignInEvent

    data object SignedIn : SignInEvent
}

class SignInViewModel(
    private val auth: AuthRepository,
) : ViewModel() {
    private val state = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = state.asStateFlow()

    private val eventChannel = Channel<SignInEvent>(Channel.BUFFERED)
    val events: Flow<SignInEvent> = eventChannel.receiveAsFlow()

    /** Keeps digits only, up to 10, so the field never holds a number that can't be sent. */
    fun onPhoneChanged(input: String) {
        val digits = input.filter { it.isDigit() }.take(SignInUiState.PHONE_DIGITS)
        state.update { it.copy(phoneNumber = digits, showError = false) }
    }

    fun onSendCode() {
        val phone = state.value.phoneNumber
        if (!state.value.canSendCode) return
        perform { auth.sendCode(phone).map { SignInEvent.CodeSent(phone) } }
    }

    fun onSignInWith(method: SignInMethod) {
        if (state.value.isBusy) return
        perform { auth.signInWith(method).map { SignInEvent.SignedIn } }
    }

    private fun perform(block: suspend () -> Result<SignInEvent>) {
        state.update { it.copy(isBusy = true, showError = false) }
        viewModelScope.launch {
            val result = block()
            state.update { it.copy(isBusy = false, showError = result.isFailure) }
            result.onSuccess { eventChannel.send(it) }
        }
    }
}
