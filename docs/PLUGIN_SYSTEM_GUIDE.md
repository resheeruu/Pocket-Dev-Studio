# Plugin system guide

## What it is

A planned extension mechanism. In this build, only the Kotlin interfaces exist.

## Why it exists

The roadmap wants third-party tools without growing the core app indefinitely.
That requires a loader, declared permissions, signing, a sandbox, rollback, and
crash isolation before a single plugin can be trusted.

## Current state

- `ui/plugins/PluginApi.kt` defines interfaces.
- There is no loader, no discovery, no manifest parser, no permission
  enforcement, no signing check, no rollback, and no marketplace.
- Nothing in the UI installs or runs a plugin.

Status: **Planned**. Do not expect plugins to work.

## Why the bar is high

A plugin that runs inside the app process can read the app's data and make
network calls. Shipping a loader before permissions and isolation would turn a
convenience feature into a security hole.

Minimum needed before a loader lands:

1. A manifest with declared permissions.
2. Signature verification and a trust policy.
3. Per-plugin permission prompts in plain language.
4. A testing mode that runs a plugin with no data access.
5. Rollback to the previous working version.
6. Crash isolation so one plugin cannot take down the app.

## Prerequisites

None today. There is nothing to install.

## Setup

None. Anything claiming to install a plugin in this build is not part of the
app.

## Usage example

None available. A future example will show a read-only plugin that lists
workspace files, with its manifest and the permission it requests.

## Common errors

| Symptom | Cause |
|---------|-------|
| No plugin list | The feature is not implemented |
| No "install plugin" action | Not implemented |
| A document describes plugins as working | That document is wrong; `FEATURE_REGISTRY.md` is authoritative |

## Permissions, network, cost

Undefined until the design is accepted. The default for an unreviewed plugin
permission is the highest tier, not the lowest.

## Limitations

Interfaces only. No runtime.

## Related

`ARCHITECTURE.md`, `RISK_REGISTER.md` (R-13), `DECISIONS.md`.
