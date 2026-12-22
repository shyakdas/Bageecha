package com.bageecha

import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Debug builds made with `-Pe2eTesting=true` (the Maestro end-to-end job) skip the phone check that
 * Firebase runs before texting a code (Play Integrity or reCAPTCHA), so an emulator can sign in with a
 * Firebase test phone number. Test numbers never get a real text; real numbers still need the check.
 */
internal fun installE2eTesting() {
    if (BuildConfig.E2E_TESTING && BuildConfig.FIREBASE_CONFIGURED) {
        Firebase.auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)
    }
}
