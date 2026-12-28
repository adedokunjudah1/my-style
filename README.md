# My Style

Turn any image (person, animal, landscape, building, object or drawing) into art.

Personal Android app with a dark gallery theme and gold accent. No login, no ads, no analytics.

## What is in this repo

| Path | What it is |
|------|------------|
| `app/` | Android app (Kotlin, Jetpack Compose) |
| `worker/` | Cloudflare Worker backend (Workers AI: FLUX.2 Klein 9B / 4B) |
| `.github/workflows/build-release.yml` | Builds the signed release APK and creates a GitHub Release |
| `tools/make_icons.py` | Builds launcher icon and splash images from `assets-src/icon-raw.jpg` |

## Features

- **Image input**: Gallery, Camera, and Android Share (`SEND` intent for `image/*`). JPG, PNG, WebP.
  Images are resized to max 1024 px and saved as JPEG quality 85 before upload. If the model rejects
  the image, the app retries at 512 px.
- **36 art styles** in two sections: *Best Results* and *Experimental - Subject May Change More*.
- **Favorites**: long-press a style card to pin or unpin it. Favorites show at the top with a star.
- **Recent Styles**: the last 5 used styles, hidden when empty.
- **Strength**: Subtle / Normal / Strong.
- **Custom Prompt** (collapsed): overrides the selected style when filled.
- **Advanced** (collapsed): Subject Type Auto / Person / Animal / Landscape / Object-Building / Drawing.
- **Prompt logic**: `COMMON + SUBJECT_PRESERVE + STYLE_PROMPT + STRENGTH`.
- **Background queue**: WorkManager + foreground service. Jobs run one by one in order and keep
  running when you leave the app. Ongoing notification "My Style is painting... Rococo" with a
  Cancel action. Done: "Your Rococo image is ready". Failed: "Generation failed, tap to retry".
- **Retry**: if Klein 9B fails, the queue offers "Retry with Klein 4B Fast".
- **Result view**: large image, Regenerate, Save to Gallery, Share, Compare slider with the
  original, Try Another Style (keeps the image), Favorite, Delete.
- **History**: local gallery of original + result pairs. Works offline.
- **Settings**: AI usage today (used / 10,000 neurons, next recycle time), Model (Klein 4B Fast / Klein 9B Best),
  Output (Keep Aspect Ratio / Square), Notifications (On / Off).

## Build secrets

The app has no hardcoded server address. These GitHub Actions secrets are needed:

| Secret | Used for |
|--------|----------|
| `WORKER_URL` | Worker endpoint baked into `BuildConfig.WORKER_URL` |
| `APP_HEADER` | Hidden request header value baked into `BuildConfig.APP_HEADER` |
| `KEYSTORE_BASE64` | Release keystore (base64 of the `.jks` file) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

If the keystore secrets are missing, the workflow generates a new keystore. It stores the new
values as repository secrets when `REPO_SECRETS_TOKEN` (a token with repository secrets write
access) is set. Keystores and passwords are never committed.

## Release build

Run **Build Release APK** from the GitHub Actions tab (or push to `main`):

1. Builds with `./gradlew assembleRelease` on `ubuntu-latest`, JDK 17, with Gradle cache.
2. The APK is a single universal APK with no CPU-specific native libraries, so it runs on old
   and new Android phones (Android 8.0+).
3. Verifies the signature with `apksigner`.
4. Uploads the artifact `my-style-release-apk`.
5. On manual runs, creates a GitHub Release with the APK attached.

## Worker backend

See `worker/README.md`. It uses only Workers AI models
`@cf/black-forest-labs/flux-2-klein-4b` (default, fast) and `@cf/black-forest-labs/flux-2-klein-9b`
(best quality), checks the hidden header, rate limits per IP, serves live neuron usage at
`GET /usage`, and returns clear errors for quota (with the next reset time), timeout, model
errors and invalid images.
