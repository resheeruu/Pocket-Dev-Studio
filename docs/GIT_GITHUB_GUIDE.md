# Git and GitHub guide

## What it is

Git Center, built on JGit running in the app process against the workspace
folder.

## Why it exists

Phone edits need version history more than desktop edits, because undo and
recovery are harder on a small screen.

## Prerequisites

- A project folder added to the dashboard.
- For push: an HTTPS remote and a GitHub token with repo access.
- Network access for clone/push/pull only.

## Setup

Open a project card → clock icon → **Git**.

If the folder is not a repository, tap **Initialize repository**.

### Remote and credentials

- **Remote name** and **Remote URL (https)** → **Save remote**.
- **Username** and **Token / password** → stored encrypted with the Android
  Keystore.
- **Check GitHub account** calls the GitHub API and shows "Signed in as
  &lt;login&gt; (token accepted)" or an error.

Use a fine-grained token limited to the one repository and the minimum scopes
you need. Revoke it when done.

## Usage

| Task | Control |
|------|---------|
| See changed files | **Working tree** list |
| See staged files | **Staged** list |
| Stage everything | **Stage all** |
| Unstage everything | **Unstage all** |
| Commit | Enter a message, tap **Commit** |
| History | The commit list (empty shows "No commits yet.") |
| Create a branch | **New branch** name → **Create** |
| Pull | **Pull** |
| Push | **Push.** → confirmation dialog → **Push** |
| GitHub identity | **Check GitHub account** |

### Example flow

1. Edit or generate a file.
2. **Stage all**.
3. Commit message: `docs: add notes`.
4. **Commit**.
5. **Push.** and confirm.

## What push does and does not do

- Push is a separate, confirmed action. It is not part of the agent plan.
- The agent's judge blocks `git push --force`.
- Nothing is pushed until you confirm the dialog.

## Common errors

| Symptom | Cause | Fix |
|---------|-------|-----|
| "No remote configured." | No remote saved | Fill the remote fields and save |
| Auth failure on push | Token expired or lacks scope | Create a new fine-grained token |
| "Nothing to commit" | Working tree clean | Confirm in the Working tree list |
| Merge conflicts | Pull or checkout changed the tree | Resolve in Terminal Studio, then stage |
| Push rejected (non-fast-forward) | Remote moved ahead | Pull first, resolve, then push |

## Permissions, network, cost

- Reads/writes only the project folder.
- Network only for remotes and the GitHub identity check.
- Free; GitHub may rate-limit API calls.

## Limitations

- JGit, not the Git CLI: some hooks and exotic options behave differently.
- No interactive rebase UI.
- Large repositories can be slow on entry-tier hardware; no measurement yet.
- SSH remotes are not configured through this screen; HTTPS with a token is
  the supported path. An SSH key can be generated under `ssh/` but the private
  key is currently stored as plain PEM (see `SECURITY_AND_PRIVACY.md`).

## Related

`TERMINAL_GUIDE.md`, `SECURITY_AND_PRIVACY.md`, `TROUBLESHOOTING.md`.
