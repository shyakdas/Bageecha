# Development guide

Firebase files, checks and project layout. To get the app running, start with the [README](../README.md#run-it).

## Firebase files

One Firebase Android app and one Firebase iOS app, both `io.github.shyakdas.bageecha`, serve debug and release builds. They share the id, so a debug install replaces a release install.

| Platform | Put your file at |
| --- | --- |
| Android | `androidApp/google-services.json` |
| iOS | `iosApp/Firebase/GoogleService-Info.plist` |

- Both files are git-ignored. Never commit them.
- CI reads the Android file from the `FIREBASE_CONFIG` secret: run `base64 -i androidApp/google-services.json | pbcopy` on a Mac, then paste it under Settings, Secrets and variables, Actions.
- Without them, the Android build writes a placeholder and turns Analytics and Crashlytics off, and the iOS app runs without Firebase. Forks, fresh clones and pull request checks build and send nothing.

Console steps for sign-in, Firestore and Gemini are in [firebase/README.md](../firebase/README.md). Analytics, Remote Config, push and the other app quality features are in [firebase-features.md](firebase-features.md).

## Checks

| Goal | Command |
| --- | --- |
| ktlint, detekt, Android lint with warnings as errors | `make lint` |
| Unit tests | `make test` |
| Check screenshots | `make snapshots` |
| Record screenshots after a UI change | `make record-snapshots` |
| Shared tests on the iOS simulator + simulator app build (macOS) | `make ios` |

Every pull request runs lint, unit tests, snapshots, an emulator sign-in journey, iOS tests and build, CodeQL, Gitleaks and the PR title rules, and gets a debug APK. `main` gets a release bundle, signed when the signing secrets are set. Releases (version, tag, signed bundle) run from the release dashboard: see [releasing.md](releasing.md). Dependabot proposes weekly updates.

## Project layout

```text
shared/src/commonMain/kotlin/com/bageecha/
  BageechaApp.kt          app root: theme, text size, reduced motion, navigation, bottom bar
  navigation/             type-safe routes (AppDestination), NavHost, bottom-bar tabs
  di/                     Koin modules
  core/                   documents, analytics, crash reports, Remote Config, privacy
  ui/                     theme, components, motion, photo, speech
  feature/<name>/         domain (interfaces + models), data (Firestore), presentation (ViewModel, screen, components)
shared/src/commonMain/composeResources/   strings in 11 languages, plant drawings, Plus Jakarta Sans
androidApp/               Android shell (Application, MainActivity, icons), Paparazzi + UI tests
iosApp/                   Xcode project (SwiftUI host for the shared UI)
```

## Store art

The pictures in [`store/`](store) are built from the app's own screens, rendered by Paparazzi at full size. The photos in the Scan and Add a plant screens are painted samples.
