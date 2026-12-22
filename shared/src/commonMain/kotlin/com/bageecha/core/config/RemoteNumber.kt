package com.bageecha.core.config

/**
 * Whole-number settings that can be changed remotely (Firebase Remote Config). [key] is the Remote
 * Config parameter name; [defaultValue] applies offline, on first launch and in builds without Firebase.
 */
enum class RemoteNumber(val key: String, val defaultValue: Long) {
    /** Android builds with a lower versionCode must update before they can be used. 0 = no limit. */
    MinSupportedVersionCodeAndroid(key = "min_supported_version_code_android", defaultValue = 0L),

    /** iOS builds with a lower CFBundleVersion must update before they can be used. 0 = no limit. */
    MinSupportedVersionCodeIos(key = "min_supported_version_code_ios", defaultValue = 0L),

    /** iOS builds below this CFBundleVersion are offered an optional update. 0 = never offer. */
    LatestVersionCodeIos(key = "latest_version_code_ios", defaultValue = 0L),

    /** How many care jobs (water, check, feed) must be ticked off before the rating prompt may appear. */
    ReviewPromptMinCareTasks(key = "review_prompt_min_care_tasks", defaultValue = 5L),
    ;

    companion object {
        /** Every setting's default, keyed by its Remote Config name. */
        fun defaults(): Map<String, Long> = entries.associate { it.key to it.defaultValue }
    }
}
