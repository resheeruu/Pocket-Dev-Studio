# Accessibility guide

## What it is

The current accessibility posture, what is already done, and what has not been
tested.

## Why it exists

A developer tool is still a tool people need to read and operate. Claiming
accessibility because the UI is Compose would be false.

## Current state

**No accessibility audit has been run.** No contrast measurement, no screen
reader pass, no touch-target audit, no font-scale test is recorded.

What the code does provide:

- Material 3 components, which carry default semantics for buttons, text
  fields, and dialogs.
- `contentDescription` on dashboard icons: "Terminal Studio", "Run command",
  "API requests", "Settings", "Add workspace folder", "Git", "AI Command
  Center", "Database", "Server", and "Back" on Settings.
- Text labels for fields in the AI, Git, API, and database screens.
- System font scaling is not disabled.

## What to test

1. **TalkBack** on the dashboard: every icon announces a purpose. The project
   card announces its name.
2. **Font size 200%**: no clipped labels, no unreachable buttons.
3. **Contrast**: body text and disabled text against their backgrounds. The
   app uses theme colors, but disabled controls are the likely weak point.
4. **Touch targets**: icon buttons should be at least 48dp. Material defaults
   usually satisfy this; measure, do not assume.
5. **Keyboard**: with a hardware keyboard, tab order and focus visibility.
6. **Reduced motion**: no custom animations exist, so there is nothing to
   disable yet.

## Known gaps

- Terminal content is a custom view; a screen reader cannot meaningfully read a
  PTY transcript. Do not promise terminal accessibility.
- The dashboard relies on icons; the content descriptions help, but the visual
  design still assumes recognition.
- No accessibility labels on dynamically generated plan lines beyond their
  text.
- No landscape-specific layout audit.

## How to record a result

Add a dated row per check with device, Android version, and pass/fail plus what
failed. An unrecorded check counts as not assessed.

## Related

`COMPLETE_USER_GUIDE.md`, `PERFORMANCE_GUIDE.md`, `TEST_REPORT.md`.
