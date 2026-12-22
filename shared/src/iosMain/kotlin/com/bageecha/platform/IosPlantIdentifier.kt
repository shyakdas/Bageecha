package com.bageecha.platform

import com.bageecha.feature.identify.domain.GeminiModels
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdPrompt
import com.bageecha.feature.identify.domain.PlantIdentifier
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Gemini through Firebase AI Logic, asked by the Swift bridge with the Firebase iOS SDK. */
internal class IosPlantIdentifier(
    private val bridge: PlantPhotoBridge,
) : PlantIdentifier {
    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
        val photo = Base64.encode(photoJpeg)
        val answer = GeminiModels.ask { model ->
            suspendCancellableCoroutine { continuation ->
                val prompt = PlantIdPrompt.text(languageTag)
                val low = GeminiModels.usesLowThinking(model)
                bridge.identify(photo, prompt, model, lowThinking = low) { text, problem ->
                    if (!continuation.isActive) return@identify
                    if (text != null) {
                        continuation.resume(text)
                    } else {
                        continuation.resumeWithException(IllegalStateException(problem ?: "other"))
                    }
                }
            }
        }
        return PlantIdPrompt.parse(answer)
    }
}
