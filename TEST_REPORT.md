# TEST REPORT — Pocket Dev Studio

**Report date:** 2026-12-04
**Cycle:** M0 audit + M1 fixes
**Environment:** Windows host, no Android SDK, no Gradle wrapper, no
physical device attached. CI (GitHub Actions, Ubuntu, JDK 17, Gradle 8.7) is
the only build/test signal available in this cycle.

## Honest summary

| Signal | Result | Evidence |
|--------|--------|----------|
| CI build at baseline `04ce039` | PASS | GitHub Actions run `47225913355`; debug APK `app-debug.apk`, 18,328,994 bytes |
| CI build of the M1 changes | **Not run yet** | Changes are uncommitted at report time |
| Local Gradle build | Not possible | `gradlew.bat` absent; no Android SDK |
| Local JVM unit tests | **Not executed** | Same reason |
| Instrumented (`androidTest`) tests | None exist | No `app/src/androidTest` source set |
| Device run | **Not performed** | No device attached; emulator install unconfirmed |
| Release signing | **Not exercised** | Keystore secrets absent here |

Do not read any "PASS" below as a device result. It is either a CI result or a
static check.

## Test inventory (counted, not executed)

| Set | Files | `@Test` methods |
|-----|-------|-----------------|
| Baseline `04ce039` | 27 | 153 |
| After M1 edits | 29 | 174 |

Counts come from `Select-String -Pattern '@Test'` across `app/src/test`. A count
is not a result.

## Tests added in M1

| Area | File | What it proves |
|------|------|----------------|
| Judge | `ai/PermissionGatewayTest.kt` | Shell metacharacters never AUTO; mutating flags (`find -exec`, `sort -o`, `git branch -D`) are not AUTO; read-only flag variants stay AUTO; secret paths BLOCK |
| Parser | `ai/PlanFormatTest.kt` | Size caps, NUL rejection, duplicate/undeclared/nested/unterminated problems, 500 seeded random inputs do not crash |
| Session | `ai/TaskSessionTest.kt` | Checkpoint runs before the first write; a failed checkpoint writes zero files; a plan with problems is quarantined before approval |
| Workspace | `workspace/LocalFileStoreTest.kt` | Checkpoint creates `.bak`; checkpoint on a missing file succeeds |
| Terminal | `terminal/TerminalSessionStoreTest.kt` | Round trip, unicode/tabs/newlines, bad header, dangling current id, empty state |
| Terminal | `terminal/SessionTabsTest.kt` | Restore keeps ids and `nextId` ahead; limit respected |

## Commands actually run in this cycle

Only repository inspection commands ran, for example:

```
git log --oneline -5
git status --short
Get-ChildItem -Recurse app/src/main -Filter *.kt
Select-String -Path (Get-ChildItem -Recurse app/src/test -Filter *.kt).FullName -Pattern '@Test'
```

No `gradle` invocation is recorded in this cycle.

## Exit criteria for M1 (not met yet)

1. A CI run on the M1 commit is green (compile + all JVM tests).
2. The CI debug APK installs on the POCO X7 Pro.
3. On device: Termux doctor passes; a >30 s command completes; terminal tabs
   return after force-stop as fresh shells; credentials are unreadable in a
   prefs dump; a failed checkpoint writes nothing.
4. Each item above is pasted into this file with the date and the device build.

## Target acceptance

- Local checks: NOT RUN (no toolchain).
- Staging/release environment: NOT PERFORMED.
- Device: NOT PERFORMED.
- Next permitted step: push the M1 commit, watch the CI run, then install the
  artifact on a real phone and fill in the device rows.
