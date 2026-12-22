# Bageecha

Bageecha (बग़ीचा, "garden") helps home gardeners look after a lot of plants: one list a day of what to
water, check and feed, a health check from one photo, and reminders that follow each plant. It speaks
11 Indian languages, and every AI answer says where it ran.

It is a **Kotlin Multiplatform** app for **Android and iOS** with a shared **Compose Multiplatform** UI.

> **Status: real data, early build.** Sign-in (Google and phone) and the garden (beds, plants, care
> history, reminders) run on Firebase, and work offline: changes are saved on the phone and sync when
> the network is back, even after the app is closed. Plant photos come from Bageecha's own camera, and
> the photo health check, plant naming and the plant helper run on Gemini. Reminder notifications,
> the on-phone AI and Play billing are next; their screens say so for now.

## Google Play

<p align="center">
  <img src="docs/store/feature-graphic.png" alt="Bageecha: your garden, one list a day" width="720">
</p>

### Promo video

[![Watch the Bageecha promo video on YouTube](docs/store/promo-video-thumbnail.jpg)](https://youtu.be/dxcEE5jdzZA)

A 30-second tour of Bageecha: [watch it on YouTube](https://youtu.be/dxcEE5jdzZA).

### Store screenshots

| | | | |
| :---: | :---: | :---: | :---: |
| <img src="docs/store/01-one-list-a-day.png" alt="Your garden, one list a day" width="200"> | <img src="docs/store/02-health-check.png" alt="A health check from one photo" width="200"> | <img src="docs/store/03-ask-the-plant-helper.png" alt="Ask the plant helper in 11 Indian languages" width="200"> | <img src="docs/store/04-add-with-a-photo.png" alt="Add a plant with a photo" width="200"> |
| Your garden, one list a day | A health check from one photo | Ask the plant helper in 11 Indian languages | Add a plant with a photo |
| <img src="docs/store/05-every-plant.png" alt="Every bed, every plant" width="200"> | <img src="docs/store/06-reminders.png" alt="Reminders that follow each plant" width="200"> | <img src="docs/store/07-easy-to-read.png" alt="Big text, light or dark" width="200"> | <img src="docs/store/08-your-language.png" alt="Start in your language" width="200"> |
| Every bed, every plant | Reminders that follow each plant | Big text, light or dark | Start in your language |

The store art in [`docs/store`](docs/store) is built from the app's own screens, rendered by Paparazzi
at full size, alongside the Play Store [app icon](docs/store/app-icon.png). The photos in the Scan and
Add a plant screens are painted samples, not real photos.

## Screens

| | | |
| --- | --- | --- |
| Welcome (language picker) | Sign in (Google, phone) | Enter the code |
| Today (rings, water / check / feed) | Scan (health, identify, sticker) | Plant page (care plan, history) |
| Talk to the plant helper (voice) | Reminders (week strip, add sheet) | My garden (beds, search, filter) |
| Add a plant (photo, AI name guess) | Settings (text size, 11 languages) | Bageecha Plus |

Every AI answer carries an AI badge that says where it ran. Text follows the phone's font size, and
Settings adds a Small / Default / Large / Largest size on top. Animations are switched off when the
phone asks for reduced motion.

## Run it

**Android** (JDK 21, Android Studio with SDK 37.1):

```bash
./gradlew :androidApp:assembleDebug        # or open the project in Android Studio and run androidApp
```

No Android Studio? Every pull request builds a debug APK: open the PR's **Build - Debug APK** run and
download **bageecha-debug-apk**.

**iOS** (macOS with Xcode 26): open `iosApp/iosApp.xcodeproj` and run on a simulator. The Xcode build
calls Gradle to build the shared framework first. To run on a phone, set `TEAM_ID` in
`iosApp/Configuration/Config.xcconfig` (don't commit it).

Sign-in needs the Firebase steps in [`firebase/README.md`](firebase/README.md). A new account starts
with an empty garden.

### Firebase

One Firebase Android app and one Firebase iOS app, both `io.github.shyakdas.bageecha`, serve debug
and release builds (they share the id, so a debug install replaces a release install). Analytics
and Crashlytics are wired up on both.

- Put your `google-services.json` at `androidApp/google-services.json`. It is git-ignored; never commit it.
- CI reads it from the `FIREBASE_CONFIG` secret: `base64 -i androidApp/google-services.json | pbcopy`
  on a Mac, then paste it under Settings, Secrets and variables, Actions.
- iOS: put your `GoogleService-Info.plist` at `iosApp/Firebase/GoogleService-Info.plist` (also
  git-ignored). The Xcode build copies it into the app; without it the app runs without Firebase.
- Without either, the build writes a placeholder config and turns Analytics and Crashlytics off, so
  forks, fresh clones and pull-request checks build and send nothing.

## Checks

| Goal | Command |
| --- | --- |
| Lint + static analysis | `make lint` (ktlint, Detekt, Android lint with warnings as errors) |
| Unit tests | `make test` (ViewModel and data tests in `shared/src/commonTest`) |
| Screen snapshots | `make snapshots` / `make record-snapshots` (Paparazzi, one still per screen) |
| iOS | `make ios` (shared tests on the iOS simulator + simulator app build, macOS only) |

CI runs on every pull request: lint, unit tests, snapshots, an emulator sign-in journey, iOS tests
and build, CodeQL, Gitleaks and PR title rules. Each PR also gets a debug APK; `main` gets a release
bundle (signed when the signing secrets are set). Dependabot proposes weekly updates.

## Project layout

```
shared/src/commonMain/kotlin/com/bageecha/
  BageechaApp.kt          app root: theme, text size, reduced motion, navigation, bottom bar
  navigation/             type-safe routes (AppDestination), NavHost, bottom-bar tabs
  di/                     Koin modules: Firestore repositories behind domain interfaces, one ViewModel per screen
  ui/theme, ui/components, ui/motion
  feature/<name>/         domain (interfaces + models), data (Firestore), presentation (ViewModel, screen, components)
shared/src/commonMain/composeResources/   strings, plant drawings, Plus Jakarta Sans
androidApp/               Android shell (Application, MainActivity, icons), Paparazzi + UI tests
iosApp/                   Xcode project (SwiftUI host for the shared UI)
```

## What comes next

Real reminders (AlarmManager / UNUserNotificationCenter), plant photos (CameraX / AVFoundation and
Firebase Storage), on-device Gemma and the Plus cloud check through a Cloud Function, Google Play
Billing, Facebook sign-in, translations for the 10 other languages, and store release workflows.
Keys and Firebase config files stay out of this public repo and come from CI secrets.

## Licence

Code: MIT, see [LICENSE](LICENSE). Plus Jakarta Sans font: SIL Open Font License, see
[licenses/PlusJakartaSans-OFL.txt](licenses/PlusJakartaSans-OFL.txt).
