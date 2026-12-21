package com.bageecha.feature.addplant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PhotoStep { Empty, Looking, Taken }

/** What the on-phone AI guessed from the photo. */
data class NameGuess(val name: String, val kind: PlantKind, val confidencePercent: Int)

data class AddPlantUiState(
    val photo: PhotoStep = PhotoStep.Empty,
    val guess: NameGuess? = null,
    val name: String = "",
    val bedName: String = AddPlantViewModel.BedOptions.first(),
    val sunlight: Sunlight = Sunlight.FullSun,
    val waterEveryDays: Int = AddPlantViewModel.DEFAULT_WATER_DAYS,
    val isSaving: Boolean = false,
    val savedName: String? = null,
) {
    val guessUsed: Boolean get() = guess != null && name == guess.name
}

class AddPlantViewModel(
    private val garden: GardenRepository,
    private val lookMillis: Long = LOOK_MILLIS,
) : ViewModel() {
    private val state = MutableStateFlow(AddPlantUiState())
    val uiState: StateFlow<AddPlantUiState> = state.asStateFlow()

    /** Takes the photo. The real camera comes later; the fake always sees a jasmine. */
    fun onTakePhoto() {
        if (state.value.photo != PhotoStep.Empty) return
        state.update { it.copy(photo = PhotoStep.Looking) }
        viewModelScope.launch {
            delay(lookMillis)
            state.update {
                it.copy(photo = PhotoStep.Taken, guess = NameGuess("Jasmine", PlantKind.Jasmine, GUESS_CONFIDENCE))
            }
        }
    }

    fun onUseGuess() = state.update { current -> current.guess?.let { current.copy(name = it.name) } ?: current }

    fun onNameChanged(name: String) = state.update { it.copy(name = name.take(MAX_NAME_LENGTH)) }

    fun onBedPicked(bed: String) = state.update { it.copy(bedName = bed) }

    fun onSunlightPicked(sunlight: Sunlight) = state.update { it.copy(sunlight = sunlight) }

    fun onFewerDays() = state.update { it.copy(waterEveryDays = (it.waterEveryDays - 1).coerceAtLeast(MIN_DAYS)) }

    fun onMoreDays() = state.update { it.copy(waterEveryDays = (it.waterEveryDays + 1).coerceAtMost(MAX_DAYS)) }

    fun onSave(defaultName: String) {
        val current = state.value
        if (current.isSaving || current.savedName != null) return
        val name = current.name.trim().ifEmpty { defaultName }
        state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            garden.addPlant(
                NewPlant(
                    name = name,
                    kind = current.guess?.kind ?: PlantKind.Money,
                    bedName = current.bedName,
                    sunlight = current.sunlight,
                    waterEveryDays = current.waterEveryDays,
                ),
            )
            state.update { it.copy(isSaving = false, savedName = name) }
        }
    }

    companion object {
        val BedOptions = listOf("Front garden", "Terrace pots", "Kitchen herbs", "Nursery")
        val SunlightOptions = listOf(Sunlight.FullSun, Sunlight.HalfShade, Sunlight.Shade)
        const val DEFAULT_WATER_DAYS = 2
        const val MIN_DAYS = 1
        const val MAX_DAYS = 14
        private const val MAX_NAME_LENGTH = 40
        private const val GUESS_CONFIDENCE = 88
        private const val LOOK_MILLIS = 1_500L
    }
}
