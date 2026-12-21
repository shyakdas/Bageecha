package com.bageecha.feature.plus.domain

import kotlinx.coroutines.flow.Flow

enum class BillingPeriod { Monthly, Yearly }

/** Plus status and this month's fair-use count. */
data class PlusStatus(
    val isSubscribed: Boolean = false,
    val freeChecksLeft: Int = FREE_TRIAL_CHECKS,
    val checksUsed: Int = 0,
    val checkLimit: Int = MONTHLY_CHECK_LIMIT,
    val voiceMinutesLimit: Int = MONTHLY_VOICE_MINUTES,
    /** Whether Plus can be bought in this build. Google Play Billing is not wired in yet. */
    val canBuy: Boolean = false,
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

/**
 * The signed-in owner's Plus status. It is read from the owner's `plus/{uid}` document, which only
 * the server (or the developer, by hand in the Firebase console) can write: that is how the free
 * access list works.
 */
interface PlusRepository {
    val status: Flow<PlusStatus>
}
