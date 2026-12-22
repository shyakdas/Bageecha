package com.bageecha.platform

import android.graphics.BitmapFactory
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdPrompt
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig

/** Gemini through Firebase AI Logic (Gemini Developer API), with the Firebase Android SDK. */
internal class FirebasePlantIdentifier : PlantIdentifier {
    override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
        val photo = checkNotNull(BitmapFactory.decodeByteArray(photoJpeg, 0, photoJpeg.size)) { "Unreadable photo" }
        return askGemini("Plant name") { modelName ->
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = modelName,
                generationConfig = generationConfig { responseMimeType = "application/json" },
            )
            val answer = model.generateContent(
                content {
                    image(photo)
                    text(PlantIdPrompt.text(languageTag))
                },
            )
            PlantIdPrompt.parse(checkNotNull(answer.text) { "No answer" })
        }
    }
}
