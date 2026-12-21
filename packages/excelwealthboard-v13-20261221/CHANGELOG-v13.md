# ExcelWealthBoard v13 — Changelog

Released Dec 21, 2026. Installed on the live server the same day
(failsafe run 20261221-1118; boot-verified: "ExcelWealthBoard enabled
(join popup mode, no sidebar)", SEVERE 0).

## What changed

- **Join title text corrected:** the join popup title sent 10 seconds
  after every join read "Wink Reyes Valley" — a hardcoded string inside
  the compiled jar that the Dec 20, 2026 server rename (to Winking
  Kings Valley) missed because it lived in code, not in any config
  file. The title now reads **"Winking Kings Valley"** (same gold +
  bold formatting, same timing, same leaderboard subtitle cycle).
  One string changed: `ExcelWealthBoard.java`, `showWealthPopup()`.
- **Version numbering converted:** 1.4.0 → **13** (plain sequential
  number, per the Dec 16, 2026 fleet rule: no semver; semver builds
  convert at their next release). This is the project's 13th versioned
  build (1.0.0, 1.1.0, 1.2.0, 1.3.0, 1.3.0-mobile.1 through
  1.3.0-mobile.7, 1.4.0, then v13). The build was first staged as
  1.4.1 and renumbered before install; the code is identical either
  way, only `plugin.yml`'s version differs.

## Nothing else changed

- No behavior changes: popup timing, leaderboard subtitle cycle,
  Jobs auto-enroll, and Vault hooks are untouched.
- No config changes (the plugin has none) and no data changes (state
  is in-memory from Vault/Jobs; it keeps no live data folder).
- The `com.winkreyes` package name is internal and unchanged; it never
  renders to a player.

## Verification

- Unit tests: 16/16 pass (the timing suite drives the popup frames and
  asserts the exact title + "Richest: 1. …" subtitles).
- Scratch-rig proof before install: a real body-client join rendered
  the new title from this jar (HUD read: title "Winking Kings Valley",
  subtitle "Richest: 1. MikeExcel $0" on the rig's empty economy).
- Jar: ExcelWealthBoard-v13.jar, 13,854 B, SHA-256
  937451c381bff0e6960ac8bb3080b436228fc8df31ee54142935cf2425bb1809.
- Rollback kept on the server: ExcelWealthBoard-1.4.0.jar.bak-20261221-titlefix.
