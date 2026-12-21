package com.bageecha.feature.assistant.data

import com.bageecha.feature.assistant.domain.AssistantAnswer
import com.bageecha.feature.assistant.domain.CareAssistant
import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.assistant.domain.ScanResult
import com.bageecha.feature.garden.data.SampleGarden
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Canned answers from the prototype, with the same pauses, so the screens feel real. */
class FakeCareAssistant(
    private val scanStepMillis: Long = SCAN_STEP_MILLIS,
    private val thinkMillis: Long = THINK_MILLIS,
    private val wordMillis: Long = WORD_MILLIS,
) : CareAssistant {
    override fun scan(mode: ScanMode): Flow<Int> = flow {
        for (percent in 0..FULL step SCAN_STEP) {
            emit(percent)
            delay(scanStepMillis)
        }
    }

    override fun result(mode: ScanMode): ScanResult = when (mode) {
        ScanMode.Health -> ScanResult(
            plantId = SampleGarden.HibiscusId,
            subject = "Hibiscus · Bed 2",
            title = "Yellow leaves from too much water",
            confidencePercent = HEALTH_CONFIDENCE,
            needsCare = true,
            marks = listOf("Wet soil", "Older leaves", "Yellowing"),
        )

        ScanMode.Identify -> ScanResult(
            plantId = SampleGarden.HibiscusId,
            subject = "Hibiscus rosa-sinensis",
            title = "This is a hibiscus (gudhal)",
            confidencePercent = IDENTIFY_CONFIDENCE,
            needsCare = false,
            marks = listOf("Leaf shape", "Flower bud", "Stem"),
        )

        ScanMode.Sticker -> ScanResult(
            plantId = SampleGarden.HibiscusId,
            subject = "Sticker H-24",
            title = "Hibiscus in Bed 2, front garden",
            confidencePercent = FULL,
            needsCare = true,
            marks = listOf("Sticker", "Pot", "Bed 2"),
        )
    }

    override suspend fun answer(plantId: String, question: String): AssistantAnswer {
        delay(thinkMillis)
        return Answers[question] ?: AssistantAnswer(
            "Thanks for asking. Watch the soil: water only when the top 2 cm feels dry, and keep it in morning sun.",
        )
    }

    override fun listen(): Flow<String> = flow {
        val words = SpokenQuestion.split(" ")
        for (count in 1..words.size) {
            delay(wordMillis)
            emit(words.take(count).joinToString(" "))
        }
    }

    companion object {
        const val SpokenQuestion = "Should I add fertiliser now?"
        val QuickQuestions = listOf("Show the steps", "Remind me", "Is it a fungus?")

        private val Answers = mapOf(
            SpokenQuestion to AssistantAnswer(
                "Wait two weeks. Let the roots dry out and recover first, then give a light feed of compost tea.",
            ),
            "Show the steps" to AssistantAnswer(
                "1. Water every 3 days. 2. Morning sun for a week. 3. Pick off the yellow leaves. " +
                    "I added these to the plant page.",
            ),
            "Remind me" to AssistantAnswer(
                "Done. I will remind you to water the hibiscus on Thursday morning.",
                reminderSet = "Thu 7:00 AM",
            ),
            "Is it a fungus?" to AssistantAnswer(
                "Unlikely. Fungus shows as brown or black spots with rings. " +
                    "Yours is even yellowing, which points to water.",
            ),
        )
        private const val FULL = 100
        private const val SCAN_STEP = 4
        private const val SCAN_STEP_MILLIS = 96L
        private const val THINK_MILLIS = 1_100L
        private const val WORD_MILLIS = 380L
        private const val HEALTH_CONFIDENCE = 92
        private const val IDENTIFY_CONFIDENCE = 95
    }
}
