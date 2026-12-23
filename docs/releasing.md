# Releasing Bageecha

Releases run from the release dashboard at https://shyakdas.github.io/releases/, or from
**Actions > Deploy to Google Play > Run workflow** on `main`. Both start
[`.github/workflows/deploy.yml`](../.github/workflows/deploy.yml), which calls the shared release
workflow in `shyakdas/shyakdas.github.io`. Only people on that repo's `.github/deployers.txt` can
run it.

Uploads to Google Play are off for now: Play takes an app's first upload only in Play Console, so the
pipeline builds and tags the release and you upload the bundle by hand.

## The two steps

| Track | What it does |
| --- | --- |
| `release-cut` | Makes `release/X.Y` from `main`, sets the Android and iOS version, drafts the "What's new" text and opens the release PR into `main`. Nothing is built or tagged. |
| `release-build` | Does the same (or reuses `release/X.Y` for a patch like X.Y.1), builds the signed release bundle, checks its package, version and signing key, tags `vX.Y.Z` and writes a GitHub Release. The bundle and its R8 mapping are kept for 90 days as the run's **release-bundle-X.Y.Z** artifact. |

Leave the version blank for the next minor version. The first release needs one, like `1.0.0`,
because there is no tag yet. The versionCode comes from the version: 1.2.3 becomes 10203.

## Upload by hand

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

## Turning on Google Play uploads later

1. Add a `PLAY_SERVICE_ACCOUNT_JSON` secret with a service account that has release rights for
   Bageecha in Play Console.
2. Create the `production` environment with shyakdas as required reviewer.
3. Uncomment `closed-testing` and `production` in `deploy.yml`, and remove `"playUpload": false`
   from Bageecha in the dashboard's `releases/seed.json`.
