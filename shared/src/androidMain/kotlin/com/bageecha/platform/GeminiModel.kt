package com.bageecha.platform

import com.bageecha.feature.identify.domain.GeminiModels
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig

/**
 * Gemini [modelName] through Firebase AI Logic (Gemini Developer API). [json] asks for a JSON answer;
 * [instructions] go in as the system instruction. The main model thinks at its LOW level (see
 * [GeminiModels.usesLowThinking]), which answers sooner; the lighter fallback gets no thinking setting.
 */
internal fun geminiModel(modelName: String, json: Boolean = false, instructions: String? = null) =
    Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            if (json) responseMimeType = "application/json"
            if (GeminiModels.usesLowThinking(modelName)) thinkingConfig = lowThinking()
        },
        systemInstruction = instructions?.let { content { text(it) } },
    )

private fun lowThinking() = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
