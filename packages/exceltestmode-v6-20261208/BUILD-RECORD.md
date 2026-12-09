# BUILD RECORD — ExcelTestMode v6 (Combat Mode)

- Date: Dec 8, 2026
- Build workspace: ~/workspace/combat-mode-20261208/testmode-v6/
- Main class: exceltestmode.ExcelTestMode (plugin.yml version v6)

## Verification (Atom A, re-verified — not blindly trusted)
- Tests: `bash run-tests.sh` — TOTAL: 157 passed, 0 failed. Includes 19
  CombatModeTest checks: dial clamping 0–100 / NaN fallback to 100.0,
  default OFF, arm/disarm lifecycle, marker formats, log-line format.
- Rebuild: `bash build.sh` — deterministic, byte-identical to the prior
  jar.
- Jar: ExcelTestMode-v6.jar — 34,488 B / SHA-256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78
- Jar contents verified: CombatMode.class + CombatMode$Session.class +
  ExcelTestMode.class present; plugin.yml version v6 / main
  exceltestmode.ExcelTestMode; bundled config.yml carries the
  combat-mode block.
- Config: bundled config.yml is byte-identical to the v5 deploy config
  except the appended block:
    combat-mode:
      default-accuracy: 100.0
      log-file: combat-mode.log
  with a comment stating the state is session-scoped, never written to
  file, default OFF.

## Source behavior verified by reading
- Commands: `/testmode <player> combat on|off` and
  `/testmode <player> combat accuracy <0-100>`; arming refused for
  non-listed players ("Combat Mode only exists inside a Test Mode
  session"); status paths present.
- CombatMode.java: Session defaults DISARMED (default OFF); accuracy
  sanitized/clamped to [0,100], NaN fallback 100.0; markers
  "[ExcelTestMode] COMBATMODE ARMED accuracy=<n>" / "DISARMED"; logLine
  carries player/uuid/action/accuracy/by.
- Session-scoped: state is an in-memory ConcurrentHashMap only; cleared
  on onDisable, removed on PlayerQuit and on delist (toggle off);
  saveConfig writes only the players list, never combat state.
- Logged: every ARM/REARM/DISARM/ACCURACY via combatEvent to the server
  log + combat-mode.log.
