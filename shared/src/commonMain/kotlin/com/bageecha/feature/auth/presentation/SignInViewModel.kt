package com.bageecha.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.SignInException
import com.bageecha.feature.auth.domain.SignInProblem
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
    /** Why the last try didn't work, or null. A cancelled Google sheet shows nothing. */
    val problem: SignInProblem? = null,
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
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val state = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = state.asStateFlow()

    private val eventChannel = Channel<SignInEvent>(Channel.BUFFERED)
    val events: Flow<SignInEvent> = eventChannel.receiveAsFlow()

    /** Keeps digits only, up to 10, so the field never holds a number that can't be sent. */
    fun onPhoneChanged(input: String) {
        val digits = input.filter { it.isDigit() }.take(SignInUiState.PHONE_DIGITS)
        state.update { it.copy(phoneNumber = digits, problem = null) }
    }

    fun onSendCode() {
        val phone = state.value.phoneNumber
        if (!state.value.canSendCode) return
        perform(AnalyticsEvent.SignInMethod.Phone) {
            auth.sendCode(AuthRepository.COUNTRY_CODE + phone).map { SignInEvent.CodeSent(phone) }
        }
    }

    fun onSignInWithGoogle() {
        if (state.value.isBusy) return
        perform(AnalyticsEvent.SignInMethod.Google) { auth.signInWithGoogle().map { SignInEvent.SignedIn } }
    }

    private fun perform(method: AnalyticsEvent.SignInMethod, block: suspend () -> Result<SignInEvent>) {
        analytics.logEvent(AnalyticsEvent.SignInStarted(method))
        state.update { it.copy(isBusy = true, problem = null) }
        viewModelScope.launch {
            val result = block()
            val problem = result.exceptionOrNull()?.toProblem()
            state.update { it.copy(isBusy = false, problem = problem) }
            problem?.let { analytics.logEvent(AnalyticsEvent.SignInFailed(method, it.analyticsReason)) }
            result.onSuccess { event ->
                analytics.logEvent(
                    when (event) {
                        is SignInEvent.CodeSent -> AnalyticsEvent.SignInCodeSent
                        SignInEvent.SignedIn -> AnalyticsEvent.SignInCompleted(method)
                    },
                )
                eventChannel.send(event)
            }
        }
    }
}

/** The problem as a short fixed word for analytics, such as `wrong_code`. */
internal val SignInProblem.analyticsReason: String
    get() = when (this) {
        SignInProblem.WrongCode -> "wrong_code"
        SignInProblem.TooManyTries -> "too_many_tries"
        SignInProblem.NotSetUp -> "not_set_up"
        SignInProblem.Cancelled -> "cancelled"
        SignInProblem.Other -> "other"
    }

/** The problem to show for a failed sign-in step, or null when the person cancelled it themselves. */
internal fun Throwable.toProblem(): SignInProblem? =
    ((this as? SignInException)?.problem ?: SignInProblem.Other).takeIf { it != SignInProblem.Cancelled }
