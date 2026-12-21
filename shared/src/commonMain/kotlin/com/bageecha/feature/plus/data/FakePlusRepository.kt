package com.bageecha.feature.plus.data

import com.bageecha.feature.plus.domain.BillingPeriod
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.plus.domain.PlusStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakePlusRepository(
    initial: PlusStatus = PlusStatus(checksUsed = SAMPLE_CHECKS_USED),
) : PlusRepository {
    private val state = MutableStateFlow(initial)
    override val status: StateFlow<PlusStatus> = state.asStateFlow()

    override suspend fun subscribe(period: BillingPeriod) {
        state.update { it.copy(isSubscribed = true) }
    }

    private companion object {
        const val SAMPLE_CHECKS_USED = 7
    }
}
