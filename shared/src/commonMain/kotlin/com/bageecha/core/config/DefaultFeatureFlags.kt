package com.bageecha.core.config

/** Always returns each setting's default. Used in tests and builds without Firebase. */
object DefaultFeatureFlags : FeatureFlags {
    override fun isEnabled(flag: FeatureFlag): Boolean = flag.defaultValue

    override fun number(setting: RemoteNumber): Long = setting.defaultValue

    override fun text(setting: RemoteText): String = setting.defaultValue

    override suspend fun refresh() = Unit
}
