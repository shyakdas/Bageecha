package com.bageecha.platform

import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.auth.domain.SignInException
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.domain.SignInProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.coroutines.resume

/** Firebase Authentication on iOS, through the Swift [AuthBridge]. */
internal class IosAuthRepository(
    private val bridge: AuthBridge,
) : AuthRepository {
    private val current = MutableStateFlow(parseOwner(bridge.currentUser()))
    override val owner: StateFlow<Owner?> = current.asStateFlow()
    private val ready = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = ready.asStateFlow()
    private var verificationId: String? = null

    init {
        bridge.listen { json ->
            current.value = parseOwner(json)
            ready.value = true
        }
    }

    override suspend fun sendCode(phoneNumber: String): Result<Unit> = suspendCancellableCoroutine { continuation ->
        bridge.sendCode(phoneNumber) { id, error ->
            val result = if (id != null) {
                verificationId = id
                Result.success(Unit)
            } else {
                Result.failure(problem(error))
            }
            if (continuation.isActive) continuation.resume(result)
        }
    }

    override suspend fun verifyCode(code: String): Result<Owner> {
        val id = verificationId ?: return Result.failure(SignInException(SignInProblem.Other))
        return finish { onDone -> bridge.verifyCode(id, code, onDone) }
    }

    override suspend fun signInWithGoogle(): Result<Owner> = finish { onDone -> bridge.signInWithGoogle(onDone) }

    override suspend fun signOut() {
        bridge.signOut()
        verificationId = null
    }

    private suspend fun finish(start: ((String?) -> Unit) -> Unit): Result<Owner> =
        suspendCancellableCoroutine { continuation ->
            start { error ->
                val owner = parseOwner(bridge.currentUser())
                val result = when {
                    error != null -> Result.failure(problem(error))
                    owner != null -> Result.success(owner.also { current.value = it })
                    else -> Result.failure(SignInException(SignInProblem.Other))
                }
                if (continuation.isActive) continuation.resume(result)
            }
        }

    private fun problem(code: String?) = SignInException(
        when (code) {
            "wrong_code" -> SignInProblem.WrongCode
            "too_many" -> SignInProblem.TooManyTries
            "not_set_up" -> SignInProblem.NotSetUp
            "cancelled" -> SignInProblem.Cancelled
            else -> SignInProblem.Other
        },
        code,
    )

    private fun parseOwner(json: String?): Owner? = json?.let {
        val fields = Json.parseToJsonElement(it).jsonObject
        Owner(
            uid = fields.getValue("uid").jsonPrimitive.content,
            name = fields["name"]?.jsonPrimitive?.contentOrNull?.takeIf { name -> name.isNotBlank() },
            method = if (fields["method"]?.jsonPrimitive?.contentOrNull == "google") {
                SignInMethod.Google
            } else {
                SignInMethod.Phone
            },
        )
    }
}
