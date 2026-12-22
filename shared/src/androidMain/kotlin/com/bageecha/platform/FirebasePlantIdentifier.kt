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
    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PlantIdPrompt.MODEL,
            generationConfig = generationConfig { responseMimeType = "application/json" },
        )
    }

    override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess =
        loggingAiFailure("Plant name") {
            val photo = checkNotNull(BitmapFactory.decodeByteArray(photoJpeg, 0, photoJpeg.size)) { "Unreadable photo" }
            val answer = model.generateContent(
                content {
                    image(photo)
                    text(PlantIdPrompt.text(languageTag))
                },
            )
            PlantIdPrompt.parse(checkNotNull(answer.text) { "No answer" })
        }
}
