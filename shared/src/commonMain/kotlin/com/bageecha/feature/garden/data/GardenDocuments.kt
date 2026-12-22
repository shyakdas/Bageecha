package com.bageecha.feature.garden.data

import com.bageecha.core.data.enumOrDefault
import com.bageecha.core.time.toInstantOrNull
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareEvent
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.feature.garden.domain.model.NamingState
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantKind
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
 * marked done by mistake can be undone the same day. [naming] is "pending" while the AI still has to
 * name a plant saved before it had named it from its photo, "care" while it only has to fill in the
 * care of one the owner named, "failed" when it couldn't name it, and null otherwise.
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
    val naming: String? = null,
) {
    val namingState: NamingState
        get() = when (naming) {
            NAMING_PENDING -> NamingState.Pending
            NAMING_FAILED -> NamingState.Failed
            else -> NamingState.None
        }

    /** The AI still has to look at the plant's photo: to name it, or only to fill in its care. */
    val isWaiting: Boolean get() = naming == NAMING_PENDING || naming == NAMING_CARE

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
        namingState = namingState,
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
        const val NAMING_FIELD = "naming"
        const val NAMING_PENDING = "pending"
        const val NAMING_CARE = "care"
        const val NAMING_FAILED = "failed"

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

/** `users/{uid}/plantPhotos/{plantId}`: the plant's small JPEG, base64, and when it was set (epoch ms). */
@Serializable
internal data class PlantPhotoDocument(
    val jpeg: String = "",
    val updatedAt: Long = 0,
)

internal val CareAction.eventType: CareEventType
    get() = when (this) {
        CareAction.Water -> CareEventType.Water
        CareAction.Feed -> CareEventType.Feed
        CareAction.Check -> CareEventType.Check
    }
