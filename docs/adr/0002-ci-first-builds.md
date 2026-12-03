# ADR 0002: CI-first builds (no local Android toolchain)

**Status:** Accepted
**Date:** 2026-12-03

## Context

The dev machine has Java 8 only — no JDK 17, no Android SDK, no Gradle.
Roadmap Phase 1 task 4 requires choosing local build or CI based on the
environment.

## Decision

GitHub Actions is the build gate. `setup-gradle` installs Gradle 8.7 on
the runner; `setup-java` provides Temurin 17. Every push to `main` runs
`gradle build` (compile + unit tests + lint) and uploads the debug APK
as a workflow artifact.

## Consequences

- No ~500 MB SDK install on the dev machine.
- Feedback loop is per-push instead of per-save.
- Gradle wrapper is not committed yet (shortcut: add when a local
  Gradle toolchain exists; CI pins the version explicitly until then).
- Device install (roadmap Phase 1 exit criterion) still requires a
  physical device path — adb sideload of the CI artifact, or a local
  toolchain later.
