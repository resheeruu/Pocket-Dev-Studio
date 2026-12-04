# AI agent safety

## What it is

The contract between you and the agent: what it may run, what it may change,
what it must ask first, and what the safety layer does not catch.

## Why it exists

An agent with a shell is the highest-risk feature in the app. This page is the
honest description of the guard rails, including their limits.

## Prerequisites

Read this before approving your first plan.

## The three verdicts

Every proposed command is classified before it reaches a shell.

| Verdict | Meaning | What happens |
|---------|---------|--------------|
| AUTO | Read-only and syntactically simple | Runs without a tap |
| APPROVE | Consequential, or contains shell syntax | Waits for **Approve & run** |
| BLOCK | Destructive or out of scope | Never runs, even on approve |

File changes are separate: CREATE and MODIFY need approval; DELETE is
unsupported and blocked. Absolute paths, `..`, and backslashes are blocked.

## What the judge checks

- **Blocked patterns:** `rm -r`/`rm -rf`, `sudo`, `mkfs`, `dd if=`, fork bombs,
  `curl | sh` style pipes, `git push --force`, `chmod -R 777`, shutdown/reboot,
  writing to `/etc`, `/system`, `/vendor`, `/boot`, `/data`, `crontab -r`,
  `history -c`, private keys (`id_rsa`, `.ssh/`), `.env*`, `.git-credentials`.
- **Scope:** `../` traversal and absolute system paths are blocked.
- **Shell syntax:** any `; & | < >`, backtick, newline, or `$(` forces
  APPROVE. Such syntax can hide a second command from a leading-token check.
- **Flag traps:** `find -exec`, `sort -o`, `date -s`, `rg --pre`, and
  `git --output` are never AUTO.
- **`git branch`:** AUTO only when every flag is in the read-only allowlist
  (`-a`, `-r`, `-v`, `--list`, `--contains`, ...). `-d`, `-D`, `-m`, `-M`, `-f`
  need approval.

## What the judge does not catch

- It is a pattern matcher, not a shell parser. A novel construction could pass
  as APPROVE. That is why approval is per plan, not per command forever.
- An approved command can still do something you did not intend. Read the
  command, not just the reason line.
- Network commands are not sandboxed. `curl` to a URL you approve can send
  whatever the command sends.
- A model can be wrong, confidently. Approval is your control, not the
  model's honesty.

## Checkpoint and recovery

Before the first file write in an approved batch, the app copies every
existing target to its `.bak` sibling. If any copy fails, the batch aborts:

```
Checkpoint failed; no files were written
```

The previous content is in `<name>.bak` next to the file. Git, if initialised,
is a second recovery path.

## The rules the app enforces for itself

- No agent approves its own action; approval is a UI action by you.
- No "remember my choice" for destructive work.
- Secrets are not included in prompts by the app; do not paste them into a task.
- A plan with parser problems is never executable.

## Approval checklist

Before tapping **Approve & run**:

1. Read every `COMMAND:` line, not the reason text alone.
2. Check every `FILE:` path is inside the project.
3. For MODIFY, confirm the new content does not drop existing work.
4. If anything looks wider than the task, reject and rephrase.

## Known weaknesses

- Shell metacharacter detection is deliberately conservative; it will ask for
  approval on harmless pipes. That is the intended trade.
- Plan content cannot contain a bare `END_CONTENT` line.
- The judge corpus is unit-tested but has not been exercised on a physical
  device in this cycle.

## Related

`AI_ASSISTANT_GUIDE.md`, `SECURITY_AND_PRIVACY.md`, `RISK_REGISTER.md`.
