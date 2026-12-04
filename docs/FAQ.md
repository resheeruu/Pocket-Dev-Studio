# FAQ

**Is this a finished product?**
No. Terminal, Git, the AI loop, the database viewer, the server, and Settings
are implemented. Code editing, 3D, Godot, Workstation, Export, and plugins are
placeholders. See `PROJECT_STATUS.md`.

**Does it run on my phone?**
It declares Android 8.0+ and is built for phone screens. No device run is
recorded in this cycle, so that is a compile-time claim, not a tested one.

**Do I need Termux?**
For Terminal Studio, no. For commands sent through `RUN_COMMAND` (Run command
and AI execution), yes: Termux 0.109+ from F-Droid, with
`allow-external-apps=true` and the RUN_COMMAND permission.

**Why does the AI need my own endpoint?**
The app ships no model and no default server. You choose an OpenAI-compatible
endpoint and pay that provider. Nothing is sent anywhere else.

**Is my API key safe?**
It is encrypted with an AES-GCM key held in the Android Keystore and stored
with an `enc:v1:` prefix. It is not protected from a rooted device or from you
pasting it into a task.

**Can the AI delete my files?**
DELETE file changes are blocked in v1. Commands that delete are BLOCK, and
every other command needs approval. The judge is a pattern matcher, not a
proof; read the command before approving.

**Does the AI remember previous tasks?**
No. Each task builds a plan from the current request; there is no long-term
memory.

**Can it push to GitHub automatically?**
No. Push is a separate confirmed action in Git Center, outside the agent plan.

**Will my terminal keep running when I leave the app?**
While the app process lives, yes. After Android kills it, tabs reopen as fresh
shells; processes and scrollback are lost.

**Why is the Code Studio screen empty?**
The engine exists but is not wired to the screen. It says so.

**Where do exported files go?**
Nowhere: export is disabled in this build.

**Can I install plugins?**
No. Only interfaces exist.

**Does it work on a tablet?**
It runs, but the layout is phone-shaped. Adaptive layouts are planned for M2.

**Is there telemetry?**
No. The only network calls are your AI endpoint, your Git remote, the GitHub
token check, and API requests you start.

**Can I use it offline?**
Terminal, Git (local operations), database viewer, server, and Settings work
offline. AI and remote Git do not.

**How do I get updates?**
There is no auto-update. Download the latest CI artifact or release APK and
install it over the old one with the same signing key.

**Why does the version say 1.0.0 when the README says Phase 6?**
The version is now set in Gradle and read at runtime. The Phase numbering is
historical and does not describe completion. Trust `FEATURE_REGISTRY.md`.

**Is my data backed up?**
Android backup is enabled in the manifest (`allowBackup="true"`), but encrypted
credentials may not restore across devices because the Keystore key does not
move. Re-enter credentials after a restore.

**Can I contribute without an Android SDK?**
Yes: CI builds and tests every push. Keep changes small, run what you can, and
cite evidence in the PR.

## Related

`KNOWN_LIMITATIONS.md`, `TROUBLESHOOTING.md`, `PROJECT_STATUS.md`.
