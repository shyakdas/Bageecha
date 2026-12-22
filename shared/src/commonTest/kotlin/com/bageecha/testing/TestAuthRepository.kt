package com.bageecha.testing

import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.auth.domain.SignInException
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.domain.SignInProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Firebase Auth stand-in. The right code is [GOOD_CODE]; Google answers with [googleResult]. */
class TestAuthRepository(signedIn: Owner? = Asha) : AuthRepository {
    override val owner = MutableStateFlow(signedIn)
    override val isReady: StateFlow<Boolean> = MutableStateFlow(true)
    var sentTo: String? = null
        private set
    var sendProblem: SignInProblem? = null
    var googleProblem: SignInProblem? = null

    override suspend fun sendCode(phoneNumber: String): Result<Unit> {
        sentTo = phoneNumber
        return sendProblem?.let { Result.failure(SignInException(it)) } ?: Result.success(Unit)
    }

    override suspend fun verifyCode(code: String): Result<Owner> {
        if (code != GOOD_CODE) return Result.failure(SignInException(SignInProblem.WrongCode))
        val phoneOwner = Owner(uid = "phone-owner", name = null, method = SignInMethod.Phone)
        owner.value = phoneOwner
        return Result.success(phoneOwner)
    }

    override suspend fun signInWithGoogle(): Result<Owner> {
        googleProblem?.let { return Result.failure(SignInException(it)) }
        owner.value = Asha
        return Result.success(Asha)
    }

    override suspend fun signOut() {
        owner.value = null
    }

    companion object {
        const val GOOD_CODE = "482913"
        val Asha = Owner(uid = "owner-1", name = "Asha", method = SignInMethod.Google)
    }
}
