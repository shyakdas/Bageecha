package com.bageecha.testing

import com.bageecha.feature.assistant.domain.AssistantAnswer
import com.bageecha.feature.assistant.domain.CareAssistant
import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.assistant.domain.ScanResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** A care assistant with set answers, standing in for the on-phone model in tests. */
class ScriptedAssistant : CareAssistant {
    override fun scan(mode: ScanMode): Flow<Int> = flow {
        for (percent in STEP..FULL step STEP) {
            delay(STEP_MILLIS)
            emit(percent)
        }
    }

    override fun result(mode: ScanMode) = ScanResult(
        plantId = "rose",
        subject = "Desi rose",
        title = if (mode == ScanMode.Health) "Black spot" else "Rose",
        confidencePercent = CONFIDENCE,
        needsCare = mode == ScanMode.Health,
        marks = emptyList(),
    )

    override suspend fun answer(plantId: String, question: String) =
        AssistantAnswer(text = "Done. I will remind you.", reminderSet = REMINDER)

    override fun listen(): Flow<String> = flow { emit(SPOKEN_QUESTION) }

    companion object {
        const val SPOKEN_QUESTION = "Why are the leaves yellow?"
        const val REMINDER = "Thu 7:00 AM"
        const val CONFIDENCE = 90
        private const val STEP = 25
        private const val FULL = 100
        private const val STEP_MILLIS = 100L
    }
}
