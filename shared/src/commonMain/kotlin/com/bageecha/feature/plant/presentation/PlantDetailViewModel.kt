package com.bageecha.feature.plant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.model.Plant
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A voice note recorded on this screen (kept in memory in the UI build). */
data class VoiceNote(val seconds: Int)

data class PlantDetailUiState(
    val plant: Plant? = null,
    val isLoading: Boolean = true,
    val doneSteps: Set<Int> = emptySet(),
    val isRecording: Boolean = false,
    val recordingSeconds: Int = 0,
    val voiceNotes: List<VoiceNote> = emptyList(),
)

private data class LocalState(
    val doneSteps: Set<Int> = emptySet(),
    val isRecording: Boolean = false,
    val recordingSeconds: Int = 0,
    val voiceNotes: List<VoiceNote> = emptyList(),
)

class PlantDetailViewModel(
    plantId: String,
    garden: GardenRepository,
) : ViewModel() {
    private val local = MutableStateFlow(LocalState())
    private var recording: Job? = null

    val uiState: StateFlow<PlantDetailUiState> = combine(garden.observePlant(plantId), local) { plant, ui ->
        PlantDetailUiState(
            plant = plant,
            isLoading = false,
            doneSteps = ui.doneSteps,
            isRecording = ui.isRecording,
            recordingSeconds = ui.recordingSeconds,
            voiceNotes = ui.voiceNotes,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlantDetailUiState())

    fun onToggleStep(index: Int) = local.update {
        it.copy(doneSteps = if (index in it.doneSteps) it.doneSteps - index else it.doneSteps + index)
    }

    /** Starts a voice note, or stops and keeps it. Real recording comes with the backend work. */
    fun onToggleRecording() {
        if (local.value.isRecording) {
            recording?.cancel()
            local.update {
                it.copy(
                    isRecording = false,
                    voiceNotes =
                    listOf(VoiceNote(it.recordingSeconds)) + it.voiceNotes,
                )
            }
        } else {
            local.update { it.copy(isRecording = true, recordingSeconds = 0) }
            recording = viewModelScope.launch {
                while (true) {
                    delay(ONE_SECOND_MILLIS)
                    local.update { it.copy(recordingSeconds = it.recordingSeconds + 1) }
                }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val ONE_SECOND_MILLIS = 1_000L
    }
}
