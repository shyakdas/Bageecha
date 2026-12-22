package com.bageecha.feature.plus.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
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
)

class PlusViewModel(
    plus: PlusRepository,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val period = MutableStateFlow(BillingPeriod.Yearly)

    val uiState: StateFlow<PlusUiState> = combine(plus.status, period) { status, billing ->
        PlusUiState(status = status, period = billing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlusUiState())

    fun onPeriodSelected(selected: BillingPeriod) {
        if (period.value != selected) analytics.logEvent(AnalyticsEvent.PlusPeriodSelected(selected.name.lowercase()))
        period.value = selected
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
