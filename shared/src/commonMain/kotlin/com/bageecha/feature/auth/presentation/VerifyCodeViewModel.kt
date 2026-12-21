package com.bageecha.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.auth.data.FakeAuthRepository
import com.bageecha.feature.auth.domain.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VerifyCodeUiState(
    val phoneNumber: String,
    val code: String = "",
    val secondsLeft: Int = VerifyCodeViewModel.RESEND_SECONDS,
    val suggestedCode: String? = null,
    val isVerifying: Boolean = false,
    val showError: Boolean = false,
) {
    val isComplete: Boolean get() = code.length == FakeAuthRepository.CODE_LENGTH
}

/** Keys on the code screen's number pad. */
sealed interface CodeKey {
    data class Digit(val value: Char) : CodeKey

    data object Delete : CodeKey
}

class VerifyCodeViewModel(
    phoneNumber: String,
    private val auth: AuthRepository,
    private val smsDelayMillis: Long = SMS_DELAY_MILLIS,
    private val autofillStepMillis: Long = AUTOFILL_STEP_MILLIS,
) : ViewModel() {
    private val state = MutableStateFlow(VerifyCodeUiState(phoneNumber = phoneNumber))
    val uiState: StateFlow<VerifyCodeUiState> = state.asStateFlow()

    private val eventChannel = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the code is accepted. */
    val verified: Flow<Unit> = eventChannel.receiveAsFlow()

    private var timer: Job? = null

    init {
        startTimer()
        viewModelScope.launch {
            delay(smsDelayMillis)
            state.update { if (it.code.isEmpty()) it.copy(suggestedCode = FakeAuthRepository.DemoCode) else it }
        }
    }

    fun onKey(key: CodeKey) {
        if (state.value.isVerifying) return
        state.update { current ->
            val code = when (key) {
                CodeKey.Delete -> current.code.dropLast(1)
                is CodeKey.Digit -> if (current.isComplete) current.code else current.code + key.value
            }
            current.copy(code = code, suggestedCode = null, showError = false)
        }
    }

    /** Types the code from Messages one digit at a time, like the system autofill. */
    fun onUseSuggestedCode() {
        val suggestion = state.value.suggestedCode ?: return
        state.update { it.copy(code = "", suggestedCode = null) }
        viewModelScope.launch {
            suggestion.forEach { digit ->
                delay(autofillStepMillis)
                state.update { it.copy(code = it.code + digit) }
            }
        }
    }

    fun onResend() {
        if (state.value.secondsLeft > 0) return
        viewModelScope.launch { auth.sendCode(state.value.phoneNumber) }
        startTimer()
    }

    fun onVerify() {
        val current = state.value
        if (!current.isComplete || current.isVerifying) return
        state.update { it.copy(isVerifying = true) }
        viewModelScope.launch {
            val result = auth.verifyCode(current.phoneNumber, current.code)
            state.update { it.copy(isVerifying = false, showError = result.isFailure) }
            if (result.isSuccess) eventChannel.send(Unit)
        }
    }

    private fun startTimer() {
        timer?.cancel()
        state.update { it.copy(secondsLeft = RESEND_SECONDS) }
        timer = viewModelScope.launch {
            while (state.value.secondsLeft > 0) {
                delay(ONE_SECOND_MILLIS)
                state.update { it.copy(secondsLeft = it.secondsLeft - 1) }
            }
        }
    }

    companion object {
        const val RESEND_SECONDS = 24
        private const val SMS_DELAY_MILLIS = 1_100L
        private const val AUTOFILL_STEP_MILLIS = 120L
        private const val ONE_SECOND_MILLIS = 1_000L
    }
}
