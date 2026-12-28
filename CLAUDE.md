# Bageecha: guide for Claude

Bageecha is a plant care app for home gardeners: today's list (water / check / feed), a photo health
check, a voice plant helper, reminders, beds and Bageecha Plus. Kotlin Multiplatform for **Android and
iOS**: `:shared` holds domain, data, ViewModels and the Compose Multiplatform UI; `:androidApp` and
`iosApp/` are thin shells. Data is **real**: Firebase Auth and Cloud Firestore,
offline first (Firestore's phone copy plus a background sync job). Console steps: `firebase/README.md`.

## Build and verify

JDK 21, Gradle 9.9.3 wrapper, AGP 9.5.3, Kotlin 2.5.0, Compose Multiplatform 1.13.0.
compileSdk 37.1, targetSdk 36, minSdk 26, iOS 16+. Package `com.bageecha`, app id `io.github.shyakdas.bageecha`.

| Goal | Command |
| --- | --- |
| Debug APK | `./gradlew :androidApp:assembleDebug` |
| Lint | `make lint` = `./gradlew ktlintCheck detekt :androidApp:lintDebug` |
| Unit tests | `./gradlew :shared:testAndroidHostTest` |
| Snapshots | `./gradlew :androidApp:verifyPaparazziDebug` / `recordPaparazziDebug` |
| Release build to test (R8, debug key) | `./gradlew :androidApp:assembleRegression -Pe2eTesting=true` |
| iOS (macOS) | `make ios` |

ktlint: `intellij_idea` style with trailing commas (`.editorconfig`); `./gradlew ktlintFormat` fixes most.
Detekt: `config/detekt/detekt.yml` (MagicNumber on, LongMethod 60, LongParameterList ignored for
`@Composable`). UI files with many dp values use `@file:Suppress("MagicNumber")`; tokens live in
`ui/theme/Dimens.kt` and `Color.kt`.

## Conventions

- Feature layout: `feature/<x>/domain` (interfaces, models, no Compose), `data` (Firestore repositories),
  `presentation/XxxViewModel.kt` + `screen/XxxRoute.kt` (gets the ViewModel with `koinViewModel()`) +
  `screen/XxxScreen.kt` (stateless: state in, lambdas out) + `components/`.
- State: `MutableStateFlow` + `asStateFlow()` or `combine(...).stateIn(WhileSubscribed(5_000))`.
  One-shot events through a `Channel`.
- commonMain uses no `android.*` / `java.*`: `kotlin.time.Clock`, kotlinx-datetime, `Res.*` resources,
  expect/actual for platform APIs (see `ui/motion/ReduceMotion`).
- All user-facing text in `shared/src/commonMain/composeResources/values/strings.xml`. No `\'` escapes.
- Every AI answer shows `AiBadge` with where it ran. Animations go through `ui/motion` and respect
  `LocalReduceMotion`.
- Navigation: `@Serializable` routes in `navigation/AppDestination.kt`; tabs switch with `openTab`.
- First-run tips (`feature/tips`): a button a tip points at gets `.coachTarget(TipId.X, onClick)`;
  `TipOverlay` at the app root draws the spotlight. Steps and when they count as done live in `TipGuide`.
- The repo is **public**: no API keys, `google-services.json`, `GoogleService-Info.plist` or keystores.
- Commits and PR titles: Conventional Commits with a lowercase subject (`feat(today): add x`); PR body of
  at least 20 characters. Branch prefixes `feat/ fix/ chore/ docs/ test/ refactor/`.

## Data layer

- Repositories (`FirestoreGardenRepository`, `FirestorePlantPhotoRepository`, `FirestoreReminderRepository`,
  `FirestorePlusRepository`, `StoredSettingsRepository`) live in commonMain and talk to `core/data/DocumentStore`, documents as
  JSON with times in epoch milliseconds. Paths are in `core/data/OwnerPaths`; rules in `firebase/`.
- Platform pieces come from `androidPlatformModule` (Firebase Android SDK, WorkManager `SyncWorker`)
  and `iosPlatformModule(auth, firestore, photos, speech)`, which wraps the Swift bridges in
  `iosApp/iosApp/FirebaseBridges.swift` (Firebase iOS SDK by SwiftPM, `BackgroundSync` with BGTaskScheduler),
  `PlantPhotoBridge.swift` (camera, Gemini) and `SpeechBridge.swift` (Apple's Speech framework).
- Photos come from Bageecha's own camera, never the phone's camera app: `ui/photo/rememberTakePhoto`
  opens it (Android: CameraX in a full-screen dialog drawing the shared `CameraScreen`; iOS:
  `iosApp/iosApp/PlantCameraViewController.swift` with AVFoundation). Both offer "Pick from gallery"
  and shrink the photo to a 768px JPEG (`PhotoSize`; one Gemini image tile).
- A plant's own photo (`PlantPhoto`) is a ~320px JPEG kept base64 in its own document,
  `users/{uid}/plantPhotos/{plantId}` (`jpeg`, `updatedAt`), never in the plant's document, so the garden
  flow (every plant, on every change) stays small; no Firebase Storage on the Spark plan. `PhotoShrinker`
  (bound per platform) makes it; `PlantPhotoRepository` observes, sets or removes it, and
  `deletePlantWithHistory` deletes it with the plant. Domain models carry no photo bytes (`Bed.coverPlantId`
  is just an id). Draw a plant in lists and cards with `ui/components/PlantPicture(kind, plantId, ...)`: it
  gets the photo from `LocalPlantPhotos` (`ui/photo/PlantPhotos`, one document per tile, decoded off the
  main thread, LRU of 50 bitmaps; set in `BageechaApp`) and falls back to `PlantArt`. The local is null in
  previews and screenshot tests, so they draw `PlantArt`. The plant page gets its photo from its ViewModel.
- Screens show loading skeletons, empty panels and `LoadFailedPanel` from `ui/components/States.kt`;
  ViewModels load through `core/presentation/Load` + `Retry`.
- No fake data in the app. Tests use `InMemoryDocumentStore` and `TestAuthRepository` from
  `commonTest/testing`; screenshot fixtures stay in `androidApp/src/test`.
- AI is Gemini through Firebase AI Logic: `PlantIdentifier` (Add plant), `PlantHealthChecker` (Scan) and
  `PlantChat` (Talk), with prompts in commonMain (`PlantIdPrompt`, `HealthCheckPrompt`, `PlantChatPrompt`)
  and the app language passed in. `GeminiModels` retries a busy model, then the other one (the photo health
  check starts on the lite one, `PHOTO_CHECK`); the main model thinks at LOW (`usesLowThinking`). Failures
  are sorted by `AiProblem`, and debug builds show the cause on the health check (`LocalShowDebugDetails`). `PlantChat.replyStream` streams the answer so far; photo checks wait
  with `ui/components/AiWaiting`. Each call's time goes to the "Bageecha AI" log (Logcat / NSLog). Tests use
  `FakeHealthChecker` / `FakeChat`. The mic uses the phone's speech to text (`ui/speech`: RecognizerIntent
  on Android, the Speech framework on iOS).
- Add plant never waits for the AI ("save now, name later"): Save tapped while Gemini still looks (or with no
  name, with a photo) cancels the guess, saves at once as "New plant N" (`add_placeholder_name`) or the typed
  name, with the photo and `naming = "pending"` (`"care"` when the owner typed a name: only kind and care
  get filled), and hands the 768px photo to `PlantNamingQueue.nameLater` (`feature/identify/data`, started
  from Koin), which names waiting plants with `PlantIdentifier` two at a time, paced, offline-aware, and
  sets `naming = "failed"` when it can't. `PlantEditor` does the writes and the plant page's Rename (which
  also ends the waiting); garden and bed pages show `NamingBanner`.
- Reminders notify through `ReminderNotifier` (started from the Koin graph), which hands every reminder that
  is on, with its text in the app language, to the platform `ReminderScheduler`: Android AlarmManager +
  receivers in `platform/reminders` (re-set after reboot, update and time zone change), iOS repeating
  `UNCalendarNotificationTrigger`s. Next-time math is `ReminderTimes`; the permission is `ui/notifications`: Today asks once per app run
  while notifications are off (`AskNotificationsOnToday`) and shows `NotificationsOffNote` until they're on.
- Weather's place comes from the phone's rough location (`DeviceLocation`, bound per platform; iOS uses
  `iosApp/iosApp/CoreLocationBridge.swift`) or a town picked by name; `LocationAskRule` limits re-asks.

## Firebase app quality features

- Analytics, Crashlytics, Performance, Remote Config, force/soft update, in-app review, announcement
  banner, push (topic `updates`), A/B tests and privacy switches: one list with files and console steps
  in `docs/firebase-features.md`. Same design and names as Picmorrow's.
- Log through `AnalyticsTracker` (injected, `NoOpAnalyticsTracker` default in ViewModels); add new events
  to `core/analytics/AnalyticsEvent.kt` and the table in the doc. Never put plant names, notes, photos,
  chat text or phone numbers in an event, trace or crash log.
- Platform telemetry: Android `androidApp/.../di/AppModule.kt` (no-ops when `BuildConfig.FIREBASE_CONFIGURED`
  is false), iOS `FirebaseSetup.swift` passes `IosFirebaseTelemetry` (or nil) to `BageechaIos.start`.
- E2E: `.maestro/` flows, `.github/workflows/maestro.yml` (debug build); `regression.yml` runs them on
  the R8-shrunk `regression` build type and Deploy waits for its "Regression report" (see
  `docs/releasing.md`); `firebase-qa.yml` for App Distribution and Test Lab.
