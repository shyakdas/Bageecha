package com.bageecha.feature.plus.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.perOwner
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.plus.domain.PlusStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlin.time.Clock

/**
 * `plus/{uid}`: written by the Plus server function or by hand for the free access list.
 * - `plusUntil`: epoch milliseconds; Plus is on until then.
 * - `checkLimit`, `voiceMinutesLimit`: this person's monthly fair use, if not the default.
 * - `checksUsed`: cloud checks used this month. `trialChecksUsed`: free trial checks used.
 */
@Serializable
internal data class PlusDocument(
    val plusUntil: Long? = null,
    val checkLimit: Int? = null,
    val voiceMinutesLimit: Int? = null,
    val checksUsed: Int = 0,
    val trialChecksUsed: Int = 0,
)

class FirestorePlusRepository(
    private val store: DocumentStore,
    private val auth: AuthRepository,
    private val clock: Clock = Clock.System,
) : PlusRepository {
    override val status: Flow<PlusStatus> = auth.perOwner(PlusStatus()) { uid ->
        store.observeDocument(OwnerPaths.plus(uid)).map { doc ->
            val plus = doc?.decode<PlusDocument>() ?: PlusDocument()
            PlusStatus(
                isSubscribed = (plus.plusUntil ?: 0L) > clock.now().toEpochMilliseconds(),
                freeChecksLeft = (PlusStatus.FREE_TRIAL_CHECKS - plus.trialChecksUsed).coerceAtLeast(0),
                checksUsed = plus.checksUsed,
                checkLimit = plus.checkLimit ?: PlusStatus.MONTHLY_CHECK_LIMIT,
                voiceMinutesLimit = plus.voiceMinutesLimit ?: PlusStatus.MONTHLY_VOICE_MINUTES,
            )
        }
    }
}
