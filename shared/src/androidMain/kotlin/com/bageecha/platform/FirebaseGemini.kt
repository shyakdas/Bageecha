package com.bageecha.platform

import android.graphics.BitmapFactory
import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.HealthCheckPrompt
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig

/** The photo health check: Gemini through Firebase AI Logic (Gemini Developer API). */
internal class FirebasePlantHealthChecker : PlantHealthChecker {
    override suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck {
        val photo = checkNotNull(BitmapFactory.decodeByteArray(photoJpeg, 0, photoJpeg.size)) { "Unreadable photo" }
        return askGemini("Health check") { modelName ->
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = modelName,
                generationConfig = generationConfig { responseMimeType = "application/json" },
            )
            val answer = model.generateContent(
                content {
                    image(photo)
                    text(HealthCheckPrompt.text(languageTag, plantName))
                },
            )
            HealthCheckPrompt.parse(checkNotNull(answer.text) { "No answer" })
        }
    }
}

/** The plant helper chat: Gemini through Firebase AI Logic, with the conversation so far. */
internal class FirebasePlantChat : PlantChat {
    override suspend fun reply(instructions: String, turns: List<ChatTurn>): String =
        askGemini("Plant chat") { modelName ->
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = modelName,
                systemInstruction = content { text(instructions) },
            )
            val history = turns.map { turn ->
                content(role = if (turn.fromOwner) "user" else "model") { text(turn.text) }
            }
            require(history.isNotEmpty()) { "Nothing to answer" }
            @Suppress("SpreadOperator") // The SDK takes the turns as varargs; a chat is a few turns long.
            val answer = model.generateContent(history.first(), *history.drop(1).toTypedArray())
            checkNotNull(answer.text?.trim()?.takeIf { it.isNotEmpty() }) { "No answer" }
        }
}
