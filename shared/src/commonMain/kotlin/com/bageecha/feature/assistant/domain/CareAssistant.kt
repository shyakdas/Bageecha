package com.bageecha.feature.assistant.domain

import kotlinx.coroutines.flow.Flow

/** What the camera check is looking for. */
enum class ScanMode { Health, Identify, Sticker }

/** The result of a camera check. */
data class ScanResult(
    val plantId: String,
    val subject: String,
    val title: String,
    val confidencePercent: Int,
    val needsCare: Boolean,
    val marks: List<String>,
)

/** One answer from the plant helper, with an optional reminder it set. */
data class AssistantAnswer(
    val text: String,
    val reminderSet: String? = null,
)

/**
 * The plant helper. The free version runs on the phone (Gemma); Plus adds a cloud model. This UI
 * build uses [com.bageecha.feature.assistant.data.FakeCareAssistant].
 */
interface CareAssistant {
    /** Emits check progress from 0 to 100, then the caller reads [result]. */
    fun scan(mode: ScanMode): Flow<Int>

    fun result(mode: ScanMode): ScanResult

    suspend fun answer(plantId: String, question: String): AssistantAnswer

    /** Words heard so far while the person speaks. */
    fun listen(): Flow<String>
}
