package com.bageecha.testing

import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantHealthChecker

/** A health check with a set answer (or failure), standing in for Gemini; it remembers what it was asked. */
class FakeHealthChecker(
    private val answer: () -> HealthCheck = { BLACK_SPOT },
) : PlantHealthChecker {
    var language: String? = null
    var plantName: String? = null
    var calls = 0

    override suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck {
        calls++
        language = languageTag
        this.plantName = plantName
        return answer()
    }

    companion object {
        val BLACK_SPOT = HealthCheck(
            isPlant = true,
            plantName = "Rose",
            title = "Black spot",
            needsCare = true,
            confidencePercent = 88,
            steps = listOf("Pick off the spotted leaves.", "Water the soil, not the leaves."),
        )
    }
}

/** A plant helper with set answers (or failures), standing in for Gemini; it keeps every request. */
class FakeChat(
    private val answer: (List<ChatTurn>) -> String = { "Water it in the morning." },
) : PlantChat {
    val requests = mutableListOf<Pair<String, List<ChatTurn>>>()

    override suspend fun reply(instructions: String, turns: List<ChatTurn>): String {
        requests += instructions to turns
        return answer(turns)
    }
}
