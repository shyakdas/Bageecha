# Firebase setup

Bageecha uses one Firebase project (`bageecha-756a2`) with one Android app and one iOS app, both
`io.github.shyakdas.bageecha`. The app uses Firebase Authentication (Google and phone) and Cloud
Firestore. Firestore keeps a copy of the owner's garden on the phone, so the app works offline and
sends saved changes when the network is back (in the background too, after the app is closed).

## One-time console steps

1. **Firestore:** Build, Firestore Database, Create database. Pick a location close to your users
   (for India, `asia-south1` Mumbai). Start in production mode.
2. **Rules:** Firestore, Rules: paste [`firestore.rules`](firestore.rules) and Publish.
3. **Google sign-in:** Build, Authentication, Get started, Sign-in method, Google, Enable, pick the
   support email, Save.
4. **Android fingerprints:** Project settings, your Android app, Add fingerprint: add the SHA-1 and
   SHA-256 of the upload key (`keytool -list -v -keystore ~/keys/bageecha-upload.jks -alias bageecha`)
   and, once the app is on Play, the app signing key from Play Console, Setup, App signing. Add your
   debug key's too (`./gradlew :androidApp:signingReport`). Google and phone sign-in need these.
5. **Phone sign-in:** Sign-in method, Phone, Enable. Phone sign-in needs the Blaze (pay as you go)
   plan. Add a test number under "Phone numbers for testing" to try it without real texts.
6. **Fresh config files:** after steps 3 to 5, download `google-services.json` and
   `GoogleService-Info.plist` again (they now carry the Google client ids), put them in
   `androidApp/` and `iosApp/Firebase/`, and update the `FIREBASE_CONFIG` secret.
7. **iOS phone sign-in:** upload your APNs key under Project settings, Cloud Messaging, Apple app
   configuration. Without it, iOS falls back to a web check before sending the code.

8. **AI (plant naming, photo health check, plant helper):** AI Services, AI Logic, Get started, pick
   the **Gemini Developer API** (no-cost tier). The app asks `gemini-3.8-flash`; the photo health
   check asks `gemini-3.5-flash-lite` first, which answers sooner. Firebase enforces App Check for AI
   Logic, so every build has to prove itself:
   - **Android release:** App Check, Apps, your Android app, register **Play Integrity** (it needs the
     SHA-256 of the Play app signing key).
   - **iOS release:** register **DeviceCheck** with a DeviceCheck key from your Apple developer account.
   - **Android debug, one token for every install:** App Check, Apps, your Android app, Manage debug
     tokens, **Generate token**. Put it in `local.properties` as `appCheckDebugSecret=<token>` (never
     committed), and for App Distribution builds in the repository secret `APP_CHECK_DEBUG_SECRET`.
     Reinstalls then keep working. Without it, each fresh debug install prints a new token on first
     start (Logcat: search `DebugAppCheckProvider`) that has to be added the same way.
   - **iOS debug:** the debug provider prints a token in the Xcode console on first start. To keep
     one token, set the environment variable `FIRAAppCheckDebugToken` to it in the Xcode scheme (Edit
     Scheme, Run, Arguments). Keep every debug token private.
   Until a build is registered, the AI calls fail. Debug builds show the reason under the health
   check's error (for example "App Check refused this copy of the app"), and Logcat has the full
   error under the tag `Bageecha AI`.

9. **App quality features (Analytics, Crashlytics, Performance, Remote Config, push, in-app updates,
   review, announcements, A/B tests, App Distribution, Test Lab, end-to-end tests):** see
   [docs/firebase-features.md](../docs/firebase-features.md) for each feature's console steps.

## Weather

Today's temperature comes from [Open-Meteo](https://open-meteo.com), which needs no account or key.

The place is the phone's rough location when the owner allows it: Android asks for
`ACCESS_COARSE_LOCATION` (network provider, named with `Geocoder`; no Play services), iOS for
"While using the app" with reduced accuracy (`CoreLocationBridge.swift`, named with `CLGeocoder`).
A short note in the app comes first; once the phone won't show its own prompt again, Allow opens
the app's Settings page. If the owner says no, they can still tap the weather line and pick a town
by name, and Today asks again at most twice in any 7 days, never twice on one day, and only while
no place is set. A place from the phone is read again at most once a day; a town picked by hand
stays. The rough coordinates go to Open-Meteo for the forecast and to the phone's own geocoder
(Google's or Apple's) for the town's name; they are kept on the phone, never in Firestore.

## Plus by hand

To give someone Plus (or free access), create `plus/{their uid}` in Firestore with
`plusUntil` (epoch milliseconds), and optionally `checkLimit` and `voiceMinutesLimit`. Their uid is
in Authentication, Users. The app only reads this document; owners can't write it.
