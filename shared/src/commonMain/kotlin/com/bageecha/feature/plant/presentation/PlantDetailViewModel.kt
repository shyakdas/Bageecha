package com.bageecha.feature.plant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.model.Plant
import com.bageecha.feature.garden.domain.model.PlantPhoto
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
) {
    /** Loaded, and there is no such plant: removed, or an old link. */
    val isMissing: Boolean get() = !isLoading && !loadFailed && plant == null && !isDeleting
}

private data class DeleteState(val ask: Boolean = false, val deleting: Boolean = false)

class PlantDetailViewModel(
    private val plantId: String,
    private val garden: GardenRepository,
    private val photos: PlantPhotoRepository? = null,
    private val shrinker: PhotoShrinker? = null,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val doneSteps = MutableStateFlow(emptySet<Int>())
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
    ) { load, picture, steps, deleting ->
        PlantDetailUiState(
            plant = load.valueOrNull,
            photo = picture,
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
            doneSteps = steps,
            askDelete = deleting.ask,
            isDeleting = deleting.deleting,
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

    /** Takes the photo off the plant; its drawing shows again. */
    fun onRemovePhoto() {
        val repository = photos ?: return
        viewModelScope.launch { runCatching { repository.removePhoto(plantId) } }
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
    }
}
