package com.bageecha.feature.addplant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.model.CareRanges
import com.bageecha.feature.garden.domain.model.PlantCare
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.identify.data.PlantNamingQueue
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.identify.domain.filledInto
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.ui.photo.PhotoShrinker
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddPlantUiState(
    val kind: PlantKind = PlantKind.Money,
    val name: String = "",
    val bedName: String = "",
    /** The owner's beds, offered as quick picks. */
    val bedNames: List<String> = emptyList(),
    val sunlight: Sunlight = Sunlight.FullSun,
    val waterEveryDays: Int = AddPlantViewModel.DEFAULT_WATER_DAYS,
    /** 0 means the plant isn't fed on a schedule. */
    val feedEveryDays: Int = AddPlantViewModel.DEFAULT_FEED_DAYS,
    val isSaving: Boolean = false,
    val savedName: String? = null,
    val saveFailed: Boolean = false,
    /** Whether this build can name a plant from a photo. */
    val canIdentify: Boolean = false,
    val photo: PhotoCheck = PhotoCheck.None,
    /** Saving while the AI still looks names the plant in the background, so Save needn't wait for it. */
    val canNameLater: Boolean = false,
)

/** Where the photo check stands: no photo yet, the AI looking, its answer, or a problem. */
sealed interface PhotoCheck {
    data object None : PhotoCheck

    class Looking(val photo: ByteArray) : PhotoCheck

    class Named(val photo: ByteArray, val guess: PlantGuess) : PhotoCheck

    class NotAPlant(val photo: ByteArray) : PhotoCheck

    class Failed(val photo: ByteArray) : PhotoCheck
}

private data class Form(
    val kind: PlantKind = PlantKind.Money,
    val name: String = "",
    val bedName: String? = null,
    val sunlight: Sunlight = Sunlight.FullSun,
    val waterEveryDays: Int = AddPlantViewModel.DEFAULT_WATER_DAYS,
    val feedEveryDays: Int = AddPlantViewModel.DEFAULT_FEED_DAYS,
    val isSaving: Boolean = false,
    val savedName: String? = null,
    val saveFailed: Boolean = false,
    val photo: PhotoCheck = PhotoCheck.None,
)

@Suppress("LongParameterList") // Defaults keep the tests short; Koin passes every dependency.
class AddPlantViewModel(
    private val garden: GardenRepository,
    private val identifier: PlantIdentifier? = null,
    private val settings: SettingsRepository? = null,
    /** Makes the small copy of the photo that is kept with the new plant. */
    private val shrinker: PhotoShrinker? = null,
    /** Keeps that small copy as the new plant's photo, once the plant is saved. */
    private val photos: PlantPhotoRepository? = null,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    /** Names a plant saved before the AI answered, in the background. */
    private val naming: PlantNamingQueue? = null,
) : ViewModel() {
    private val form = MutableStateFlow(Form())
    private val bedNames = garden.observeBeds().map { beds -> beds.map { it.name } }

    /** The AI looking at the latest photo; a new photo, or a save that names the plant later, stops it. */
    private var guessJob: Job? = null

    val uiState: StateFlow<AddPlantUiState> = combine(form, bedNames) { f, beds ->
        AddPlantUiState(
            kind = f.kind,
            name = f.name,
            // Until the owner picks or types a bed, suggest their first one.
            bedName = f.bedName ?: beds.firstOrNull().orEmpty(),
            bedNames = beds,
            sunlight = f.sunlight,
            waterEveryDays = f.waterEveryDays,
            feedEveryDays = f.feedEveryDays,
            isSaving = f.isSaving,
            savedName = f.savedName,
            saveFailed = f.saveFailed,
            canIdentify = identifier != null,
            photo = f.photo,
            canNameLater = naming != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AddPlantUiState())

    fun onKindPicked(kind: PlantKind) = form.update { it.copy(kind = kind) }

    fun onNameChanged(name: String) = form.update { it.copy(name = name.take(MAX_NAME_LENGTH)) }

    fun onBedChanged(bed: String) = form.update { it.copy(bedName = bed.take(MAX_NAME_LENGTH)) }

    fun onSunlightPicked(sunlight: Sunlight) = form.update { it.copy(sunlight = sunlight) }

    fun onFewerDays() = form.update { it.copy(waterEveryDays = (it.waterEveryDays - 1).coerceAtLeast(MIN_DAYS)) }

    fun onMoreDays() = form.update { it.copy(waterEveryDays = (it.waterEveryDays + 1).coerceAtMost(MAX_DAYS)) }

    fun onFewerFeedDays() = form.update {
        it.copy(feedEveryDays = (it.feedEveryDays - FEED_STEP_DAYS).coerceAtLeast(0))
    }

    fun onMoreFeedDays() = form.update {
        it.copy(feedEveryDays = (it.feedEveryDays + FEED_STEP_DAYS).coerceAtMost(MAX_FEED_DAYS))
    }

    /** A photo from the camera (null if the person backed out): the AI names the plant and fills the form. */
    fun onPhotoTaken(photo: ByteArray?) {
        val ai = identifier ?: return
        if (photo == null) return
        form.update { it.copy(photo = PhotoCheck.Looking(photo)) }
        val language = settings?.settings?.value?.language?.tag ?: "en"
        guessJob?.cancel()
        guessJob = viewModelScope.launch {
            val result = runCatching { ai.identify(photo, language) }
            val guess = result.getOrNull()
            form.update { current ->
                when {
                    guess == null -> current.copy(photo = PhotoCheck.Failed(photo))
                    !guess.isPlant -> current.copy(photo = PhotoCheck.NotAPlant(photo))
                    else -> current.filledFrom(guess).copy(photo = PhotoCheck.Named(photo, guess))
                }
            }
        }
    }

    /**
     * Saves the plant, with a small copy of the photo taken for the photo check (unless it showed no
     * plant). Blank fields fall back to [defaultName] and [defaultBed].
     *
     * The owner needn't wait for the AI: saved while it still looks (or with no name, with a photo),
     * the plant is saved at once, named from [placeholder] with its number (such as "New plant %1$d")
     * unless they typed a name, and [PlantNamingQueue] names it and fills its care in the background.
     */
    fun onSave(defaultName: String, defaultBed: String, placeholder: String = defaultName) {
        // Read the form itself, so a save right after typing never misses the last change.
        val current = form.value
        if (current.isSaving || current.savedName != null) return
        val typedName = current.name.trim()
        val bed = (current.bedName ?: uiState.value.bedName).trim().ifEmpty { defaultBed }
        val later = naming?.let { current.photoToNameLater() }
        if (later != null) guessJob?.cancel()
        form.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = runCatching {
                val name = typedName.ifEmpty { if (later != null) garden.nextPlaceholder(placeholder) else defaultName }
                val plant = garden.addPlant(current.toNewPlant(name, bed))
                // The photo goes on before the plant waits for a name, so the queue always finds one.
                photos?.keepPhoto(plant.id, current.photo, shrinker)
                if (later != null) naming?.nameLaterKeepingPlant(plant.id, later, keepName = typedName.isNotEmpty())
                name
            }
            analytics.logEvent(
                if (result.isSuccess) {
                    AnalyticsEvent.PlantAdded(
                        kind = current.kind.name.lowercase(),
                        aiFilled = current.photo is PhotoCheck.Named,
                        feedSchedule = current.feedEveryDays > 0,
                    )
                } else {
                    AnalyticsEvent.PlantAddFailed
                },
            )
            form.update {
                it.copy(isSaving = false, savedName = result.getOrNull(), saveFailed = result.isFailure)
            }
            // Not saved after all: the AI goes back to looking at the photo it was stopped on.
            val stopped = current.photo
            if (result.isFailure && later != null && stopped is PhotoCheck.Looking) onPhotoTaken(stopped.photo)
        }
    }

    companion object {
        val SunlightOptions = CareRanges.SunlightOptions
        const val DEFAULT_WATER_DAYS = CareRanges.DEFAULT_WATER_DAYS
        const val DEFAULT_FEED_DAYS = CareRanges.DEFAULT_FEED_DAYS
        const val MIN_DAYS = CareRanges.MIN_DAYS
        const val MAX_DAYS = CareRanges.MAX_DAYS
        const val FEED_STEP_DAYS = CareRanges.FEED_STEP_DAYS
        const val MAX_FEED_DAYS = CareRanges.MAX_FEED_DAYS
        const val MAX_NAME_LENGTH = CareRanges.MAX_NAME_LENGTH
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private fun Form.toNewPlant(name: String, bed: String): NewPlant {
    // The AI judged the plant's health from the same photo that named it; Health shows it at once.
    val guess = (photo as? PhotoCheck.Named)?.guess
    return NewPlant(
        name = name,
        kind = kind,
        bedName = bed,
        sunlight = sunlight,
        waterEveryDays = waterEveryDays,
        feedEveryDays = feedEveryDays.takeIf { it > 0 },
        healthPercent = guess?.healthPercent,
        issue = guess?.issue,
    )
}

/**
 * The photo to name the plant from in the background, when saving shouldn't wait for the AI: it is
 * still looking, it failed (offline, say), or the owner cleared the name it gave. None without a photo
 * of a plant.
 */
private fun Form.photoToNameLater(): ByteArray? = when (val check = photo) {
    is PhotoCheck.Looking -> check.photo
    is PhotoCheck.Failed -> check.photo
    is PhotoCheck.Named -> check.photo.takeIf { name.isBlank() }
    is PhotoCheck.NotAPlant, PhotoCheck.None -> null
}

/** [template] (such as "New plant %1$d") with the number the new plant will have in the garden. */
private suspend fun GardenRepository.nextPlaceholder(template: String): String {
    val number = observePlants().first().size + 1
    return template.replace(NUMBER_PLACEHOLDER, number.toString())
}

private const val NUMBER_PLACEHOLDER = "%1\$d"

/** Hands the plant to the queue; the plant stays saved even when this fails, and the owner can name it. */
private suspend fun PlantNamingQueue.nameLaterKeepingPlant(plantId: String, photo: ByteArray, keepName: Boolean) {
    runCatching { nameLater(plantId, photo, keepName) }
}

private fun Form.filledFrom(guess: PlantGuess): Form {
    val care = guess.filledInto(PlantCare(name, kind, sunlight, waterEveryDays, feedEveryDays))
    return copy(
        name = care.name,
        kind = care.kind,
        sunlight = care.sunlight,
        waterEveryDays = care.waterEveryDays,
        feedEveryDays = care.feedEveryDays,
    )
}

/** Keeps a small copy of the photo as the new plant's photo. The plant stays saved even when this fails. */
private suspend fun PlantPhotoRepository.keepPhoto(plantId: String, check: PhotoCheck, shrinker: PhotoShrinker?) {
    runCatching { shrinker?.plantPhotoFrom(check)?.let { setPhoto(plantId, it) } }
}

/** The small copy of the photo the owner took, kept with the plant; none when it showed no plant. */
private suspend fun PhotoShrinker.plantPhotoFrom(check: PhotoCheck): PlantPhoto? {
    val photo = when (check) {
        is PhotoCheck.Looking -> check.photo
        is PhotoCheck.Named -> check.photo
        is PhotoCheck.Failed -> check.photo
        is PhotoCheck.NotAPlant, PhotoCheck.None -> null
    } ?: return null
    return thumbnail(photo)?.let { PlantPhoto.of(it) }
}
