package com.bageecha.feature.addplant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

class AddPlantViewModel(
    private val garden: GardenRepository,
    private val identifier: PlantIdentifier? = null,
    private val settings: SettingsRepository? = null,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val form = MutableStateFlow(Form())
    private val bedNames = garden.observeBeds().map { beds -> beds.map { it.name } }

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
        viewModelScope.launch {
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

    /** Saves the plant. Blank fields fall back to [defaultName] and [defaultBed]. */
    fun onSave(defaultName: String, defaultBed: String) {
        // Read the form itself, so a save right after typing never misses the last change.
        val current = form.value
        if (current.isSaving || current.savedName != null) return
        val name = current.name.trim().ifEmpty { defaultName }
        val bed = (current.bedName ?: uiState.value.bedName).trim().ifEmpty { defaultBed }
        form.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = runCatching {
                garden.addPlant(
                    NewPlant(
                        name = name,
                        kind = current.kind,
                        bedName = bed,
                        sunlight = current.sunlight,
                        waterEveryDays = current.waterEveryDays,
                        feedEveryDays = current.feedEveryDays.takeIf { it > 0 },
                    ),
                )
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
                it.copy(
                    isSaving = false,
                    savedName = name.takeIf { result.isSuccess },
                    saveFailed = result.isFailure,
                )
            }
        }
    }

    companion object {
        val SunlightOptions = listOf(Sunlight.FullSun, Sunlight.HalfShade, Sunlight.Shade)
        const val DEFAULT_WATER_DAYS = 2
        const val DEFAULT_FEED_DAYS = 14
        const val MIN_DAYS = 1
        const val MAX_DAYS = 14
        const val FEED_STEP_DAYS = 7
        const val MAX_FEED_DAYS = 56
        const val MAX_NAME_LENGTH = 40
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private fun Form.filledFrom(guess: PlantGuess): Form = copy(
    name = guess.name.take(AddPlantViewModel.MAX_NAME_LENGTH),
    kind = guess.kind ?: kind,
    sunlight = guess.sunlight?.takeIf { it in AddPlantViewModel.SunlightOptions } ?: sunlight,
    waterEveryDays = guess.waterEveryDays?.coerceIn(AddPlantViewModel.MIN_DAYS, AddPlantViewModel.MAX_DAYS)
        ?: waterEveryDays,
    feedEveryDays = guess.feedEveryDays?.let(::feedStepFor) ?: feedEveryDays,
)

/** Rounds to the stepper's weeks; anything fed, however often, shows as at least a week. */
private fun feedStepFor(days: Int): Int {
    if (days == 0) return 0
    val step = AddPlantViewModel.FEED_STEP_DAYS
    return ((days + step / 2) / step * step).coerceIn(step, AddPlantViewModel.MAX_FEED_DAYS)
}
