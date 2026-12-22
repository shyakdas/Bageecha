package com.bageecha.feature.appupdate.domain

import com.bageecha.core.config.FeatureFlags

/**
 * Decides whether this build is too old to use. Raise `min_supported_version_code_android` (or
 * `_ios`) in Remote Config above a broken build's version code and that build shows a blocking
 * "Update Bageecha" screen on its next launch. The default, 0, never blocks.
 */
class CheckForceUpdateUseCase(
    private val featureFlags: FeatureFlags,
    private val installedApp: InstalledAppInfo,
) {
    /** The update this build needs, or null when it is still supported. */
    operator fun invoke(): RequiredUpdate? {
        val minimum = featureFlags.number(installedApp.minSupportedVersionCode)
        if (installedApp.versionCode >= minimum) return null
        val storeUrl = featureFlags.text(installedApp.storeUrl).trim()
        return RequiredUpdate(storeUrl = storeUrl.takeIf { it.isNotEmpty() })
    }
}

/** This build must be updated. [storeUrl] is null when there is no store page to open yet. */
data class RequiredUpdate(val storeUrl: String?)
