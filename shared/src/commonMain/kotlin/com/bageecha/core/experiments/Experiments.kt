package com.bageecha.core.experiments

/**
 * Every experiment the app knows. Empty until the first real test: add an [Experiment] here, read it
 * with [ExperimentAssignments.variant] where the UI branches, then start the test in the Firebase
 * console (docs/firebase-features.md). Remove it once a variant wins and ship that variant as plain code.
 */
object Experiments {
    val all: List<Experiment> = emptyList()

    /** Each experiment's control value, keyed by its Remote Config parameter, for Remote Config defaults. */
    fun defaults(experiments: List<Experiment> = all): Map<String, String> =
        experiments.associate { it.key to it.control }
}
