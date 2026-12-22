package com.bageecha.core.crash

/**
 * Reports problems the app recovers from to Firebase Crashlytics. Crashes are captured on their own;
 * this is for errors the app catches. Never put plant names, notes, photos or chat text in a report.
 */
interface CrashReporter {
    /** Adds a breadcrumb that is attached to the next crash or non-fatal report. */
    fun log(message: String)

    fun recordNonFatal(throwable: Throwable)

    /**
     * Attaches a key and value to every later crash and non-fatal report, such as the screen that was
     * open. Values are fixed words or versions, never anything the gardener typed.
     */
    fun setCustomKey(key: String, value: String)

    fun setCollectionEnabled(enabled: Boolean)
}
