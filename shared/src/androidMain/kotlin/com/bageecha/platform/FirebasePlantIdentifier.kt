package com.bageecha.platform

import android.graphics.BitmapFactory
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdPrompt
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.google.firebase.ai.type.content

/** Gemini through Firebase AI Logic (Gemini Developer API), with the Firebase Android SDK. */
internal class FirebasePlantIdentifier : PlantIdentifier {
    override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
        val photo = checkNotNull(BitmapFactory.decodeByteArray(photoJpeg, 0, photoJpeg.size)) { "Unreadable photo" }
        return askGemini("Plant name") { modelName ->
            val answer = geminiModel(modelName, json = true).generateContent(
                content {
                    image(photo)
                    text(PlantIdPrompt.text(languageTag))
                },
            )
            PlantIdPrompt.parse(checkNotNull(answer.text) { "No answer" })
        }
    }
}
