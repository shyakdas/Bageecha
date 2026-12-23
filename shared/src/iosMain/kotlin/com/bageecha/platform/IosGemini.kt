package com.bageecha.platform

import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.HealthCheckPrompt
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantChatPrompt
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.assistant.domain.answerSoFar
import com.bageecha.feature.identify.domain.GeminiModels
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** The photo health check: Gemini through Firebase AI Logic, asked by the Swift bridge, quick model first. */
internal class IosPlantHealthChecker(
    private val bridge: PlantPhotoBridge,
) : PlantHealthChecker {
    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck {
        val photo = Base64.encode(photoJpeg)
        val answer = GeminiModels.ask(first = GeminiModels.PHOTO_CHECK) { model ->
            awaitAnswer { onDone ->
                bridge.identify(
                    photoBase64 = photo,
                    prompt = HealthCheckPrompt.text(languageTag, plantName),
                    model = model,
                    lowThinking = GeminiModels.usesLowThinking(model),
                    onDone = onDone,
                )
            }
        }
        return HealthCheckPrompt.parse(answer)
    }
}

/** The plant helper chat: Gemini through Firebase AI Logic, streamed by the Swift bridge. */
internal class IosPlantChat(
    private val bridge: PlantPhotoBridge,
) : PlantChat {
    @OptIn(ExperimentalEncodingApi::class)
    override fun replyStream(instructions: String, turns: List<ChatTurn>): Flow<String> {
        val turnsJson = buildJsonArray {
            turns.forEach { turn ->
                add(
                    buildJsonObject {
                        put("role", if (turn.fromOwner) "user" else "model")
                        put("text", turn.text)
                        turn.photoJpeg?.let { put("photo", Base64.encode(it)) }
                    },
                )
            }
        }.toString()
        val first = PlantChatPrompt.firstModel(turns)
        return GeminiModels.stream(first = first) { model ->
            chatPieces(instructions, turnsJson, model).answerSoFar()
        }
    }

    /** The pieces of one answer from [model], as the Swift bridge passes them on. */
    private fun chatPieces(instructions: String, turnsJson: String, model: String): Flow<String> = callbackFlow {
        bridge.chat(
            instructions = instructions,
            turnsJson = turnsJson,
            model = model,
            lowThinking = GeminiModels.usesLowThinking(model),
            onChunk = { piece -> trySend(piece) },
            onDone = { problem -> if (problem == null) close() else close(IllegalStateException(problem)) },
        )
        // The Swift task can't be stopped from here; pieces that come after this are dropped.
        awaitClose()
    }
}

/** Waits for a Swift callback that gets the answer text, or null and an error code. */
private suspend fun awaitAnswer(ask: ((String?, String?) -> Unit) -> Unit): String =
    suspendCancellableCoroutine { continuation ->
        ask { text, problem ->
            if (!continuation.isActive) return@ask
            if (text != null) {
                continuation.resume(text)
            } else {
                continuation.resumeWithException(IllegalStateException(problem ?: "other"))
            }
        }
    }
