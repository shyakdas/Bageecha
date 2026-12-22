package com.bageecha.core.config

import com.bageecha.core.experiments.Experiment

/**
 * Reads remote settings: [FeatureFlag] switches, [RemoteNumber]s, [RemoteText]s and [Experiment]
 * values. Reads never block: they return the last fetched value or the default.
 */
interface FeatureFlags {
    fun isEnabled(flag: FeatureFlag): Boolean

    fun number(setting: RemoteNumber): Long

    fun text(setting: RemoteText): String

    /** The raw Remote Config value of an [Experiment]'s parameter; its control where there is none. */
    fun experimentValue(experiment: Experiment): String = experiment.control

    /** Fetches new values and applies them. Safe to call offline; failures keep the current values. */
    suspend fun refresh()
}
