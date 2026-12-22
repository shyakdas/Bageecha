package com.bageecha.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.SignInProblem
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VerifyCodeUiState(
    val phoneNumber: String,
    val code: String = "",
    val secondsLeft: Int = VerifyCodeViewModel.RESEND_SECONDS,
    val isVerifying: Boolean = false,
    val problem: SignInProblem? = null,
) {
    val isComplete: Boolean get() = code.length == AuthRepository.CODE_LENGTH
}

/** Keys on the code screen's number pad. */
sealed interface CodeKey {
    data class Digit(val value: Char) : CodeKey

    data object Delete : CodeKey
}

class VerifyCodeViewModel(
    phoneNumber: String,
    private val auth: AuthRepository,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val state = MutableStateFlow(VerifyCodeUiState(phoneNumber = phoneNumber))
    val uiState: StateFlow<VerifyCodeUiState> = state.asStateFlow()

    private val eventChannel = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the owner is signed in, by the typed code or by the phone reading the text. */
    val verified: Flow<Unit> = eventChannel.receiveAsFlow()

    private var timer: Job? = null

    init {
        startTimer()
        viewModelScope.launch {
            auth.owner.filterNotNull().first()
            analytics.logEvent(AnalyticsEvent.SignInCompleted(AnalyticsEvent.SignInMethod.Phone))
            eventChannel.send(Unit)
        }
    }

    fun onKey(key: CodeKey) {
        if (state.value.isVerifying) return
        state.update { current ->
            val code = when (key) {
                CodeKey.Delete -> current.code.dropLast(1)
                is CodeKey.Digit -> if (current.isComplete) current.code else current.code + key.value
            }
            current.copy(code = code, problem = null)
        }
    }

    fun onResend() {
        if (state.value.secondsLeft > 0) return
        viewModelScope.launch {
            val result = auth.sendCode(AuthRepository.COUNTRY_CODE + state.value.phoneNumber)
            state.update { it.copy(problem = result.exceptionOrNull()?.toProblem()) }
            if (result.isSuccess) analytics.logEvent(AnalyticsEvent.SignInCodeSent)
        }
        startTimer()
    }

    fun onVerify() {
        val current = state.value
        if (!current.isComplete || current.isVerifying) return
        state.update { it.copy(isVerifying = true, problem = null) }
        viewModelScope.launch {
            val result = auth.verifyCode(current.code)
            // Signing in changes the owner, which sends the verified event above.
            val problem = result.exceptionOrNull()?.toProblem()
            state.update { it.copy(isVerifying = false, problem = problem) }
            problem?.let {
                analytics.logEvent(AnalyticsEvent.SignInFailed(AnalyticsEvent.SignInMethod.Phone, it.analyticsReason))
            }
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
        /** Firebase lets a new code be sent after about a minute. */
        const val RESEND_SECONDS = 60
        private const val ONE_SECOND_MILLIS = 1_000L
    }
}
