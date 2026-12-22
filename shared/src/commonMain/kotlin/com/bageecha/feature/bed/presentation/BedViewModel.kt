package com.bageecha.feature.bed.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.presentation.Load
import com.bageecha.core.presentation.Retry
import com.bageecha.core.presentation.valueOrNull
import com.bageecha.feature.garden.domain.BedEditor
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.BedWithPlants
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which dialog is open over the bed, if any. */
enum class BedDialog { Rename, Delete }

data class BedUiState(
    val bed: BedWithPlants? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val dialog: BedDialog? = null,
    val nameDraft: String = "",
    val isDeleting: Boolean = false,
) {
    val isMissing: Boolean get() = !isLoading && !loadFailed && bed == null && !isDeleting
    val canSaveName: Boolean get() = nameDraft.isNotBlank() && nameDraft.trim() != bed?.bed?.name
}

private data class BedEdit(
    val dialog: BedDialog? = null,
    val nameDraft: String = "",
    val isDeleting: Boolean = false,
)

/** One bed and every plant in it, with rename and delete. */
class BedViewModel(
    private val bedId: String,
    garden: GardenRepository,
    private val editor: BedEditor,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val retry = Retry()
    private val edit = MutableStateFlow(BedEdit())
    private val deletedChannel = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the bed has been deleted, so the screen can close. */
    val deleted: Flow<Unit> = deletedChannel.receiveAsFlow()

    val uiState: StateFlow<BedUiState> = combine(retry.observe { garden.observeBed(bedId) }, edit) { load, edit ->
        BedUiState(
            bed = load.valueOrNull,
            isLoading = load is Load.Loading,
            loadFailed = load is Load.Failed,
            dialog = edit.dialog,
            nameDraft = edit.nameDraft,
            isDeleting = edit.isDeleting,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BedUiState())

    fun onRetry() = retry.restart()

    fun onAskRename() = edit.update {
        it.copy(dialog = BedDialog.Rename, nameDraft = uiState.value.bed?.bed?.name.orEmpty())
    }

    fun onNameChange(name: String) = edit.update { it.copy(nameDraft = name.take(MAX_NAME_LENGTH)) }

    fun onSaveName() {
        val name = edit.value.nameDraft.trim()
        if (name.isEmpty()) return
        edit.update { it.copy(dialog = null) }
        analytics.logEvent(AnalyticsEvent.BedRenamed)
        viewModelScope.launch { editor.rename(bedId, name) }
    }

    fun onAskDelete() = edit.update { it.copy(dialog = BedDialog.Delete) }

    fun onCloseDialog() = edit.update { it.copy(dialog = null) }

    fun onConfirmDelete() {
        if (edit.value.isDeleting) return
        edit.update { it.copy(dialog = null, isDeleting = true) }
        viewModelScope.launch {
            editor.delete(bedId)
            analytics.logEvent(AnalyticsEvent.BedDeleted)
            deletedChannel.send(Unit)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val MAX_NAME_LENGTH = 40
    }
}
