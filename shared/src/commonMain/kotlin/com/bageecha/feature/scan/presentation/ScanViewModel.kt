package com.bageecha.feature.scan.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.assistant.domain.CareAssistant
import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.assistant.domain.ScanResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val mode: ScanMode = ScanMode.Health,
    val progress: Int = 0,
    val result: ScanResult? = null,
    val flashOn: Boolean = false,
    /** False until the on-phone plant model ships; the screen then says it is coming soon. */
    val isAvailable: Boolean = true,
) {
    val isChecking: Boolean get() = result == null
}

/** Runs the on-phone check, once a [CareAssistant] is available. */
class ScanViewModel(
    private val assistant: CareAssistant?,
) : ViewModel() {
    private val state = MutableStateFlow(ScanUiState(isAvailable = assistant != null))
    val uiState: StateFlow<ScanUiState> = state.asStateFlow()
    private var check: Job? = null

    init {
        runCheck()
    }

    fun onModeSelected(mode: ScanMode) {
        if (mode == state.value.mode) return
        state.update { it.copy(mode = mode) }
        runCheck()
    }

    fun onCheckAgain() = runCheck()

    fun onToggleFlash() = state.update { it.copy(flashOn = !it.flashOn) }

    private fun runCheck() {
        val assistant = assistant ?: return
        check?.cancel()
        val mode = state.value.mode
        state.update { it.copy(progress = 0, result = null) }
        check = viewModelScope.launch {
            assistant.scan(mode).collect { percent -> state.update { it.copy(progress = percent) } }
            state.update { it.copy(result = assistant.result(mode)) }
        }
    }
}
