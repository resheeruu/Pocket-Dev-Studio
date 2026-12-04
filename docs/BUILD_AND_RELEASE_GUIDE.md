# Build and release guide

## What it is

How this repository is built, tested, and signed, and which parts are proven.

## Why it exists

There is no local Android SDK on the development machine. CI is the build.
This guide keeps that fact explicit so nobody claims a local build happened.

## Prerequisites

For CI: none on your machine. For a local build: JDK 17, Android SDK with
platform 34, and Gradle 8.7 (there is no wrapper in the repo).

## CI

`.github/workflows/android-ci.yml`:

1. Checkout.
2. Clear the Gradle caches.
3. JDK 17 (Temurin).
4. Gradle 8.7 via `gradle/actions/setup-gradle`.
5. `gradle --no-daemon build`.
6. Upload `app/build/outputs/apk/debug/app-debug.apk` as `app-debug`.

The build runs on push and pull request to `main`. Watch it with:

```sh
gh run list
gh run watch
```

## Signed release path

The Gradle file creates a release signing config only when
`PDS_KEYSTORE_PATH` is set:

```kotlin
val keystorePath = System.getenv("PDS_KEYSTORE_PATH")
signingConfigs {
    if (!keystorePath.isNullOrBlank()) {
        create("release") {
            storeFile = file(keystorePath)
            storePassword = System.getenv("PDS_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("PDS_KEY_ALIAS")
            keyPassword = System.getenv("PDS_KEY_PASSWORD")
        }
    }
}
```

CI adds a release job step only when the repository has these secrets:

| Secret | Meaning |
|--------|---------|
| `PDS_KEYSTORE_BASE64` | Base64 of the `.jks` file |
| `PDS_KEYSTORE_PASSWORD` | Keystore password |
| `PDS_KEY_ALIAS` | Key alias |
| `PDS_KEY_PASSWORD` | Key password |

The workflow decodes the keystore into `$RUNNER_TEMP`, exports
`PDS_KEYSTORE_PATH`, runs `assembleRelease`, and uploads `app-release.apk`.
Without the secrets, forks and pull requests still build debug, and no key is
ever committed.

### Creating the keystore (on your machine, never in the repo)

```sh
keytool -genkeypair -v -keystore release.jks -alias pocketdev \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks > release.jks.b64
```

Add the four values as GitHub repository secrets. Delete local copies when
done, or keep them in a password manager.

## Versioning

`versionCode` 2, `versionName` "1.0.0". Bump both for every shipped build. The
Settings screen reads the installed package version, so it cannot drift from
Gradle again.

## Test

```sh
gradle test
```

Unit tests are JVM tests under `app/src/test`. There is no `androidTest` source
set yet. CI runs the full `build`, which compiles and runs the JVM tests.

## Common errors

| Symptom | Cause | Fix |
|---------|-------|-----|
| CI fails on a deleted file | Stale Gradle/KSP cache | The workflow clears caches before building; re-run if it persists |
| `gradle: command not found` locally | No wrapper in the repo | Use CI, or install Gradle 8.7 |
| Unsigned release APK | Secrets absent | Expected outside the release repository |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Different signing key | Uninstall, or sign with the same key |
| Build fails on SDK 34 | Local SDK missing platform 34 | Install it, or use CI |

## Permissions, network, cost

CI minutes are free for public repositories within GitHub's limits. Release
signing costs nothing but is irreversible if the key leaks: rotate the key and
ship a new app identity only as a last resort.

## Limitations

- The signed release path is configured but has never been exercised; no
  secrets exist in this workspace.
- No Play Store upload, no auto-update.
- No Gradle wrapper, so a local build needs a matching Gradle install.

## Related

`INSTALLATION_GUIDE.md`, `CHANGELOG.md`, `PROJECT_STATUS.md`.
