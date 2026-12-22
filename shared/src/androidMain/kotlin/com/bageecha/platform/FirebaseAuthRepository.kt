package com.bageecha.platform

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.auth.domain.SignInException
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.domain.SignInProblem
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Firebase Authentication on Android: phone number with a texted code, or Google through the
 * Credential Manager account sheet. Firebase keeps the sign-in between launches.
 */
internal class FirebaseAuthRepository(
    private val context: Context,
    private val activities: ActivityTracker,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val current = MutableStateFlow(auth.currentUser?.toOwner())
    override val owner: StateFlow<Owner?> = current.asStateFlow()
    private val ready = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = ready.asStateFlow()

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    init {
        // Firebase calls this once straight away with the restored sign-in, then on every change.
        auth.addAuthStateListener { firebase ->
            current.value = firebase.currentUser?.toOwner()
            ready.value = true
        }
    }

    override suspend fun sendCode(phoneNumber: String): Result<Unit> {
        val activity = activities.activity ?: return Result.failure(SignInException(SignInProblem.Other))
        return suspendCancellableCoroutine { continuation ->
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // The phone read the text itself: sign in without the typed code.
                    scope.launch { signIn(credential) }
                    if (continuation.isActive) continuation.resume(Result.success(Unit))
                }

                override fun onVerificationFailed(error: FirebaseException) {
                    if (continuation.isActive) continuation.resume(Result.failure(error.toSignInException()))
                }

                override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                    verificationId = id
                    resendToken = token
                    if (continuation.isActive) continuation.resume(Result.success(Unit))
                }
            }
            val options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(CODE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .apply { resendToken?.let { setForceResendingToken(it) } }
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        }
    }

    override suspend fun verifyCode(code: String): Result<Owner> {
        val id = verificationId ?: return Result.failure(SignInException(SignInProblem.Other))
        return signIn(PhoneAuthProvider.getCredential(id, code))
    }

    override suspend fun signInWithGoogle(): Result<Owner> {
        val activity = activities.activity
        val clientId = webClientId()
        return when {
            activity == null -> Result.failure(SignInException(SignInProblem.Other))

            clientId == null -> Result.failure(SignInException(SignInProblem.NotSetUp))

            else -> googleIdToken(activity, clientId).fold(
                onSuccess = { signIn(GoogleAuthProvider.getCredential(it, null)) },
                onFailure = { Result.failure(it) },
            )
        }
    }

    /** Shows Google's account sheet and returns the chosen account's ID token. */
    private suspend fun googleIdToken(activity: Activity, clientId: String): Result<String> {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val credential = runCatching {
            CredentialManager.create(activity).getCredential(activity, request).credential
        }.getOrElse { return Result.failure(it.toGoogleProblem()) }
        val isGoogle = credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        return if (isGoogle) {
            Result.success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            Result.failure(SignInException(SignInProblem.Other))
        }
    }

    override suspend fun signOut() {
        auth.signOut()
        verificationId = null
        resendToken = null
        // Forget the Google account choice too, so the next sign-in asks again.
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    @Suppress("TooGenericExceptionCaught") // Firebase reports every failure through the task.
    private suspend fun signIn(credential: AuthCredential): Result<Owner> = try {
        val user = auth.signInWithCredential(credential).await().user
        user?.toOwner()?.let { Result.success(it) } ?: Result.failure(SignInException(SignInProblem.Other))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error.toSignInException())
    }

    /**
     * The web client id the google-services plugin writes from google-services.json. It is only
     * there once Google sign-in is turned on in the Firebase console, so it is looked up by name.
     */
    @SuppressLint("DiscouragedApi")
    private fun webClientId(): String? = context.resources
        .getIdentifier("default_web_client_id", "string", context.packageName)
        .takeIf { it != 0 }
        ?.let(context::getString)

    private companion object {
        const val CODE_TIMEOUT_SECONDS = 60L
    }
}

private fun FirebaseUser.toOwner() = Owner(
    uid = uid,
    name = displayName?.takeIf { it.isNotBlank() },
    method = if (providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) {
        SignInMethod.Google
    } else {
        SignInMethod.Phone
    },
)

private fun Exception.toSignInException(): SignInException = SignInException(
    problem = when (this) {
        is FirebaseAuthInvalidCredentialsException -> SignInProblem.WrongCode

        is FirebaseTooManyRequestsException -> SignInProblem.TooManyTries

        is FirebaseAuthException -> when (errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED", "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_API_KEY" -> SignInProblem.NotSetUp
            else -> SignInProblem.Other
        }

        else -> SignInProblem.Other
    },
    message = message,
)

/** Google's account sheet failed: closed by the person, or anything else. */
private fun Throwable.toGoogleProblem(): SignInException = when (this) {
    is CancellationException -> throw this
    is GetCredentialCancellationException -> SignInException(SignInProblem.Cancelled, message)
    else -> SignInException(SignInProblem.Other, message)
}
