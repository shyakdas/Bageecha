package com.bageecha.platform

import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.HealthCheckPrompt
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantChatPrompt
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.assistant.domain.answerSoFar
import com.bageecha.feature.identify.domain.GeminiModels
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The photo health check: Gemini through Firebase AI Logic (Gemini Developer API), starting on the
 * quick [GeminiModels.PHOTO_CHECK] model. The camera's JPEG (already at most 768 px, one image tile)
 * goes as it is, so the phone doesn't decode and re-encode it first.
 */
internal class FirebasePlantHealthChecker : PlantHealthChecker {
    override suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck {
        require(photoJpeg.isNotEmpty()) { "Empty photo" }
        return askGemini("Health check", first = GeminiModels.PHOTO_CHECK) { modelName ->
            val answer = geminiModel(modelName, json = true).generateContent(
                content {
                    inlineData(photoJpeg, JPEG)
                    text(HealthCheckPrompt.text(languageTag, plantName))
                },
            )
            HealthCheckPrompt.parse(checkNotNull(answer.text) { "No answer" })
        }
    }
}

private const val JPEG = "image/jpeg"

/**
 * The plant helper chat: Gemini through Firebase AI Logic, with the conversation so far, streamed. A
 * question with a photo starts on the quicker photo model, like the health check.
 */
internal class FirebasePlantChat : PlantChat {
    override fun replyStream(instructions: String, turns: List<ChatTurn>): Flow<String> =
        streamGemini("Plant chat", first = PlantChatPrompt.firstModel(turns)) { modelName ->
            val history = turns.map { turn ->
                content(role = if (turn.fromOwner) "user" else "model") {
                    // A photo the owner sent with the question goes before the words, as Gemini prefers.
                    turn.photoJpeg?.let { inlineData(it, JPEG) }
                    text(turn.text)
                }
            }
            require(history.isNotEmpty()) { "Nothing to answer" }
            val model = geminiModel(modelName, instructions = instructions)

            @Suppress("SpreadOperator") // The SDK takes the turns as varargs; a chat is a few turns long.
            val pieces = model.generateContentStream(history.first(), *history.drop(1).toTypedArray())
            pieces.map { it.text }.answerSoFar()
        }
}
