package com.bageecha.core.crash

/** Crashlytics custom keys the app sets (see [CrashReporter.setCustomKey]). Same names as Picmorrow's. */
object CrashKeys {
    /** The screen that was open, as in its screen_view. */
    const val SCREEN = "screen"

    /** The name of the last analytics event logged. */
    const val LAST_EVENT = "last_event"
    const val VERSION_NAME = "version_name"
    const val VERSION_CODE = "version_code"

    /** `debug` or `release`. */
    const val BUILD_TYPE = "build_type"
}
