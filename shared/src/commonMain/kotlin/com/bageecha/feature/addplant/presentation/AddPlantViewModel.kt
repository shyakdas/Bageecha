package com.bageecha.feature.addplant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.NewPlant
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.Sunlight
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
)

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
)

class AddPlantViewModel(
    private val garden: GardenRepository,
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
        private const val MAX_NAME_LENGTH = 40
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
