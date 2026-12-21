package com.bageecha.feature.plus.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.feature.plus.domain.BillingPeriod
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.plus.domain.PlusStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PlusUiState(
    val status: PlusStatus = PlusStatus(),
    val period: BillingPeriod = BillingPeriod.Yearly,
    val showAdvanced: Boolean = false,
)

class PlusViewModel(
    plus: PlusRepository,
) : ViewModel() {
    private val period = MutableStateFlow(BillingPeriod.Yearly)
    private val advanced = MutableStateFlow(false)

    val uiState: StateFlow<PlusUiState> = combine(plus.status, period, advanced) { status, billing, open ->
        PlusUiState(status = status, period = billing, showAdvanced = open)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlusUiState())

    fun onPeriodSelected(selected: BillingPeriod) {
        period.value = selected
    }

    fun onToggleAdvanced() {
        advanced.value = !advanced.value
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
