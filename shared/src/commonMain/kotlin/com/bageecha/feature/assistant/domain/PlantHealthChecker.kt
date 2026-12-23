package com.bageecha.feature.assistant.domain

import com.bageecha.feature.identify.domain.PlantIdPrompt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What a photo health check found. */
data class HealthCheck(
    /** False when there is no plant in the photo. */
    val isPlant: Boolean,
    /** What the plant looks like, in everyday words, or "" when the AI isn't sure. */
    val plantName: String,
    /** A short name for what is wrong, or that it looks healthy. */
    val title: String,
    val needsCare: Boolean,
    val confidencePercent: Int,
    /** Two to four short things to do. */
    val steps: List<String>,
    /** How healthy the plant looks, 0 to 100, or null when the AI didn't say. */
    val healthPercent: Int? = null,
)

/**
 * Checks a plant's health from one photo. Gemini through Firebase AI Logic answers; the photo is
 * sent for that one answer and not kept by the app.
 */
interface PlantHealthChecker {
    /**
     * [photoJpeg] is a JPEG; [languageTag] is the app language for the answer; [plantName] is the
     * owner's plant this photo shows, when they picked one.
     */
    suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck
}

/** The question sent with the photo, and how its JSON answer is read. Shared by Android and iOS. */
object HealthCheckPrompt {
    const val MODEL = PlantIdPrompt.MODEL

    private const val MAX_STEPS = 4
    private const val MAX_PERCENT = 100

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun text(languageTag: String, plantName: String?): String {
        val owner = plantName?.takeIf { it.isNotBlank() }
            ?.let { "\nThe owner says this plant is their \"$it\"." }
            .orEmpty()
        return """
            You help home gardeners in India keep their plants healthy.
            Look at the photo and check the plant's health.
            Reply with JSON only, no other text, in this shape:
            {"isPlant": true, "plantName": "", "problem": "", "needsCare": false, "confidence": 0, "health": 0,
             "steps": [""]}
            - isPlant: false if there is no plant in the photo.
            - plantName: which plant it looks like, in everyday words, or "" if unsure.
            - problem: a short name for what is wrong (a pest, a disease, too much or too little water, sun or
              food), or a short phrase saying it looks healthy.
            - needsCare: true if the owner should do something about it soon.
            - confidence: 0 to $MAX_PERCENT, how sure you are about the problem.
            - health: 1 to $MAX_PERCENT, how healthy the plant looks ($MAX_PERCENT thriving, under 60 needs care soon).
            - steps: 2 to $MAX_STEPS short steps the owner can do at home to fix it, or to keep it healthy,
              each under 15 words.
            Write plantName, problem and steps in the language with BCP 47 tag "$languageTag".
        """.trimIndent() + owner
    }

    /** Reads Gemini's answer; tolerates a ```json fence around it. */
    fun parse(answer: String): HealthCheck {
        val body = answer.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val raw = json.decodeFromString(Answer.serializer(), body)
        return HealthCheck(
            isPlant = raw.isPlant && raw.problem.isNotBlank(),
            plantName = raw.plantName.trim(),
            title = raw.problem.trim(),
            needsCare = raw.needsCare,
            confidencePercent = raw.confidence.coerceIn(0, MAX_PERCENT),
            steps = raw.steps.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_STEPS),
            healthPercent = raw.health?.takeIf { it in 1..MAX_PERCENT },
        )
    }

    @Serializable
    private data class Answer(
        val isPlant: Boolean = true,
        val plantName: String = "",
        val problem: String = "",
        val needsCare: Boolean = false,
        val confidence: Int = 0,
        val health: Int? = null,
        val steps: List<String> = emptyList(),
    )
}
