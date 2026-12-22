package com.bageecha.core.crash

/** Ignores every report. Used in tests, previews and builds without Firebase. */
object NoOpCrashReporter : CrashReporter {
    override fun log(message: String) = Unit

    override fun recordNonFatal(throwable: Throwable) = Unit

    override fun setCustomKey(key: String, value: String) = Unit

    override fun setCollectionEnabled(enabled: Boolean) = Unit
}
