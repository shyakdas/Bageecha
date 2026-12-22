package com.bageecha.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bageecha.core.crash.CrashReporter
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Debug builds only: checks that Crashlytics reports reach the Firebase console. Only adb can send
 * these (the DUMP permission belongs to the shell):
 * - `adb shell am broadcast -a com.bageecha.debug.TEST_CRASH -p io.github.shyakdas.bageecha` crashes
 *   the app on purpose; open the app again so the report is uploaded.
 * - `adb shell am broadcast -a com.bageecha.debug.TEST_NON_FATAL -p io.github.shyakdas.bageecha`
 *   records a non-fatal error through the app's own crash reporter, the path every caught error takes.
 */
class TestCrashReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val crashReporter: CrashReporter by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_CRASH -> throw TestCrashException()

            ACTION_NON_FATAL -> {
                crashReporter.log("debug: test non-fatal requested")
                crashReporter.recordNonFatal(TestNonFatalException())
            }
        }
    }

    companion object {
        const val ACTION_CRASH = "com.bageecha.debug.TEST_CRASH"
        const val ACTION_NON_FATAL = "com.bageecha.debug.TEST_NON_FATAL"
    }
}

/** The exception behind a test crash, so it is easy to find and ignore in Crashlytics. */
class TestCrashException : RuntimeException("Test crash from a Bageecha debug build")

/** The error behind a test non-fatal report, so it is easy to find and ignore in Crashlytics. */
class TestNonFatalException : RuntimeException("Test non-fatal error from a Bageecha debug build")
