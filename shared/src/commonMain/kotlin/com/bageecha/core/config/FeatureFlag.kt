package com.bageecha.core.config

/**
 * Switches that can be changed remotely (Firebase Remote Config). [key] is the Remote Config
 * parameter name; [defaultValue] applies offline, on first launch and in builds without Firebase.
 */
enum class FeatureFlag(val key: String, val defaultValue: Boolean) {
    /** Off stops the in-app rating prompt. */
    ReviewPromptEnabled(key = "review_prompt_enabled", defaultValue = true),
    ;

    companion object {
        /** Every flag's default, keyed by its Remote Config name. */
        fun defaults(): Map<String, Boolean> = entries.associate { it.key to it.defaultValue }
    }
}
