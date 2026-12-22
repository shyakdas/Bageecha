<!-- Copyright (c) 2026 shyakdas -->

# Contributing to Bageecha

Thanks for taking the time to contribute. Bageecha is a Kotlin Multiplatform app for Android and iOS;
most code, including the Compose UI, lives in the `shared` module. Read [README.md](README.md),
[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) and [SECURITY.md](SECURITY.md) first.

## Where to start

- Issues labelled [good first issue](https://github.com/shyakdas/bageecha/labels/good%20first%20issue)
  are small and self-contained
- Questions and ideas go to [Discussions](https://github.com/shyakdas/bageecha/discussions)
- Security problems go through the private form in [SECURITY.md](SECURITY.md), never a public issue

## Setup

1. Fork and clone the repository
2. Open it in Android Studio (JDK 21; it downloads Android SDK 37.1 on first sync)
3. Run `./gradlew :androidApp:assembleDebug`
4. For iOS, open `iosApp/iosApp.xcodeproj` in Xcode 26 or later and run on a simulator

## Before you open a pull request

- `make lint` and `make test` pass
- UI change: run `make record-snapshots` and commit the updated PNGs
- New text goes in `shared/src/commonMain/composeResources/values/strings.xml`
- No secrets, keys or Firebase config files in the change

## Pull requests

- Title in Conventional Commits form with a lowercase subject, e.g. `feat(garden): add bed sorting`
- A description of what changed and why (at least 20 characters)
- Target `main`; keep each PR to one change
- `main` is protected: every change lands through a pull request whose required checks pass
- On your first pull request, the maintainer approves the CI run before it starts. Runs for pull
  requests from forks get no repository secrets, so the build uses placeholder Firebase config
