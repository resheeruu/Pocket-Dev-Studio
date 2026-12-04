# RECOMMENDATIONS — Pocket Dev Studio

Ordered by risk reduction per unit of work. Each item says what proves it
done. These are recommendations, not commitments; the owner decides.

## Now (before any new feature)

1. **Get M1 green in CI, then on a phone.** Push the M1 commit, wait for the
   run, then install the CI APK on the POCO X7 Pro. Proof: a CI run URL plus
   a short device note in `TEST_REPORT.md` covering the Termux doctor, tab
   restore, encryption, and checkpoint.
2. **Fix the SSH key storage gap (BUG-001).** A generated private key is
   still plain PEM. Wrap it with the same Keystore path used by
   `EncryptedPrefs`. Proof: `adb shell` can read a file that is not valid PEM
   without the app, and the app still pushes.
3. **Stop the docs from contradicting the code.** Either rewrite
   `PHASE_SUMMARY.md` as historical or add a one-line banner at the top
   pointing to `PROJECT_STATUS.md`. Proof: the two files no longer disagree
   about "14/14".
4. **Add one `androidTest` that proves the app launches and Terminal opens a
   shell.** Proof: an instrumented test target that runs on a device or
   emulator.

## Next (M2, device tiers)

5. **Define the supported range from the manifest, not from a wish.** The
   build says minSdk 26, targetSdk 34. Test at 26 and at 34, then publish the
   real range in `DEVICE_COMPATIBILITY_MATRIX.md`.
6. **Add `WindowSizeClass` layouts at 360dp, 600dp, 840dp.** Keep the phone
   layout as the compact case; do not rebuild it. Proof: screenshots or
   recordings at each width on a real emulator.
7. **Measure instead of assuming.** Record cold start, first-frame time, idle
   memory, and APK size on the POCO. A debug APK is 18,328,994 bytes at
   `04ce039`; that is a fact, not a target.

## Then (M3, product truth)

8. **Wire the Code Studio engine to its screen.** It is the largest gap
   between documentation and reality, and the engine plus tests already
   exist. Proof: type in the app, see a file change, undo it, save it.
9. **Replace or bound the `END_CONTENT` sentinel** before more agent use.
   A line-prefix protocol with an explicit terminator count is the smallest
   robust change.
10. **Grow the judge corpus into table-driven cases.** Every bypass found in
    the wild becomes a row. The judge is the whole safety model for commands;
    it deserves more tests than any UI.
11. **Remove or label every remaining fake affordance.** Export buttons are
    disabled now; keep that honesty as screens change.
12. **Treat Godot → Play Store (GABE) as the flagship proof** only after the
    Godot screen can actually detect and edit a project. Do not demo a stub.

## Process

13. Keep the Builder/Reviewer split from master prompt section 9. The version
    mismatch in this cycle was found by a read-only audit, not by the builder.
14. Keep `docs/facts.md` dated and re-verify monthly. A fact that cannot be
    re-checked in five minutes should be split or dropped.
15. Do not reintroduce a Node daemon architecture without an ADR and explicit
    owner sign-off; the current app is native Kotlin and works.
