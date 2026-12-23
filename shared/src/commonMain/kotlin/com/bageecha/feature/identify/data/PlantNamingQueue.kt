package com.bageecha.feature.identify.data

import com.bageecha.core.data.NetworkMonitor
import com.bageecha.feature.garden.domain.PlantEditor
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.PlantToName
import com.bageecha.feature.identify.domain.GeminiModels
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.identify.domain.filledInto
import com.bageecha.feature.identify.domain.health
import com.bageecha.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

/** How long the queue waits between Gemini calls, so the free tier isn't flooded. */
data class NamingPace(
    /** After a plant is named (or given up on). */
    val betweenMillis: Long = 1_000L,
    /** After a failure, times the number of tries so far. */
    val retryMillis: Long = 5_000L,
    /** After Gemini said it is busy, times the number of tries so far. */
    val busyMillis: Long = 20_000L,
)

/**
 * Names plants in the background, so the owner never waits for the AI: Add plant saves a plant at
 * once when the owner taps Save before Gemini has named it, and hands its photo here ([nameLater]).
 * The queue watches the plants waiting for a name and asks Gemini ([PlantIdentifier]) about each
 * one's photo, [WORKERS] at a time and paced by [NamingPace]. A named plant gets its name (unless the
 * owner named it) and care from the answer; one with no plant in its photo, no photo, or [MAX_TRIES]
 * failures is marked failed, and the owner names it. It waits while the phone is offline or nobody
 * is signed in, and starts again with the app, since the waiting mark is kept with each plant.
 */
class PlantNamingQueue(
    private val editor: PlantEditor,
    private val photos: PlantPhotoRepository,
    private val identifier: PlantIdentifier?,
    private val settings: SettingsRepository,
    private val network: NetworkMonitor,
    private val pace: NamingPace = NamingPace(),
) {
    private val lock = Mutex()
    private val claimed = mutableSetOf<String>()
    private val tries = mutableMapOf<String, Int>()

    /** The photos just taken, larger than the kept copy, so the AI sees more; the oldest go first. */
    private val freshPhotos = LinkedHashMap<String, ByteArray>()

    /** Runs until [scope] ends; start it once, for the life of the app. Does nothing without an AI. */
    fun start(scope: CoroutineScope): Job = scope.launch {
        val ai = identifier ?: return@launch
        repeat(WORKERS) { launch { work(ai) } }
    }

    /**
     * Has the AI name the saved plant [plantId] from [photoJpeg] (the photo as sent to the AI), kept in
     * memory until it is named, while there's room; after a restart the plant's own small photo is used.
     * With [keepName] (the owner typed one), the AI only fills in its kind and care. Set the plant's own
     * photo first, so the queue always finds one.
     */
    suspend fun nameLater(plantId: String, photoJpeg: ByteArray, keepName: Boolean = false) {
        lock.withLock {
            freshPhotos.remove(plantId)
            freshPhotos[plantId] = photoJpeg
            while (freshPhotos.size > MAX_FRESH_PHOTOS) freshPhotos.remove(freshPhotos.keys.first())
        }
        editor.markWaitingForName(plantId, keepName)
    }

    private suspend fun work(ai: PlantIdentifier) {
        while (true) {
            val step = runCatching { nextStep(ai) }
            val failure = step.exceptionOrNull()
            if (failure is CancellationException) throw failure
            // A read that failed (say, just after a sign-out): wait, then look again.
            if (failure != null) delay(pace.busyMillis)
        }
    }

    /** Waits for the phone to be online and a plant to name, then names it and waits its pace. */
    private suspend fun nextStep(ai: PlantIdentifier) {
        network.isOnline.first { it }
        val plant = claimNext() ?: return
        try {
            delay(pace.waitAfter(nameOne(ai, plant)))
        } finally {
            lock.withLock { claimed.remove(plant.id) }
        }
    }

    /** The first waiting plant no other worker has, once there is one; null if another took it first. */
    private suspend fun claimNext(): PlantToName? {
        val waiting = editor.observeWaitingForName().first { list ->
            lock.withLock { list.any { it.id !in claimed } }
        }
        return lock.withLock {
            waiting.firstOrNull { it.id !in claimed }?.also { claimed += it.id }
        }
    }

    private suspend fun nameOne(ai: PlantIdentifier, plant: PlantToName): Outcome {
        val photo = lock.withLock { freshPhotos[plant.id] } ?: photos.observePhoto(plant.id).first()?.jpeg
        if (photo == null) return giveUp(plant)
        val result = runCatching { ai.identify(photo, settings.settings.value.language.tag) }
        val guess = result.getOrNull()
        return when {
            guess == null -> failed(plant, result.exceptionOrNull())

            !guess.isPlant -> giveUp(plant)

            else -> {
                editor.finishNaming(plant.id, guess.filledInto(plant.care), plant.name, guess.health())
                forget(plant.id)
                Outcome.Done
            }
        }
    }

    private suspend fun failed(plant: PlantToName, failure: Throwable?): Outcome {
        if (failure is CancellationException) throw failure
        // Offline isn't the plant's fault: it is tried again, uncounted, once the phone is back online.
        val count = if (network.isOnline.value) {
            lock.withLock { ((tries[plant.id] ?: 0) + 1).also { tries[plant.id] = it } }
        } else {
            0
        }
        return when {
            count == 0 -> Outcome.Offline
            count >= MAX_TRIES -> giveUp(plant)
            failure != null && GeminiModels.isBusy(failure) -> Outcome.Busy(count)
            else -> Outcome.Retry(count)
        }
    }

    private suspend fun giveUp(plant: PlantToName): Outcome {
        editor.markNamingFailed(plant.id)
        forget(plant.id)
        return Outcome.Done
    }

    private suspend fun forget(plantId: String) {
        lock.withLock {
            freshPhotos.remove(plantId)
            tries.remove(plantId)
        }
    }

    private sealed interface Outcome {
        data object Done : Outcome

        data object Offline : Outcome

        data class Retry(val tries: Int) : Outcome

        data class Busy(val tries: Int) : Outcome
    }

    private fun NamingPace.waitAfter(outcome: Outcome): Long = when (outcome) {
        Outcome.Done -> betweenMillis
        Outcome.Offline -> 0L
        is Outcome.Retry -> retryMillis * outcome.tries
        is Outcome.Busy -> busyMillis * outcome.tries
    }

    companion object {
        /** Plants named at the same time: two keeps it quick without flooding the free tier. */
        const val WORKERS = 2

        /** Tries per plant before the owner is asked to name it. */
        const val MAX_TRIES = 3

        /** About 100 KB each, so at most a few MB held. */
        const val MAX_FRESH_PHOTOS = 60
    }
}
