# AI assistant guide

## What it is

The AI Command Center: bring your own OpenAI-compatible endpoint, pick a role,
describe a task, and get a line-based plan you approve before anything runs.

## Why it exists

A phone cannot run a large local model comfortably, so the app talks to a
provider you choose. Supervision, not autonomy, is the product: the model
proposes, the judge classifies, you approve, the app executes.

## Prerequisites

- An OpenAI-compatible chat endpoint and an API key.
- Termux installed and the doctor passing, if the plan contains commands.
- A project folder added.

## Setup

1. Open a project card → robot icon → **AI Command Center**.
2. Fill:
   - **Base URL (OpenAI-compatible)** — for example `https://api.openai.com/v1`.
     Do not include `/chat/completions`; the app appends it.
   - **API key** — stored encrypted with the Android Keystore.
   - **Model** — the provider's model name.
3. Choose a **Role**: architect, developer, reviewer, or documenter. Each role
   has a different system prompt; the architect inspects first, the reviewer
   is instructed to reject rather than widen scope.

The key and URL are remembered for that screen's preference file. Values are
encrypted at rest and migrated from old plaintext values on first read.

## Usage

1. Type a task in **Task (natural language)**.
2. Submit. The app builds the plan prompt and calls the endpoint.
3. Read **Plan**. It contains only lines the parser accepted:
   - `SUMMARY:` — one line
   - `COMMAND: <shell> :: <reason>`
   - `FILE: <path> :: CREATE|MODIFY`
   - `BEGIN_CONTENT` / `END_CONTENT` blocks with full file text
4. The permission gateway tags every command AUTO, APPROVE, or BLOCK.
5. **Approve & run** executes the non-BLOCK items in order. **Reject** discards
   the plan.

### Example task

```
Add a README section that explains how to run the tests. Do not touch other files.
```

Expected shape: a `FILE: README.md :: MODIFY` entry and no commands, or one
read-only command first.

## Limits enforced by the app

| Limit | Value |
|-------|-------|
| Commands per plan | 8 (session `maxCommandsPerPlan`) |
| Parser input | 200,000 characters |
| Commands parsed | 100 |
| File changes parsed | 50 |
| Per-file content | 100,000 characters |
| Session token budget | 200,000 |
| Per-command timeout | 15 minutes |

## What the model is told

- Emit only the plan grammar, no markdown fences.
- Use workspace-relative paths with forward slashes.
- Include the full file text for every file entry.
- Prefer read-only inspection before changes.
- Never propose destructive commands; the gateway blocks them.

## Common errors

| Message / symptom | Cause | Fix |
|-------------------|-------|-----|
| Endpoint/HTTP error | Wrong base URL, wrong model, bad key | Check the URL omits `/chat/completions`; re-enter the key |
| "Plan rejected: ..." | The parser found blank lines, unknown markers, duplicate paths, or unterminated content | Ask for a cleaner plan; the message names the first problem |
| Approve does nothing | All commands are BLOCK | Read the reason; rewrite the task |
| "Checkpoint failed; no files were written" | The `.bak` copy could not be made | Check storage access for the folder; nothing was changed |
| Command times out | It exceeded 15 minutes | Split the work, or run it manually in Terminal Studio |

## Permissions, network, cost

- The API key is the only credential; it leaves the phone only to the endpoint
  you configure.
- Code and prompts go to that provider. Nothing is sent anywhere else.
- Cost is the provider's price per token. The app shows token usage when the
  provider returns it.

## Limitations

- One plan at a time per session.
- No streaming; the reply arrives whole.
- No tool calling, no MCP, no plugin tools in this build.
- The plan format cannot express file content containing a line that is exactly
  `END_CONTENT`.

## Related

`AI_AGENT_SAFETY.md`, `SECURITY_AND_PRIVACY.md`, `TERMINAL_GUIDE.md`.
