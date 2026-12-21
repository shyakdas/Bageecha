package com.bageecha.feature.auth.data

import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.auth.domain.SignInMethod
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Signs anyone in after a short pause. Replaced by Firebase Auth when the backend lands. */
class FakeAuthRepository(
    private val networkMillis: Long = NETWORK_MILLIS,
) : AuthRepository {
    private val current = MutableStateFlow<Owner?>(null)
    override val owner: StateFlow<Owner?> = current.asStateFlow()

    override suspend fun sendCode(phoneNumber: String): Result<Unit> {
        delay(networkMillis)
        return Result.success(Unit)
    }

    override suspend fun verifyCode(phoneNumber: String, code: String): Result<Owner> {
        delay(networkMillis)
        return if (code.length == CODE_LENGTH && code.all { it.isDigit() }) {
            Result.success(signIn(SignInMethod.Phone))
        } else {
            Result.failure(IllegalArgumentException("Code must be $CODE_LENGTH digits"))
        }
    }

    override suspend fun signInWith(method: SignInMethod): Result<Owner> {
        delay(networkMillis)
        return Result.success(signIn(method))
    }

    override suspend fun signOut() {
        current.value = null
    }

    private fun signIn(method: SignInMethod): Owner = Owner(name = DEMO_NAME, method = method).also {
        current.value = it
    }

    companion object {
        const val CODE_LENGTH = 6

        /** The code the fake "Messages" suggestion offers on the code screen. */
        const val DemoCode = "482913"
        private const val DEMO_NAME = "Ruchira"
        private const val NETWORK_MILLIS = 600L
    }
}
