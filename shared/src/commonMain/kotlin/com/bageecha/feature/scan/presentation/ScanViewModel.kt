package com.bageecha.feature.scan.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.assistant.domain.AiProblem
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.PlantEditor
import com.bageecha.feature.garden.domain.PlantHealth
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.ui.photo.PhotoShrinker
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One of the owner's plants, offered as a pick for the photo. */
data class PlantChoice(
    val id: String,
    val name: String,
    val kind: PlantKind,
)

/** Where the health check stands: no photo yet, the AI looking, its answer, or a problem. */
sealed interface HealthCheckState {
    data object Idle : HealthCheckState

    class Looking(val photo: ByteArray) : HealthCheckState

    class Done(val photo: ByteArray, val check: HealthCheck) : HealthCheckState

    class NotAPlant(val photo: ByteArray) : HealthCheckState

    /**
     * The check failed. [problem] is the likeliest cause and [detail] the error itself; debug builds
     * show both under the message, so the real cause is visible on the phone.
     */
    class Failed(
        val photo: ByteArray,
        val problem: AiProblem = AiProblem.OTHER,
        val detail: String = "",
    ) : HealthCheckState
}

data class ScanUiState(
    val check: HealthCheckState = HealthCheckState.Idle,
    val plants: List<PlantChoice> = emptyList(),
    /** The plant the photo shows, when the owner picked one. */
    val selectedPlantId: String? = null,
)

private data class ScanForm(
    val check: HealthCheckState = HealthCheckState.Idle,
    val selectedPlantId: String? = null,
)

/**
 * The photo health check: the owner takes a photo and Gemini says what is wrong and what to do. When
 * the owner picked a plant that has no photo yet, a small copy of this one becomes its photo.
 */
class ScanViewModel(
    private val checker: PlantHealthChecker,
    garden: GardenRepository,
    private val settings: SettingsRepository,
    private val photos: PlantPhotoRepository? = null,
    private val shrinker: PhotoShrinker? = null,
    /** Keeps the result on the picked plant, for its Health tile. */
    private val editor: PlantEditor? = null,
) : ViewModel() {
    private val form = MutableStateFlow(ScanForm())
    private val plants = garden.observePlants()
        .map { list -> list.map { PlantChoice(it.id, it.name, it.kind) } }
        .catch { emit(emptyList()) }
    private var running: Job? = null

    val uiState: StateFlow<ScanUiState> = combine(form, plants) { f, choices ->
        ScanUiState(
            check = f.check,
            plants = choices,
            selectedPlantId = f.selectedPlantId?.takeIf { id -> choices.any { it.id == id } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ScanUiState())

    /** Picks the plant the photo shows; picking it again clears the pick. */
    fun onPlantPicked(plantId: String) = form.update {
        it.copy(selectedPlantId = plantId.takeIf { id -> id != it.selectedPlantId })
    }

    /** A photo from the camera, or null if the person backed out. */
    fun onPhotoTaken(photo: ByteArray?) {
        if (photo != null) runCheck(photo)
    }

    /** Sends the same photo again after a failure. */
    fun onRetry() {
        val failed = form.value.check as? HealthCheckState.Failed ?: return
        runCheck(failed.photo)
    }

    private fun runCheck(photo: ByteArray) {
        running?.cancel()
        form.update { it.copy(check = HealthCheckState.Looking(photo)) }
        val language = settings.settings.value.language.tag
        val plant = uiState.value.plants.firstOrNull { it.id == form.value.selectedPlantId }
        running = viewModelScope.launch {
            val outcome = runCatching { checker.check(photo, language, plant?.name) }
            // A newer photo cancelled this check: leave its state alone.
            ensureActive()
            val check = outcome.getOrNull()
            val failure = outcome.exceptionOrNull()
            form.update {
                it.copy(
                    check = when {
                        check == null -> HealthCheckState.Failed(
                            photo = photo,
                            problem = failure?.let(AiProblem::of) ?: AiProblem.OTHER,
                            detail = failure?.let(AiProblem::describe).orEmpty(),
                        )

                        !check.isPlant -> HealthCheckState.NotAPlant(photo)

                        else -> HealthCheckState.Done(photo, check)
                    },
                )
            }
            if (check?.isPlant == true && plant != null) {
                check.healthPercent?.let { percent ->
                    val health = PlantHealth(percent, check.title.takeIf { check.needsCare })
                    runCatching { editor?.recordHealth(plant.id, health) }
                }
                keepAsPlantPhoto(plant.id, photo)
            }
        }
    }

    /** Keeps a small copy of [photo] as the plant's photo, only if it still has none. */
    private suspend fun keepAsPlantPhoto(plantId: String, photo: ByteArray) {
        val repository = photos ?: return
        val shrink = shrinker ?: return
        runCatching {
            // Look first, so a plant that already has a photo costs no shrinking.
            if (repository.observePhoto(plantId).first() == null) {
                shrink.thumbnail(photo)?.let { repository.setPhotoIfMissing(plantId, PlantPhoto.of(it)) }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
