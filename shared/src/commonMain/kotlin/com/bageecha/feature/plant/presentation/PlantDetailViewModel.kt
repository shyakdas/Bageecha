package com.bageecha.feature.plant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.PlantEditor
import com.bageecha.feature.garden.domain.PlantHealth
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.model.CareRanges
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantPhoto
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.ui.photo.PhotoShrinker
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlantDetailUiState(
    val plant: Plant? = null,
    /** The owner's own photo of the plant, or null to show its drawing. */
    val photo: PlantPhoto? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val doneSteps: Set<Int> = emptySet(),
    val askDelete: Boolean = false,
    val isDeleting: Boolean = false,
    /** The name being typed in the rename box, or null while it is closed. */
    val renameDraft: String? = null,
    /** Whether the plant can be renamed here. */
    val canRename: Boolean = false,
    /** Whether Health can run a photo check from here. */
    val canCheckHealth: Boolean = false,
    /** A health check started from the Health tile. */
    val healthCheck: HealthCheckRun = HealthCheckRun.Idle,
) {
    /** Loaded, and there is no such plant: removed, or an old link. */
    val isMissing: Boolean get() = !isLoading && !loadFailed && plant == null && !isDeleting
}

/** A health check started from the plant page: none, the AI looking, or it couldn't answer. */
enum class HealthCheckRun { Idle, Checking, Failed }

private data class DeleteState(val ask: Boolean = false, val deleting: Boolean = false)

@Suppress("LongParameterList", "TooManyFunctions") // One function per thing the owner can do on the page.
class PlantDetailViewModel(
    private val plantId: String,
    private val garden: GardenRepository,
    private val photos: PlantPhotoRepository? = null,
    private val shrinker: PhotoShrinker? = null,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    /** Renames the plant and keeps its health; without it there is no Rename. */
    private val editor: PlantEditor? = null,
    /** Checks the plant's health from its photo, for the Health tile. */
    private val checker: PlantHealthChecker? = null,
    private val settings: SettingsRepository? = null,
) : ViewModel() {
    private val doneSteps = MutableStateFlow(emptySet<Int>())
    private val healthCheck = MutableStateFlow(HealthCheckRun.Idle)
    private val renameDraft = MutableStateFlow<String?>(null)
    private val delete = MutableStateFlow(DeleteState())
    private val retry = Retry()
    private val deletedChannel = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the plant is deleted, to leave its page. */
    val deleted: Flow<Unit> = deletedChannel.receiveAsFlow()

    private val plantPhoto: Flow<PlantPhoto?> = photos?.observePhoto(plantId)?.catch { emit(null) } ?: flowOf(null)

    val uiState: StateFlow<PlantDetailUiState> = combine(
        retry.observe { garden.observePlant(plantId) },
        plantPhoto,
        doneSteps,
        delete,
        combine(renameDraft, healthCheck, ::Pair),
    ) { load, picture, steps, deleting, (draft, check) ->
        PlantDetailUiState(
            plant = load.valueOrNull,
            photo = picture,
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
            doneSteps = steps,
            askDelete = deleting.ask,
            isDeleting = deleting.deleting,
            renameDraft = draft,
            canRename = editor != null,
            canCheckHealth = checker != null && editor != null,
            healthCheck = check,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlantDetailUiState())

    fun onToggleStep(index: Int) = doneSteps.update { if (index in it) it - index else it + index }

    fun onRetry() = retry.restart()

    /** A photo from Bageecha's camera (null if the person backed out): a small copy becomes the plant's photo. */
    fun onPhotoTaken(photo: ByteArray?) {
        val repository = photos ?: return
        val shrink = shrinker
        if (photo == null || shrink == null) return
        viewModelScope.launch {
            val small = shrink.thumbnail(photo) ?: return@launch
            runCatching { repository.setPhoto(plantId, PlantPhoto.of(small)) }
        }
    }

    /**
     * Checks the plant's health for the Health tile, from [photo] (a new one from the camera) or else
     * the plant's own photo; a new photo also becomes the plant's photo when it has none. Does nothing
     * without a photo, or while a check is running.
     */
    fun onCheckHealth(photo: ByteArray? = null) {
        val plant = uiState.value.plant
        val jpeg = photo ?: uiState.value.photo?.jpeg
        if (plant == null || jpeg == null || healthCheck.value == HealthCheckRun.Checking) return
        val ai = checker ?: return
        healthCheck.value = HealthCheckRun.Checking
        viewModelScope.launch {
            if (photo != null && uiState.value.photo == null) onPhotoTaken(photo)
            val language = settings?.settings?.value?.language?.tag ?: DEFAULT_LANGUAGE
            val result = runCatching { ai.check(jpeg, language, plant.name) }
            val health = result.getOrNull()?.takeIf { it.isPlant }?.let { check ->
                check.healthPercent?.let { PlantHealth(it, check.title.takeIf { check.needsCare }) }
            }
            if (health != null) runCatching { editor?.recordHealth(plantId, health) }
            healthCheck.value = if (health != null) HealthCheckRun.Idle else HealthCheckRun.Failed
        }
    }

    /** Takes the photo off the plant; its drawing shows again. */
    fun onRemovePhoto() {
        val repository = photos ?: return
        viewModelScope.launch { runCatching { repository.removePhoto(plantId) } }
    }

    /** Opens the rename box with the plant's name in it. */
    fun onAskRename() {
        renameDraft.value = uiState.value.plant?.name.orEmpty()
    }

    /** The name typed so far; null closes the box without saving. */
    fun onRenameDraft(name: String?) {
        renameDraft.value = name?.take(CareRanges.MAX_NAME_LENGTH)
    }

    /** Saves the typed name; the plant then stops waiting for the AI to name it. */
    fun onSaveRename() {
        val name = renameDraft.value?.trim().orEmpty()
        val renamer = editor
        if (name.isEmpty() || renamer == null) return
        renameDraft.value = null
        viewModelScope.launch { runCatching { renamer.rename(plantId, name) } }
    }

    fun onAskDelete() = delete.update { it.copy(ask = true) }

    fun onCancelDelete() = delete.update { it.copy(ask = false) }

    fun onConfirmDelete() {
        delete.value = DeleteState(deleting = true)
        viewModelScope.launch {
            runCatching { garden.deletePlant(plantId) }
                .onSuccess {
                    analytics.logEvent(AnalyticsEvent.PlantDeleted)
                    deletedChannel.send(Unit)
                }
                .onFailure {
                    analytics.logEvent(AnalyticsEvent.PlantDeleteFailed)
                    delete.value = DeleteState()
                }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val DEFAULT_LANGUAGE = "en"
    }
}
