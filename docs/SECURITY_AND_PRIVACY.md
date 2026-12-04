# Security and privacy

## What it is

Where data lives, what leaves the phone, how credentials are protected, and
what is still weak.

## Why it exists

The app reads source code and can run commands. A vague privacy statement would
be worse than none.

## Prerequisites

None. Read it before configuring an API key or a Git token.

## Data at rest

| Data | Storage | Protection |
|------|---------|------------|
| AI base URL, API key, model | `EncryptedPrefs` | AES-GCM key in the Android Keystore; `enc:v1:` prefix; legacy plaintext re-encrypted on read; failure returns null, never plaintext |
| Git username and token | `EncryptedPrefs` | Same |
| Project list | Room database | App sandbox |
| Workspace files | The folder you picked via SAF | Android's document permissions |
| Terminal tab list | `filesDir/terminal-sessions.txt` | App sandbox; ids and titles only |
| Generated SSH private key | `filesDir/ssh/id_rsa` | **Plain PEM, app sandbox only (known weakness)** |
| App logs | Logcat | No secrets are deliberately logged; review before sharing logs |

The app sandbox is enforced by Android: another normal app cannot read these
files. A rooted device or a debug build with `run-as` can.

## Data in transit

| Destination | When | What is sent |
|-------------|------|--------------|
| Your AI endpoint | You submit a task | Prompt, role, and the task text; the model may see file content you ask it to change |
| Your Git remote | You push or pull | Git objects and credentials over HTTPS |
| `api.github.com` | **Check GitHub account** | Your token |
| Any URL you enter | **API requests** | The request you composed |
| Loopback `127.0.0.1` | **Server** preview | Static files, local only |

There is no analytics, crash reporting, ads, or default backend.

## Secrets rules in the app

- The permission judge blocks reading `.env*`, `.git-credentials`, `.ssh/`, and
  `id_rsa`-style files through agent commands.
- Secrets are not injected into prompts by the app. Do not type them into a
  task.
- Encrypted preference writes fail closed: if encryption fails, nothing is
  stored rather than a plaintext fallback.

## Known weaknesses

1. **SSH private key is plain PEM** inside the app sandbox (BUG-001). Anyone
   who can read app-private files can take the key. Treat generated keys as
   low-value and rotate them.
2. **The judge is a pattern matcher.** Novel shell constructions can reach
   approval. Approval is the real control.
3. **Backups.** `allowBackup="true"` means Android may back up app data.
   Keystore-encrypted values may not restore on another device; expect to
   re-enter credentials.
4. **Rooted devices** defeat the Keystore protections and the sandbox.
5. **No certificate pinning** for AI or Git endpoints; the platform TLS trust
   store applies.

## Permissions

| Permission | Why |
|------------|-----|
| `com.termux.permission.RUN_COMMAND` | Send commands to Termux |
| `INTERNET` | AI endpoint, Git remotes, API requests, GitHub check |

The app does not request contacts, location, camera, microphone, SMS, or broad
storage access.

## Privacy checklist before sharing

- Remove API keys and tokens from screenshots.
- Do not paste full terminal output that may contain environment variables.
- Do not upload `.bak` files without checking their contents.

## Reporting a security issue

Do not open a public issue with a working exploit. Report it privately to the
repository owner with the affected version, the steps, and the impact. Rotate
any credential that was exposed.

## Related

`AI_AGENT_SAFETY.md`, `RISK_REGISTER.md`, `DECISIONS.md` (D-010, D-016).
