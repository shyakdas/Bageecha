package com.bageecha.feature.assistant.domain

import com.bageecha.feature.identify.domain.GeminiModels

/**
 * Why a Gemini call failed, read from the error Firebase AI Logic gave. Debug builds show [debugHint]
 * on the health check, so a setup problem (App Check, AI Logic turned off) isn't mistaken for bad
 * internet. The hints are developer notes for debug builds only, so they stay in English and out of
 * the translated strings.
 */
enum class AiProblem(val debugHint: String) {
    /** App Check refused this copy of the app: a debug token not registered, or Play Integrity not set up. */
    APP_CHECK(
        "App Check refused this copy of the app. Add its debug token in the Firebase console " +
            "(App Check, Apps, Manage debug tokens).",
    ),

    /** Firebase AI Logic or the Gemini Developer API isn't turned on for the Firebase project. */
    NOT_SET_UP("Firebase AI Logic or the Gemini Developer API is off for this Firebase project."),

    /** Gemini is overloaded or the free quota is used up for now. */
    BUSY("Gemini is busy or the free quota is used up for now."),

    /** The phone couldn't reach Google. */
    OFFLINE("The phone could not reach Google."),

    /** Gemini answered, but not in the JSON shape the app asked for. */
    BAD_ANSWER("Gemini answered, but not in the shape the app asked for."),

    OTHER("Unexpected AI error."),
    ;

    companion object {
        private val notSetUpWords = listOf(
            "has not been used in project",
            "is disabled",
            "service_disabled",
            "api_not_enabled",
            "not enabled",
            "deactivated",
        )
        private val appCheckWords = listOf(
            "app check",
            "appcheck",
            "app_check",
            "attestation",
            "permission_denied",
            "403",
        )
        private val offlineWords = listOf(
            "unable to resolve host",
            "unknownhost",
            "failed to connect",
            "timeout",
            "timed out",
            "network",
            "offline",
            "internet connection",
        )
        private val badAnswerWords = listOf("serialization", "json", "unexpected json token", "no answer")

        /** The likeliest cause of [failure], from its type and the messages along its cause chain. */
        fun of(failure: Throwable): AiProblem {
            val text = describe(failure).lowercase()
            return when {
                notSetUpWords.any { it in text } -> NOT_SET_UP
                appCheckWords.any { it in text } -> APP_CHECK
                GeminiModels.isBusy(failure) -> BUSY
                offlineWords.any { it in text } -> OFFLINE
                badAnswerWords.any { it in text } -> BAD_ANSWER
                else -> OTHER
            }
        }

        /** Each error along [failure]'s cause chain as "Type: message", for the debug details line. */
        fun describe(failure: Throwable): String = generateSequence(failure) { it.cause }
            .take(MAX_CAUSES)
            .joinToString(" <- ") { "${it::class.simpleName}: ${it.message.orEmpty()}" }
            .take(MAX_DETAIL_LENGTH)

        private const val MAX_CAUSES = 4
        private const val MAX_DETAIL_LENGTH = 600
    }
}
