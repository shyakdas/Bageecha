# Firebase and app quality features

Bageecha has the same Firebase and app quality features as
[Picmorrow](https://github.com/shyakdas/Picmorrow-Photo-Tasks), written once in `:shared` and
wired on Android (`androidApp`) and iOS (`iosApp`). Builds without a real `google-services.json` or
`GoogleService-Info.plist` (forks, fresh clones, CI) get no-op versions of everything here, so they
never call a Firebase project that doesn't exist.

| Feature | Shared code | Android | iOS |
| --- | --- | --- | --- |
| Analytics events + screen views | `core/analytics` (`AnalyticsEvent`, `BreadcrumbAnalyticsTracker`), screen views in `BageechaApp` | `core/firebase/FirebaseAnalyticsTracker` | `FirebaseSetup.swift` |
| Crashlytics (keys, breadcrumbs, non-fatals) | `core/crash` | `FirebaseCrashReporter`, debug `TestCrashReceiver` | `FirebaseSetup.swift`, uncaught Kotlin hook in `BageechaIos` |
| Performance Monitoring | `core/performance`, Gemini traces in `feature/assistant/data/MeasuredAi.kt` | `FirebasePerformanceMonitor` | `FirebaseSetup.swift` |
| Remote Config | `core/config` | `FirebaseFeatureFlags` | `FirebaseRemoteFlagReader` + `IosFeatureFlags` |
| Force update | `feature/appupdate` (`CheckForceUpdateUseCase`, `ForceUpdateScreen`) | `min_supported_version_code_android` | `min_supported_version_code_ios` |
| Soft update banner | `SoftUpdateBanner` | Play in-app updates (`PlayInAppUpdateController`) | Remote Config `latest_version_code_ios` |
| In-app review | `feature/review` (`AskForReviewUseCase`, after care jobs on Today) | Play in-app review | StoreKit |
| Announcement banner | `feature/announcement` | same | same |
| Push messages (FCM) | `feature/pushmessages` (topic, screens a tap may open) | `BageechaMessagingService`, channel "Updates and news" | `PushMessaging.swift` |
| A/B tests | `core/experiments` | Remote Config | Remote Config |
| Privacy switches | `core/privacy`, Settings > Profile > Privacy | | |
| End-to-end tests | `.maestro/` | `.github/workflows/maestro.yml`, `.github/workflows/regression.yml` | |
| App Distribution + Test Lab | | `.github/workflows/firebase-qa.yml` | |

## Console steps

All in the Firebase console for project `bageecha-756a2` unless it says otherwise.

### Analytics, Crashlytics, Performance

1. **Analytics:** on by default with the app. To watch one phone's events live, open Analytics >
   DebugView and run `adb shell setprop debug.firebase.analytics.app io.github.shyakdas.bageecha`
   (Android) or add `-FIRDebugEnabled` to the Xcode scheme's arguments (iOS).
2. **Crashlytics:** Release & Monitor > Crashlytics > Enable. Check it with a debug build:
   `adb shell am broadcast -a com.bageecha.debug.TEST_CRASH -p io.github.shyakdas.bageecha`, then open
   the app again. On iOS, run with the `-BageechaTestCrash` argument, without the debugger.
3. **Performance:** Release & Monitor > Performance > Get started. Custom traces: `ai_plant_identify`,
   `ai_health_check`, `ai_plant_chat` (attribute `result` = `ok`/`failed`, metrics `photo_kb`, `turns`).

### Remote Config

Run & Engage > Remote Config. Add each parameter with its in-app default (the app works the same
before you add them). Publish after each change.

| Parameter | Type | Default | What it does |
| --- | --- | --- | --- |
| `min_supported_version_code_android` | Number | 0 | Android builds below it show "Please update Bageecha" |
| `min_supported_version_code_ios` | Number | 0 | Same for iOS (CFBundleVersion) |
| `latest_version_code_ios` | Number | 0 | iOS builds below it get the "new version" banner |
| `store_url_android` | String | Play listing | Where "Update now" goes on Android |
| `store_url_ios` | String | empty | App Store link; nothing is offered on iOS while empty |
| `review_prompt_enabled` | Boolean | true | Off stops the rating prompt |
| `review_prompt_min_care_tasks` | Number | 5 | Care jobs ticked off before the rating prompt may show |
| `announcement_id` | String | empty | Give each announcement a new id; a closed id stays hidden |
| `announcement_message` | String | empty | The banner text; nothing shows while empty |
| `announcement_level` | String | info | `warning` shows it in the warm warning colours |
| `announcement_link_url` | String | empty | Optional https link for the banner's button |
| `announcement_link_label` | String | empty | Button text; "Learn more" when empty |

To post an announcement: set `announcement_id` (for example `2026-12-sync-slow`) and
`announcement_message`, publish. Debug builds fetch on every launch; release builds every 12 hours.

### Push messages

1. **Android:** nothing to set up; FCM comes with the Firebase app.
2. **iOS:** in Xcode, add the **Push Notifications** capability to the iosApp target (needs your Apple
   team). Then Project settings > Cloud Messaging > Apple app configuration: upload an APNs key (the
   same one phone sign-in uses).
3. **Send one:** Run & Engage > Messaging > New campaign > Firebase Notification messages. Target
   **Topic** `updates`. To open a screen when it's tapped, add a custom data key `open` with one of:
   `today`, `garden`, `reminders`, `settings`, `scan`, `add-plant`, `plus`.

Phones show pushes only after the gardener allows notifications (asked with the first reminder).
Android puts them on their own channel, "Updates and news", which can be switched off alone.

### In-app updates and review

Nothing in the console. Play's in-app updates and review only work for installs from Google Play
(internal testing counts); StoreKit's rating sheet shows in debug builds, never in TestFlight.

### A/B tests

Add an `Experiment` to `core/experiments/Experiments.kt`, read it with `ExperimentAssignments.variant()`
where the UI branches, ship it, then Run & Engage > A/B Testing > Create experiment > Remote Config,
with the experiment's key as the parameter and its variants as values. The goal can be any event
below, such as `care_task_done` or `plant_added`. Remove the experiment once a variant wins.

### App Distribution and Test Lab (`firebase-qa.yml`)

1. Release & Monitor > App Distribution > Get started. Add testers, and a group (for example `family`).
2. Google Cloud console for `bageecha-756a2` > IAM > Service accounts > Create: give it **Firebase
   App Distribution Admin** and **Firebase Test Lab Admin**, then Keys > Add key > JSON.
3. GitHub repo > Settings > Secrets and variables > Actions: secret `FIREBASE_SERVICE_ACCOUNT` (the
   JSON), and optionally the variable `FIREBASE_TESTER_GROUPS` (`family`).

Every merge to main then sends the debug APK to testers and runs Test Lab's Robo crawler on it.

### End-to-end tests (`maestro.yml`)

The signed-out journeys always run. For the signed-in journey (add a plant, water it, Settings):

1. Authentication > Sign-in method > Phone > **Phone numbers for testing**: add a number such as
   `+91 99999 99999` with code `123456`. Test numbers never get a real text.
2. GitHub secrets `E2E_TEST_PHONE` (`9999999999`, without +91) and `E2E_TEST_CODE` (`123456`).

The job builds with `-Pe2eTesting=true`, which in debug and regression builds (never release
builds) skips the phone check Firebase runs before texting a code, so the emulator can sign in with
the test number. It also turns on DebugView for the run, so the journey's events show live in
Analytics > DebugView.

The same journeys also run on the R8-shrunk release build in `regression.yml` (see
[releasing.md](releasing.md#regression)), with the same secrets. That build has Analytics, Crashlytics,
Performance and push sign-up turned off in its manifest, so test runs stay out of the real numbers.

Locally: `./gradlew :androidApp:assembleDebug -Pe2eTesting=true`, install it, then
`maestro test .maestro` (signed-out) or add `-e TEST_PHONE=9999999999 -e TEST_CODE=123456`.

## Analytics events

Screen views: `screen_view` with `screen_name` = the route in kebab case: `welcome`, `sign-in`,
`verify-code`, `today`, `garden`, `reminders`, `settings`, `scan`, `plant-detail`, `bed`, `talk`,
`add-plant`, `plus`, `profile`.

| Event | Params | When |
| --- | --- | --- |
| `welcome_language_picked` | `language` | A language is picked on Welcome |
| `sign_in_started` | `method` (`phone`/`google`) | Send code or Google tapped |
| `sign_in_code_sent` | | Firebase sent the text (also on Resend) |
| `sign_in_completed` | `method` | Signed in |
| `sign_in_failed` | `method`, `reason` | `wrong_code`, `too_many_tries`, `not_set_up`, `cancelled`, `other` |
| `signed_out` | | Signed out |
| `care_tab_selected` | `action` (`water`/`check`/`feed`) | A tab on Today |
| `care_task_done` / `care_task_undone` | `action` | A job ticked or unticked on Today |
| `plant_added` | `kind`, `ai_filled`, `feed_schedule` | Add plant saved |
| `plant_add_failed` | `reason` | Add plant couldn't save |
| `plant_deleted` / `plant_delete_failed` | | Plant page delete |
| `bed_renamed` / `bed_deleted` | | Bed page |
| `plant_identified` | `result` (`plant`/`not_plant`/`failed`) | AI named a photo on Add plant |
| `health_check_finished` | `result` (`healthy`/`needs_care`/`not_plant`/`failed`), `plant_picked` | Scan |
| `plant_question_asked` | `input` (`typed`/`voice`) | A question to the plant helper |
| `plant_chat_answered` | `result` (`answered`/`failed`) | The helper answered or couldn't |
| `reminder_saved` | `type`, `is_new`, `days` | A reminder saved |
| `reminder_deleted` | | |
| `reminder_toggled` | `enabled` | A reminder switched on or off |
| `weather_town_picked` | | A town picked for the weather |
| `theme_changed` | `mode` | Settings |
| `language_changed` | `language` | Settings |
| `text_size_changed` | `size` | Settings |
| `notifications_toggled` | `enabled` | Settings |
| `tips_restarted` | | Settings > Show tips again |
| `sheet_opened` | `sheet` (`language`/`theme`/`reminder`/`town`) | A bottom sheet opened |
| `plus_period_selected` | `period` | Plus |
| `deep_link_opened` | `screen` | A tapped push message opened a screen |
| `force_update_shown` / `force_update_tapped` | | Update required screen |
| `soft_update_shown` / `_accepted` / `_later` / `_restarted` | | New version banner |
| `announcement_shown` / `_link_opened` / `_dismissed` | `announcement_id` | Announcement banner |
| `experiment_exposure` | `experiment`, `variant` | An A/B test's variant was read |
| `review_prompt_requested` | `care_tasks_done` (bucket) | The store's rating sheet was asked for |

The privacy switches themselves are not logged, so switching tracking off sends nothing. Values are
fixed words, never plant names, notes, photos, chat text or phone numbers. Crashlytics gets the custom
keys `screen`, `last_event`, `version_name`, `version_code`, `build_type`, and a breadcrumb per
screen and event (names only).
