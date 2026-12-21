package com.bageecha.feature.auth.domain

import kotlinx.coroutines.flow.StateFlow

/** The ways the owner can sign in (Firebase Auth later: phone code, Google, Facebook). */
enum class SignInMethod { Phone, Google, Facebook }

/** The signed-in owner. Each phone account owns its own garden. */
data class Owner(
    val name: String,
    val method: SignInMethod,
)

/** Signing in and out. This UI build accepts any 10-digit number and any 6-digit code. */
interface AuthRepository {
    val owner: StateFlow<Owner?>

    suspend fun sendCode(phoneNumber: String): Result<Unit>

    suspend fun verifyCode(phoneNumber: String, code: String): Result<Owner>

    suspend fun signInWith(method: SignInMethod): Result<Owner>

    suspend fun signOut()
}
