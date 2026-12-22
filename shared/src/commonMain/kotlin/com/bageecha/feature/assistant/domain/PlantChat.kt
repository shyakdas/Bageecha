package com.bageecha.feature.assistant.domain

import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.identify.domain.PlantIdPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Instant

/** One message of a plant helper chat: the owner's, or the AI's. */
data class ChatTurn(
    val fromOwner: Boolean,
    val text: String,
)

/** The plant helper: Gemini through Firebase AI Logic, answering questions about one plant. */
interface PlantChat {
    /**
     * Answers the last of [turns], the conversation so far, which ends with the owner's question.
     * [instructions] describe the plant and the language to answer in. Emits the answer so far each
     * time Gemini sends more of it, so it can show as it is written; fails if no answer comes.
     */
    fun replyStream(instructions: String, turns: List<ChatTurn>): Flow<String>
}

/**
 * Joins the pieces of a streamed answer into the answer so far, emitted only once it has words in it
 * and again with every piece that adds some. Fails with "No answer" when the stream ends without any.
 */
fun Flow<String?>.answerSoFar(): Flow<String> = flow {
    val text = StringBuilder()
    this@answerSoFar.collect { piece ->
        if (!piece.isNullOrEmpty()) {
            text.append(piece)
            if (text.isNotBlank()) emit(text.toString())
        }
    }
    check(text.isNotBlank()) { "No answer" }
}

/** What the plant helper is told about itself and the plant. Shared by Android and iOS. */
object PlantChatPrompt {
    const val MODEL = PlantIdPrompt.MODEL

    /** How many earlier messages go with each question, so long chats stay quick. */
    const val MAX_TURNS = 20

    fun instructions(plant: Plant?, languageTag: String): String {
        val about = plant?.let(::describe) ?: "The owner hasn't told you which plant yet."
        return """
            You are Bageecha's plant helper, talking with a home gardener in India about one of their plants.
            Answer in short, friendly, practical sentences, at most about 80 words, as plain text without markdown.
            Always answer in the language with BCP 47 tag "$languageTag", whatever language the question is in.
            Only help with plants and gardening; for anything else, kindly say you can only help with plants.
            You can't set reminders yourself; if asked, say the owner can add one in the app's Reminders tab.
            If a problem sounds serious or is spreading fast, suggest showing the plant to a local nursery.
        """.trimIndent() + "\n\n" + about
    }

    /**
     * The turns to send: the last [MAX_TURNS], starting with the owner and taking turns, as Gemini
     * expects; two owner messages in a row (a question asked after a failed answer) become one.
     */
    fun conversation(turns: List<ChatTurn>): List<ChatTurn> = turns
        .filter { it.text.isNotBlank() }
        .fold(mutableListOf<ChatTurn>()) { merged, turn ->
            val last = merged.lastOrNull()
            if (last != null && last.fromOwner == turn.fromOwner) {
                merged[merged.lastIndex] = last.copy(text = last.text + "\n" + turn.text)
            } else {
                merged += turn
            }
            merged
        }
        .takeLast(MAX_TURNS)
        .dropWhile { !it.fromOwner }

    private fun describe(plant: Plant): String = buildList {
        add("The plant:")
        add("- Name: ${plant.name}")
        add("- Kind: ${kindName(plant.kind)}")
        if (plant.bedName.isNotBlank()) add("- Grows in: ${plant.bedName}")
        add("- Sunlight: ${sunlightName(plant.sunlight)}")
        add("- Watered every ${plant.waterEveryDays} days; last watered: ${day(plant.lastWateredAt) ?: "not recorded"}")
        add(
            plant.feedEveryDays?.let { "- Fed every $it days; last fed: ${day(plant.lastFedAt) ?: "not recorded"}" }
                ?: "- Not fed on a schedule",
        )
        plant.issue?.let { add("- Known problem: $it") }
        plant.diagnosis?.let { add("- Last health check found: ${it.title}") }
    }.joinToString("\n")

    private fun day(at: Instant?): String? = at?.toString()?.substringBefore('T')

    private fun kindName(kind: PlantKind): String = when (kind) {
        PlantKind.Money -> "money plant"
        PlantKind.Hibiscus -> "hibiscus"
        PlantKind.Tulsi -> "tulsi (holy basil)"
        PlantKind.Rose -> "rose"
        PlantKind.Fern -> "fern"
        PlantKind.Jasmine -> "jasmine"
        PlantKind.Herbs -> "herbs"
    }

    private fun sunlightName(sunlight: Sunlight): String = when (sunlight) {
        Sunlight.FullSun -> "full sun"
        Sunlight.HalfShade -> "half shade"
        Sunlight.Shade -> "shade"
        Sunlight.Morning -> "morning sun only"
    }
}
