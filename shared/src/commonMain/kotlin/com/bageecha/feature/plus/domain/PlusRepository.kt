package com.bageecha.feature.plus.domain

import kotlinx.coroutines.flow.StateFlow

enum class BillingPeriod { Monthly, Yearly }

/** Plus status and this month's fair-use count. Google Play Billing comes with the backend work. */
data class PlusStatus(
    val isSubscribed: Boolean = false,
    val freeChecksLeft: Int = FREE_TRIAL_CHECKS,
    val checksUsed: Int = 0,
    val checkLimit: Int = MONTHLY_CHECK_LIMIT,
    val voiceMinutesLimit: Int = MONTHLY_VOICE_MINUTES,
) {
    companion object {
        const val FREE_TRIAL_CHECKS = 10
        const val MONTHLY_CHECK_LIMIT = 300
        const val MONTHLY_VOICE_MINUTES = 60
    }
}

/** Prices in rupees, GST included, as agreed in the plan. */
object PlusPrices {
    const val MONTHLY_RUPEES = 149
    const val YEARLY_RUPEES = 999
    const val YEARLY_SAVING_PERCENT = 44
}

interface PlusRepository {
    val status: StateFlow<PlusStatus>

    /** Starts Plus. The fake turns it on at once; the real one opens Google Play's purchase sheet. */
    suspend fun subscribe(period: BillingPeriod)
}
