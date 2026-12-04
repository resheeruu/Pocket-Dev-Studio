# Troubleshooting

## What it is

Symptom → cause → fix, focused on failures that actually occur in this build.

## Why it exists

The most common failures are Termux grants and endpoint formatting. Everything
else is either a known placeholder or a storage-permission problem.

## Prerequisites

None; use it when something fails.

---

### Terminal and commands

**"Termux is not installed."**
Install Termux 0.109+ from F-Droid. The Play Store build is too old.

**Round trip times out in the doctor.**
Either Termux was stopped, or `allow-external-apps` is not true. Run:

```sh
echo "allow-external-apps = true" >> ~/.termux/termux.properties
```

Stop Termux completely, reopen it, and run the doctor again.

**"RUN_COMMAND permission" fails.**
Android Settings → Apps → Pocket Dev Studio → Special access → Additional
permissions. Grant the Termux permission.

**A command fails immediately with a permission error.**
The permission was granted to the wrong app or to another user profile. Grants
are per app and per Android user.

**A long command stops at 15 minutes.**
That is the timeout. Split the work or run it in Terminal Studio, which has no
such cap.

**Terminal output disappears after switching apps.**
Android killed the app process. Tabs reopen as fresh shells; scrollback is
gone. This is documented behaviour.

---

### AI Command Center

**HTTP error from the endpoint.**
Check the base URL. It must not include `/chat/completions`; the app appends
it. Check the model name and the key.

**"Plan rejected: ..."**
The parser refused the reply. The message names the first problem: blank line
in a block, unknown marker, duplicate or undeclared path, nested block, or
missing `END_CONTENT`. Rephrase the task so the model returns a cleaner plan.

**Approve & run does nothing.**
The plan's commands may all be BLOCK. Read the reason next to each.

**"Checkpoint failed; no files were written."**
The app could not back up an existing file. Nothing changed. Check that the
folder still grants write access (the folder picker permission can be revoked
in Android Settings).

**A file was changed but I want the old one.**
Look for `<name>.bak` next to it, or use Git.

---

### Git

**Push rejected (non-fast-forward).**
Pull first, resolve conflicts, then push.

**GitHub token rejected.**
Create a fine-grained token with repo contents read/write for that repository.

**"No remote configured."**
Save a remote name and HTTPS URL first.

**Repository feels slow.**
JGit runs in-process; large histories on entry-tier hardware are slow. No
measurement exists yet.

---

### Files and projects

**Project disappeared.**
Uninstalling the app removes the project list; the files in the folder remain.
Re-add the folder with **+**.

**"No projects yet."**
Tap **+** and pick a folder.

**A folder cannot be written.**
Persistent URI permission may have been revoked. Remove and re-add the folder.

---

### Build and CI

**CI fails after deleting a file.**
The workflow clears Gradle caches first. If it still fails on a stale KSP
error, re-run the job; if it persists, inspect the committed source.

**No APK artifact.**
Check the workflow step names: `app-debug` and, with secrets, `app-release`.

**Install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.**
The existing app is signed differently. Uninstall it first; app-private data
will be lost.

---

## If none of this matches

Collect: device model, Android version, app version from Settings, the exact
error text, and whether the Termux doctor passes. Open an issue with those
facts. A report without them usually cannot be reproduced.

## Related

`FAQ.md`, `KNOWN_LIMITATIONS.md`, `INSTALLATION_GUIDE.md`.
