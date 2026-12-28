# Releasing Bageecha

Releases run from the release dashboard at https://shyakdas.github.io/releases/, or from
**Actions > Deploy to Google Play > Run workflow** on `main`. Both start
[`.github/workflows/deploy.yml`](../.github/workflows/deploy.yml), which calls the shared release
workflow in `shyakdas/shyakdas.github.io`. Only people on that repo's `.github/deployers.txt` can
run it.

Bageecha 1.0.0 was the first upload, done by hand in Play Console. From then on the pipeline uploads
to Google Play itself, like Picmorrow and MoneyTrack.

## The steps

| Track | What it does |
| --- | --- |
| `release-cut` | Makes `release/X.Y` from `main`, sets the Android and iOS version, drafts the "What's new" text and opens the release PR into `main`. Nothing is built or tagged. |
| `closed-testing` | Does the same (or reuses `release/X.Y` for a patch like X.Y.1), builds the signed release bundle with the next free versionCode on Play, checks its package, version and signing key, uploads it with its R8 mapping and "What's new" text to the closed testing track (`alpha`), tags `vX.Y.Z` and writes a GitHub Release. |
| `production` | Waits for shyakdas to approve it in the `production` environment, then promotes the build that is in closed testing now to production. Nothing is rebuilt, so production gets exactly what testers had. |
| `release-build` | Builds and tags like `closed-testing` but uploads nothing: the bundle and mapping are kept for 90 days as the run's **release-bundle-X.Y.Z** artifact, for an upload by hand. The versionCode comes from the version (1.2.3 becomes 10203). |

`release-cut`, `closed-testing` and `release-build` first run [Regression](#regression) on the
release branch and wait for it. If it fails, nothing is built, uploaded or tagged: fix it on the
branch and run Deploy again with the same version. A commit that already passed is not tested again.

Leave the version blank for the next minor version, or give one, like `1.0.1` for a patch.
Production needs Play's production access for the app first (12 testers opted in for 14 days);
until then the `production` run fails at the Play step.

## Regression

[`.github/workflows/regression.yml`](../.github/workflows/regression.yml) tests the build that goes to
Google Play, not the debug build. Bageecha 1.0.0 crashed at start only after R8 had shrunk it, which
the debug-build Maestro job could not see.

It builds the `regression` build type: the `release` build type copied whole (R8 minify and resource
shrinking with the same rules, the code in `src/release`, not debuggable), signed with the debug key
so an emulator can install it without the upload key. It is never uploaded. On an emulator it checks:

1. **App start**: the app opens and is still on screen 20 seconds later, with no crash.
2. **Background work**: WorkManager starts, opens its database and runs a job (what crashed 1.0.0).
3. **Maestro journeys**: every flow in `.maestro/` (the signed-in one needs `FIREBASE_CONFIG`,
   `E2E_TEST_PHONE` and `E2E_TEST_CODE`).
4. **No crashes**: nothing of the app in the crash log for the whole run.

It also runs the shared unit tests. The **Regression report** job passes only when all of that
passed; Deploy waits for that job by name. The run's **regression-results** artifact has the logcat,
the Maestro report and the R8 mapping to read an obfuscated stack trace.

Besides Deploy, it runs on pull requests that change the build files, R8 rules, dependency versions or
the journeys, and from **Actions > Regression > Run workflow**. Locally:
`./gradlew :androidApp:assembleRegression -Pe2eTesting=true`, install
`androidApp/build/outputs/apk/regression/androidApp-regression.apk`, then `maestro test .maestro`.

## Upload by hand

Only when the Play upload can't be used:

1. Run `release-build` with the version.
2. Open the run, download **release-bundle-X.Y.Z** and unzip it. The `.aab` is in
   `bundle/release/`, the mapping in `mapping/release/`.
3. In Play Console, create the release on the track you want and upload the `.aab`. Then add
   `mapping.txt` to that version in App bundle explorer, so Play's crash reports are readable.
4. Merge the release PR into `main` when you are happy with the release.

After the first upload, add the SHA-256 of Play's app signing key (Play Console, App integrity page) to the Firebase Android app and to App Check's Play Integrity provider, so sign-in and
the AI work in installs from Play.

## Secrets

Repository secrets (Settings > Secrets and variables > Actions):

| Secret | What it holds |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | The upload keystore, base64 encoded |
| `RELEASE_KEYSTORE_PASSWORD` | The keystore's password |
| `RELEASE_KEY_ALIAS` | The key's alias, `bageecha` |
| `RELEASE_KEY_PASSWORD` | The key's password |
| `FIREBASE_CONFIG` | `androidApp/google-services.json`, base64 encoded. The release build stops if it is missing, so a store build never ships with the placeholder config |
| `PLAY_SERVICE_ACCOUNT_JSON` | The Google Play service account key (the whole JSON file). The same key Picmorrow and MoneyTrack use; the account needs release rights for Bageecha in Play Console |

The same signing secrets also sign the bundle that `main` builds in **Build - Release AAB**.

Encode a file without line breaks and set it from a terminal with the GitHub CLI:

```sh
base64 < ~/keys/bageecha-upload.jks | tr -d '\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo shyakdas/Bageecha
base64 < androidApp/google-services.json | tr -d '\n' | gh secret set FIREBASE_CONFIG --repo shyakdas/Bageecha
gh secret set RELEASE_KEYSTORE_PASSWORD --repo shyakdas/Bageecha
gh secret set RELEASE_KEY_ALIAS --repo shyakdas/Bageecha --body bageecha
gh secret set RELEASE_KEY_PASSWORD --repo shyakdas/Bageecha
```

`gh secret set` without `--body` asks for the value, so passwords stay out of your shell history.

The run also needs **Settings > Actions > General > Allow GitHub Actions to create and approve pull
requests** for the release PR, and the `play-app` topic on the repo for the dashboard to find it.

## Google Play access

1. In Play Console, open **Users and permissions**, find the service account that Picmorrow and
   MoneyTrack use, and give it access to Bageecha with **Release to testing tracks**, **Release
   apps to production** and **Manage testing tracks**. Skip this if it already has those for all
   apps.
2. Add that service account's JSON key as the `PLAY_SERVICE_ACCOUNT_JSON` secret:
   `gh secret set PLAY_SERVICE_ACCOUNT_JSON --repo shyakdas/Bageecha < play-service-account.json`
3. Create the `production` environment (Settings > Environments) with shyakdas as required
   reviewer. The `production` run checks for it before it starts.
