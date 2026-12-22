package com.bageecha.feature.identify.domain

import com.bageecha.feature.garden.domain.model.CareRanges
import com.bageecha.feature.garden.domain.model.PlantCare
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What the AI thinks a photographed plant is, and how to look after it. */
data class PlantGuess(
    val isPlant: Boolean,
    /** The everyday name, in the app language. */
    val name: String,
    val scientificName: String?,
    /** The closest of the app's plant drawings, or null when none is close. */
    val kind: PlantKind?,
    val sunlight: Sunlight?,
    val waterEveryDays: Int?,
    /** 0 when the plant doesn't need feeding on a schedule. */
    val feedEveryDays: Int?,
    val confidencePercent: Int,
)

/**
 * [fallback] with what the AI said filled in, kept to the choices the Add plant form offers. Fields the
 * AI left out keep their [fallback] values. Used by Add plant and by the background naming of plants
 * saved before the AI had answered.
 */
fun PlantGuess.filledInto(fallback: PlantCare): PlantCare = fallback.copy(
    name = name.trim().take(CareRanges.MAX_NAME_LENGTH).ifEmpty { fallback.name },
    kind = kind ?: fallback.kind,
    sunlight = sunlight?.takeIf { it in CareRanges.SunlightOptions } ?: fallback.sunlight,
    waterEveryDays = waterEveryDays?.coerceIn(CareRanges.MIN_DAYS, CareRanges.MAX_DAYS) ?: fallback.waterEveryDays,
    feedEveryDays = feedEveryDays?.let(::feedStepFor) ?: fallback.feedEveryDays,
)

/** Rounds to the form's weeks; anything fed, however often, shows as at least a week. */
private fun feedStepFor(days: Int): Int {
    if (days == 0) return 0
    val step = CareRanges.FEED_STEP_DAYS
    return ((days + step / 2) / step * step).coerceIn(step, CareRanges.MAX_FEED_DAYS)
}

/**
 * Names a plant from one photo. Gemini through Firebase AI Logic answers; the photo is sent for
 * that one answer and not kept by the app.
 */
interface PlantIdentifier {
    /** [photoJpeg] is a JPEG; [languageTag] is the app language, for the plant's everyday name. */
    suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess
}

/** The question sent with the photo, and how its JSON answer is read. Shared by Android and iOS. */
object PlantIdPrompt {
    /** Gemini Developer API model on Firebase's no-cost tier; [GeminiModels] falls back when busy. */
    const val MODEL = GeminiModels.PRIMARY

    private const val MAX_DAYS = 30
    private const val MAX_FEED_DAYS = 60
    private const val MAX_PERCENT = 100

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun text(languageTag: String): String = """
        You help home gardeners in India. Look at the photo and say which plant it is.
        Reply with JSON only, no other text, in this shape:
        {"isPlant": true, "commonName": "", "scientificName": "", "kind": "", "sunlight": "",
         "waterEveryDays": 0, "feedEveryDays": 0, "confidence": 0}
        - isPlant: false if there is no plant in the photo.
        - commonName: the name people use at home, in the language with BCP 47 tag "$languageTag".
        - scientificName: the botanical name, or "" if unsure.
        - kind: the closest of money, hibiscus, tulsi, rose, fern, jasmine, herbs; or "" if none is close.
        - sunlight: one of FullSun, HalfShade, Shade, Morning (morning sun only).
        - waterEveryDays: how often a pot of it usually needs water in Indian weather, 1 to $MAX_DAYS.
        - feedEveryDays: how often to feed it, 0 to $MAX_FEED_DAYS, 0 if it needs no regular feeding.
        - confidence: 0 to $MAX_PERCENT, how sure you are of the name.
    """.trimIndent()

    /** Reads Gemini's answer; tolerates a ```json fence around it. */
    fun parse(answer: String): PlantGuess {
        val body = answer.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val raw = json.decodeFromString(Answer.serializer(), body)
        return PlantGuess(
            isPlant = raw.isPlant && raw.commonName.isNotBlank(),
            name = raw.commonName.trim(),
            scientificName = raw.scientificName.trim().ifEmpty { null },
            kind = PlantKind.entries.firstOrNull { it.name.equals(raw.kind.trim(), ignoreCase = true) },
            sunlight = Sunlight.entries.firstOrNull { it.name.equals(raw.sunlight.trim(), ignoreCase = true) },
            waterEveryDays = raw.waterEveryDays?.takeIf { it in 1..MAX_DAYS },
            feedEveryDays = raw.feedEveryDays?.takeIf { it in 0..MAX_FEED_DAYS },
            confidencePercent = raw.confidence.coerceIn(0, MAX_PERCENT),
        )
    }

    @Serializable
    private data class Answer(
        val isPlant: Boolean = true,
        val commonName: String = "",
        val scientificName: String = "",
        val kind: String = "",
        val sunlight: String = "",
        val waterEveryDays: Int? = null,
        val feedEveryDays: Int? = null,
        val confidence: Int = 0,
    )
}
