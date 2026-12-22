package com.bageecha.feature.garden.data

import com.bageecha.core.data.enumOrDefault
import com.bageecha.core.time.toInstantOrNull
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareEvent
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.garden.domain.model.Sunlight
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** `users/{uid}/beds/{bedId}` */
@Serializable
internal data class BedDocument(
    val name: String = "",
    val kind: String = PlantKind.Money.name,
    val addedAt: Long = 0,
)

/**
 * `users/{uid}/plants/{plantId}`. Each care field keeps the time before the last one too, so a job
 * marked done by mistake can be undone the same day.
 */
@Serializable
internal data class PlantDocument(
    val name: String = "",
    val kind: String = PlantKind.Money.name,
    val bedId: String = "",
    val sunlight: String = Sunlight.FullSun.name,
    val waterEveryDays: Int = 2,
    val feedEveryDays: Int? = null,
    val addedAt: Long = 0,
    val lastWateredAt: Long? = null,
    val previousWateredAt: Long? = null,
    val lastFedAt: Long? = null,
    val previousFedAt: Long? = null,
    val lastCheckedAt: Long? = null,
    val previousCheckedAt: Long? = null,
    val healthPercent: Int? = null,
    val issue: String? = null,
    val sticker: String? = null,
    /** A small JPEG of the plant, base64 (see [PlantPhoto]). Firestore keeps a document under 1 MiB. */
    val photo: String? = null,
) {
    fun toPlant(id: String, bedName: String, history: List<CareEvent> = emptyList()) = Plant(
        id = id,
        name = name,
        kind = enumOrDefault(kind, PlantKind.Money),
        bedId = bedId,
        bedName = bedName,
        sunlight = enumOrDefault(sunlight, Sunlight.FullSun),
        waterEveryDays = waterEveryDays,
        feedEveryDays = feedEveryDays,
        addedAt = Instant.fromEpochMilliseconds(addedAt),
        lastWateredAt = lastWateredAt.toInstantOrNull(),
        lastFedAt = lastFedAt.toInstantOrNull(),
        lastCheckedAt = lastCheckedAt.toInstantOrNull(),
        healthPercent = healthPercent,
        issue = issue,
        sticker = sticker,
        history = history,
        photo = photo?.takeIf { it.isNotEmpty() }?.let(::PlantPhoto),
    )

    fun last(action: CareAction): Long? = when (action) {
        CareAction.Water -> lastWateredAt
        CareAction.Feed -> lastFedAt
        CareAction.Check -> lastCheckedAt
    }

    fun previous(action: CareAction): Long? = when (action) {
        CareAction.Water -> previousWateredAt
        CareAction.Feed -> previousFedAt
        CareAction.Check -> previousCheckedAt
    }

    companion object {
        const val PHOTO_FIELD = "photo"

        fun lastField(action: CareAction): String = when (action) {
            CareAction.Water -> "lastWateredAt"
            CareAction.Feed -> "lastFedAt"
            CareAction.Check -> "lastCheckedAt"
        }

        fun previousField(action: CareAction): String = when (action) {
            CareAction.Water -> "previousWateredAt"
            CareAction.Feed -> "previousFedAt"
            CareAction.Check -> "previousCheckedAt"
        }
    }
}

/** `users/{uid}/plants/{plantId}/events/{eventId}` */
@Serializable
internal data class EventDocument(
    val type: String = CareEventType.Note.name,
    val at: Long = 0,
    val detail: String? = null,
) {
    fun toEvent(id: String) = CareEvent(
        id = id,
        type = enumOrDefault(type, CareEventType.Note),
        at = Instant.fromEpochMilliseconds(at),
        detail = detail,
    )
}

internal val CareAction.eventType: CareEventType
    get() = when (this) {
        CareAction.Water -> CareEventType.Water
        CareAction.Feed -> CareEventType.Feed
        CareAction.Check -> CareEventType.Check
    }
