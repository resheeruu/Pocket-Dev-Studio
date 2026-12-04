# ADR 0001: Technology stack

**Status:** Accepted
**Date:** 2026-12-03

## Context

The master roadmap (section 3.3) proposes a stack but marks all choices as
"proposed, not verified". Phase 1 requires pinned, compatible versions.

## Decision

Pin the following versions (known-compatible set, Gradle 8.7 line):

| Layer | Choice | Version |
|---|---|---|
| Language | Kotlin | 2.0.20 |
| Build | Android Gradle Plugin | 8.5.2 |
| Build | Gradle | 8.7 |
| UI | Jetpack Compose BOM | 2024.09.00 |
| UI | Material 3 | via BOM |
| Navigation | navigation-compose | 2.8.0 |
| Persistence | Room | 2.6.1 (KSP 2.0.20-1.0.25) |
| JDK | Temurin | 17 |
| minSdk / targetSdk / compileSdk | Android | 26 / 34 / 34 |

## Consequences

- Versions resolve from google() and mavenCentral() with no custom repos.
- Upgrade path: bump catalog in `gradle/libs.versions.toml` only.
- roadmap: Termux integration, editor, LSP, Filament remain unevaluated
  and are decided in their own phases.
