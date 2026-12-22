<p align="center">
  <img src="docs/store/feature-graphic.png" alt="Bageecha: your garden, one list a day" width="100%">
</p>

<p align="center">
  <b>Your garden, one list a day.</b><br>
  Bageecha (बग़ीचा, "garden") tells you what to water, check and feed today, and looks at a sick plant from one photo.
</p>

<p align="center">
  <a href="https://github.com/shyakdas/Bageecha/actions/workflows/build-apk.yml"><img alt="Debug APK build" src="https://github.com/shyakdas/Bageecha/actions/workflows/build-apk.yml/badge.svg"></a>
  <a href="https://github.com/shyakdas/Bageecha/actions/workflows/pr-quality-checks.yml"><img alt="PR checks" src="https://github.com/shyakdas/Bageecha/actions/workflows/pr-quality-checks.yml/badge.svg"></a>
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/license-MIT-blue"></a>
</p>

<p align="center">
  <img alt="Kotlin Multiplatform" src="https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
  <img alt="Compose Multiplatform" src="https://img.shields.io/badge/Compose-Multiplatform-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
  <img alt="iOS 16+" src="https://img.shields.io/badge/iOS-16%2B-555555?style=flat-square&logo=apple&logoColor=white">
  <img alt="11 languages" src="https://img.shields.io/badge/Languages-11-1F6B45?style=flat-square">
</p>

<p align="center">
  <a href="#a-morning-with-bageecha">How it works</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="#where-your-data-goes">Your data</a> ·
  <a href="#run-it">Run it</a> ·
  <a href="#how-it-is-built">How it is built</a> ·
  <a href="#roadmap">Roadmap</a>
</p>

> [!NOTE]
> Bageecha is an early build and has no store release yet. Sign-in, the garden, reminders and the AI checks are real. Bageecha Plus can't be bought yet, so nothing is charged.

## A morning with Bageecha

<table>
<tr>
<td width="50%"><a href="https://youtu.be/dxcEE5jdzZA"><img src="docs/store/promo-video-thumbnail.jpg" alt="Watch the 30-second Bageecha video on YouTube"></a></td>
<td valign="top">

1. **Open Today.** See which plants need water, a check or food.
2. **Do the round.** Tick each plant as you go. It works with no signal.
3. **Spots on a leaf?** Take a photo to see what may be wrong and what to do.
4. **Still not sure?** Ask the plant helper, by typing or speaking.

[▶ Watch the 30-second video](https://youtu.be/dxcEE5jdzZA)

</td>
</tr>
</table>

## Screenshots

<table>
<tr>
<td width="33%"><img src="docs/store/01-one-list-a-day.png" alt="Your garden, one list a day"></td>
<td width="33%"><img src="docs/store/02-health-check.png" alt="A health check from one photo"></td>
<td width="33%"><img src="docs/store/04-add-with-a-photo.png" alt="Add a plant with a photo"></td>
</tr>
<tr>
<td width="33%"><img src="docs/store/05-every-plant.png" alt="Every bed, every plant"></td>
<td width="33%"><img src="docs/store/06-reminders.png" alt="Reminders that follow each plant"></td>
<td width="33%"><img src="docs/store/08-your-language.png" alt="Start in your language"></td>
</tr>
</table>

Built from the app's own screens. The plant photos in them are painted samples.

## Features

**Look after many plants**
- One list a day, split into water, check and feed
- Beds for your terrace, balcony or front garden, with search and a "needs care" filter
- A page for each plant with its photo, care plan and history
- Reminders as phone notifications, on the days you choose
- Today's weather for your town

**Help when something looks wrong**
- A health check from one photo: what it may be, how sure it is and what to do
- A name and care plan suggested from a photo when you add a plant
- A plant helper you can type or speak to
- An AI badge on every AI answer. AI can be wrong, and the app says so

**Made for everyone at home**
- 11 languages: English, Hindi, Bengali, Marathi, Telugu, Tamil, Gujarati, Urdu, Kannada, Odia and Malayalam
- Four text sizes on top of your phone's own setting, in light or dark
- Animations switch off when your phone asks for reduced motion
- The garden works offline and syncs when you are back online. AI checks need the internet

## Where your data goes

| | Where |
| --- | --- |
| Beds, plants, small plant photos, history and reminders | Your phone and your own space in Cloud Firestore. The [rules](firebase/firestore.rules) let only you read or change them |
| Photos for a health check or plant name, and questions to the helper | Gemini, through Firebase AI Logic |
| Rough location, only if you allow it, or the town you pick | [Open-Meteo](https://open-meteo.com) for the forecast. Never saved in Firestore |
| Usage statistics and crash reports | Firebase, with switches in Settings > Privacy. Never plant names, notes, photos or chat text |

## Run it

You need JDK 21 and Android Studio with SDK 37.1. A fresh clone builds without any Firebase files and sends nothing.

```bash
git clone https://github.com/shyakdas/Bageecha.git
cd Bageecha
./gradlew :androidApp:assembleDebug
```

> [!IMPORTANT]
> To sign in and get past the first screens you need your own Firebase project. [firebase/README.md](firebase/README.md) has the steps, and the [development guide](docs/development.md#firebase-files) says where the config files go.

**On iOS** (macOS with Xcode 26): open `iosApp/iosApp.xcodeproj` and run on a simulator. For a real iPhone, set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig` and don't commit it.

**No Android Studio?** Every pull request builds a debug APK. Open its **Build - Debug APK** run and download **bageecha-debug-apk**.

## How it is built

One shared Kotlin module holds the logic and the Compose UI. The Android and iOS apps are thin shells around it.

```mermaid
flowchart TB
    subgraph shared["shared (Kotlin Multiplatform)"]
        UI[Compose screens] --> VM[ViewModels] --> D[Domain interfaces]
        D --> R[Repositories]
        D --> AI[Prompts and AI checks]
        D --> RN[ReminderNotifier]
    end
    R --> FS[("Firestore<br>phone copy + cloud")]
    AI --> G[Gemini]
    RN --> S["AlarmManager on Android<br>UNUserNotificationCenter on iOS"]
```

| Module | What is in it |
| --- | --- |
| `shared` | Screens, ViewModels, domain, repositories, AI prompts and strings, one folder per feature |
| `androidApp` | Android shell, Firebase telemetry, screenshot and UI tests |
| `iosApp` | Xcode project: SwiftUI host and Swift bridges for Firebase, camera, speech and location |
| `firebase` | Firestore rules and console steps |

**Built with** Kotlin 2.5, Compose Multiplatform 1.13, Koin, Firebase, Ktor, CameraX and AVFoundation. **Checked with** ktlint, detekt, Paparazzi, Maestro, CodeQL and Gitleaks.

> [!TIP]
> Worth a look: plant photos live in their own small Firestore documents, so opening a garden of many plants never downloads every picture. The reasons are in [firestore.rules](firebase/firestore.rules).

## Roadmap

- [x] Sign-in with Google or phone, and an offline garden that syncs
- [x] Photo health check, plant naming and plant helper
- [x] Reminder notifications on Android and iOS
- [x] All 11 languages
- [ ] AI checks that run on the phone
- [ ] Bageecha Plus payments through Google Play
- [ ] Store release

## Contributing

Start with [CONTRIBUTING.md](CONTRIBUTING.md), the [development guide](docs/development.md) and the [code of conduct](CODE_OF_CONDUCT.md). Please report security problems as [SECURITY.md](SECURITY.md) describes, and never commit keys or Firebase config files.

## License

Code: [MIT](LICENSE). Plus Jakarta Sans font: [SIL Open Font License](licenses/PlusJakartaSans-OFL.txt).
