package com.bageecha.core.experiments

/**
 * An A/B test run with Firebase A/B Testing on Remote Config. [key] is the Remote Config parameter
 * the experiment sets; [variants] are the values it may take, the first being the control everyone
 * gets offline, on first launch, outside the experiment, or when Remote Config holds an unknown value.
 */
data class Experiment(val key: String, val variants: List<String>) {
    init {
        require(key.matches(KeyPattern)) { "Experiment key must be lower_snake_case: $key" }
        require(variants.isNotEmpty()) { "Experiment $key needs at least one variant" }
        require(variants.toSet().size == variants.size) { "Experiment $key has duplicate variants" }
    }

    val control: String get() = variants.first()

    private companion object {
        val KeyPattern = Regex("[a-z][a-z0-9_]{0,39}")
    }
}
