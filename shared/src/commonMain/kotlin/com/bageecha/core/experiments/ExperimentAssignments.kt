package com.bageecha.core.experiments

import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.config.FeatureFlags

/**
 * Tells which variant of an [Experiment] this install is in, and logs `experiment_exposure` the first
 * time each experiment is read in a launch, so reports count only people who actually saw a variant.
 * Read it where the UI branches, not up front.
 */
class ExperimentAssignments(
    private val featureFlags: FeatureFlags,
    private val analytics: AnalyticsTracker,
) {
    private val exposed = mutableSetOf<String>()

    fun variant(experiment: Experiment): String {
        val value = featureFlags.experimentValue(experiment).trim()
        val variant = value.takeIf { it in experiment.variants } ?: experiment.control
        if (exposed.add(experiment.key)) {
            analytics.logEvent(AnalyticsEvent.ExperimentExposure(experiment = experiment.key, variant = variant))
        }
        return variant
    }
}
