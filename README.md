# Pocket Dev Studio

Local-first, supervised AI coding and creative workstation for Android.
One interface, many integrated tools, one controlled local workspace, and
an AI team that never takes consequential actions without your approval.

- **Plan:** `Xykel_Terminal_Master_Roadmap.md` (master roadmap, 14 gated phases)
- **Status:** Phase 2 — workspace folder pick (SAF), browse/edit screens, atomic writes, path validation, change tracking, backups
- **Target device:** POCO X7 Pro 5G / Android
- **Stack:** Kotlin, Jetpack Compose (Material 3), Room, SAF, Gradle — see `docs/adr/`

## Build

CI is the source of truth (no Android SDK is installed on the dev
machine). Every push to `main` builds and tests on GitHub Actions and
publishes a debug APK artifact:

```sh
gh run list
gh run watch
```

Local build (requires JDK 17 + Android SDK):

```sh
gradle build
```

## Tests

```sh
gradle test
```

Unit tests cover the project repository, dashboard state, path
validation, local file store atomicity/backups, and change tracking.
Phase gates require additional tests per roadmap section 10.

## Repository layout

```
app/                     Android application module
  src/main/java/...      Kotlin sources (data, ui, navigation, workspace)
  src/test/java/...      JVM unit tests
docs/adr/                Architecture decision records
.github/workflows/       CI pipeline
Xykel_Terminal_Master_Roadmap.md   Master plan (source of truth for phases)
```
