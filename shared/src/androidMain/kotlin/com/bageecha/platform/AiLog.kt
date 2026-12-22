package com.bageecha.platform

import android.util.Log
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs a Gemini call and writes why it failed to Logcat under the tag "Bageecha AI", so a setup problem
 * (AI Logic not turned on, App Check refusing the app) can be seen with `adb logcat -s "Bageecha AI"`.
 */
@Suppress("TooGenericExceptionCaught") // Logs any failure, then rethrows it unchanged.
internal suspend fun <T> loggingAiFailure(what: String, block: suspend () -> T): T = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Log.w(AI_LOG_TAG, "$what failed: ${failure.message}", failure)
    throw failure
}

private const val AI_LOG_TAG = "Bageecha AI"
