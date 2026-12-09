# CHANGELOG — ExcelTestMode v6 (Combat Mode)

## v6 — Dec 8, 2026
- NEW: Combat Mode, the server half of Mike's Dec 8, 2026 design
  (embodiment-design-20261208/combat-mode/DESIGN.md). A player already
  listed in Test Mode can be armed for machine-style combat from the
  console; the IrisBody client reads its orders from the armed state.
  Combat Mode exists only inside a Test Mode session — outside Test
  Mode the body has no combat mode.
- NEW classes: exceltestmode/CombatMode.class + CombatMode$Session.class.
- NEW commands:
  - `/testmode <player> combat on|off` — arm/disarm.
  - `/testmode <player> combat accuracy <0-100>` — accuracy dial:
    100 = terminator (every in-reach swing lands on the tracked target);
    below 100 the tracker deliberately misses at the set rate, for
    proofs that need human-plausible hit rates.
- Arming refused for non-listed players: "Combat Mode only exists inside
  a Test Mode session".
- State: session-scoped, in-memory only (ConcurrentHashMap), default
  OFF, never written to config or any file; cleared on delist, on
  PlayerQuit, and on plugin disable. Accuracy clamped to [0,100]; NaN
  falls back to 100.0.
- Markers: arming/disarming sends the player
  "[ExcelTestMode] COMBATMODE ARMED accuracy=<n>" / "DISARMED".
- Logging: every ARM/REARM/DISARM/ACCURACY event to the server log and
  to combat-mode.log (config combat-mode.log-file).
- Config: one appended block only — combat-mode.default-accuracy: 100.0,
  combat-mode.log-file: combat-mode.log.
- Unchanged: all v5 behavior — damage floor, MONITOR clamp, floor
  enforcement, gain suppression hooks for mcMMO/Jobs/EliteMobs,
  ExcelDowned block.
- Tests: 157/157 pass (19 new CombatModeTest checks). Deterministic
  build; rebuild byte-identical.
- Jar: 34,488 B / SHA-256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78
  (v5 live jar: 28,726 B / c67e60c99ecb4b0cdbc2196b218c4ef9b4f4e6c2de5f7324c16c2dd540d15dc4).

## v5 — Nov 28, 2026 (prior record PR #320)
Damage-floor fix line; see the v5 record package.
