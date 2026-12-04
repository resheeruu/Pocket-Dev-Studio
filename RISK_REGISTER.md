# RISK REGISTER — Pocket Dev Studio

Score = likelihood (1–5) × impact (1–5). Review when a milestone closes.
"Owner" is a role, not a named person.

| ID | Risk | L | I | Score | Mitigation / state | Owner |
|----|------|---|---|-------|--------------------|-------|
| R-01 | Agent command escapes the safety judge and damages the workspace | 3 | 4 | 12 | Hardened judge + 500-input parser fuzz; checkpoint before apply; destructive patterns BLOCK. Residual: regex policy, not a shell parser. | Safety |
| R-02 | Plan parser accepts a malformed plan that executes the wrong file change | 2 | 4 | 8 | `AiPlan.problems` + quarantine; size caps; NUL rejection. Residual: `END_CONTENT` sentinel limit. | AI |
| R-03 | Secrets leak through logs, errors, or plaintext storage | 2 | 5 | 10 | Keystore-encrypted prefs for AI/Git credentials; no secret logging found. Residual: SSH key is plain PEM (BUG-001). | Security |
| R-04 | Data loss on a SAF write (delete-before-rename window) | 2 | 5 | 10 | `.bak` backup plus pre-apply checkpoint; restore path exists. Residual: crash exactly between delete and rename (BUG-006). | Workspace |
| R-05 | Release built with debug keys or unsigned by accident | 2 | 4 | 8 | Signing config only activates with env vars; CI uploads release only when secrets exist. Release path never exercised. | Release |
| R-06 | Users trust stub screens as working features | 4 | 3 | 12 | Code/3D say unavailable; Godot/Export disabled with text; docs mark stubs. Residual: old `PHASE_SUMMARY.md` still claims 14/14 (BUG-008). | Docs |
| R-07 | App is claimed to work on devices that were never tested | 4 | 3 | 12 | `DEVICE_COMPATIBILITY_MATRIX.md` lists "not run"; `PROJECT_STATUS.md` says the same. | Docs |
| R-08 | Termux integration fails on a user's device despite passing static checks | 3 | 3 | 9 | Termux doctor performs a real `echo` round trip and explains each failure. Residual: doctor cannot fix `allow-external-apps` for the user. | Runtime |
| R-09 | CI cache or dependency drift breaks the build with no local fallback | 3 | 3 | 9 | CI clears Gradle caches before building. Residual: no Gradle wrapper, so local reproduction is impossible here. | Build |
| R-10 | Large JGit operations block the UI or exhaust memory on entry hardware | 3 | 3 | 9 | JGit runs off the main thread in `GitService`; no measurement taken. Residual: untested on entry-tier devices. | Git |
| R-11 | Credential encryption fails after a keystore reset (factory reset, restore to new device) | 2 | 3 | 6 | Reads fail closed and return null; user re-enters credentials. No silent plaintext fallback. | Security |
| R-12 | Android kills the app during a long agent command | 3 | 3 | 9 | Command timeout is 15 minutes; no foreground service is used. Residual: background execution is not guaranteed. | Runtime |
| R-13 | Plugin system arrives without a permission sandbox | 2 | 4 | 8 | Plugin system is interfaces only; no loader exists, so no plugin can run. Do not ship a loader before permissions, signing, rollback. | Platform |
| R-14 | AI provider cost or outage surprises the user | 3 | 2 | 6 | BYO endpoint and key; usage shown when the provider returns it. No default paid provider. | AI |
| R-15 | Documentation drifts from code again | 4 | 2 | 8 | `docs/facts.md` is dated and sourced; re-verify monthly; status vocabulary is fixed. | Docs |

## Review rule

A risk with score >= 12 blocks a release until either the score drops or the
residual is explicitly accepted in `PROJECT_STATUS.md`.
