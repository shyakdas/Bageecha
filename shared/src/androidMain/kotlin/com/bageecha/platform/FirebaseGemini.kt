package com.bageecha.platform

import android.graphics.BitmapFactory
import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.HealthCheckPrompt
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.assistant.domain.answerSoFar
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The photo health check: Gemini through Firebase AI Logic (Gemini Developer API). */
internal class FirebasePlantHealthChecker : PlantHealthChecker {
    override suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck {
        val photo = checkNotNull(BitmapFactory.decodeByteArray(photoJpeg, 0, photoJpeg.size)) { "Unreadable photo" }
        return askGemini("Health check") { modelName ->
            val answer = geminiModel(modelName, json = true).generateContent(
                content {
                    image(photo)
                    text(HealthCheckPrompt.text(languageTag, plantName))
                },
            )
            HealthCheckPrompt.parse(checkNotNull(answer.text) { "No answer" })
        }
    }
}

/** The plant helper chat: Gemini through Firebase AI Logic, with the conversation so far, streamed. */
internal class FirebasePlantChat : PlantChat {
    override fun replyStream(instructions: String, turns: List<ChatTurn>): Flow<String> =
        streamGemini("Plant chat") { modelName ->
            val history = turns.map { turn ->
                content(role = if (turn.fromOwner) "user" else "model") { text(turn.text) }
            }
            require(history.isNotEmpty()) { "Nothing to answer" }
            val model = geminiModel(modelName, instructions = instructions)

            @Suppress("SpreadOperator") // The SDK takes the turns as varargs; a chat is a few turns long.
            val pieces = model.generateContentStream(history.first(), *history.drop(1).toTypedArray())
            pieces.map { it.text }.answerSoFar()
        }
}
