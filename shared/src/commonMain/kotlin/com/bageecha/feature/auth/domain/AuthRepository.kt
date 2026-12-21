package com.bageecha.feature.auth.domain

import kotlinx.coroutines.flow.StateFlow

/** The ways the owner can sign in with Firebase Authentication. */
enum class SignInMethod { Phone, Google }

/** The signed-in owner. Each account owns its own garden; gardens are never shared. */
data class Owner(
    val uid: String,
    /** The name from Google, or null for phone sign-in. */
    val name: String?,
    val method: SignInMethod,
)

/** Why signing in didn't work, so the screen can say something useful. */
enum class SignInProblem { WrongCode, TooManyTries, NotSetUp, Cancelled, Other }

class SignInException(
    val problem: SignInProblem,
    message: String? = null,
) : Exception(message ?: problem.name)

/** Signing in and out with Firebase Authentication: phone number with a texted code, or Google. */
interface AuthRepository {
    /** The signed-in owner, or null. Firebase keeps the sign-in between launches. */
    val owner: StateFlow<Owner?>

    /** False until Firebase has said who is signed in, just after the app starts. */
    val isReady: StateFlow<Boolean>

    /**
     * Texts a code to [phoneNumber], given with its country code (such as +919876543210). Some
     * Android phones read the code themselves; [owner] then changes without [verifyCode].
     */
    suspend fun sendCode(phoneNumber: String): Result<Unit>

    /** Signs in with the code from the last [sendCode]. */
    suspend fun verifyCode(code: String): Result<Owner>

    suspend fun signInWithGoogle(): Result<Owner>

    suspend fun signOut()

    companion object {
        const val CODE_LENGTH = 6

        /** Indian mobile numbers for now, as on the sign-in screen. */
        const val COUNTRY_CODE = "+91"
    }
}
