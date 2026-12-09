# CHANGELOG — ExcelTestMode v6 (Combat Mode)

## v6 (plugin.yml packaging fix) — Dec 8, 2026
- FIX: plugin.yml description converted to a YAML block scalar
  (`description: |`). The original v6 jar carried the Combat Mode
  paragraph as an unquoted multi-line plain scalar after the
  permissions block (line 17 at 1-space indent), which SnakeYAML parsed
  as a new block mapping — Paper refused to load the plugin
  (InvalidDescriptionException) and the first install rolled back to v5.
  The block scalar contains all three description paragraphs (v1–v4
  text, v5 floor fix, v6 Combat Mode); no other plugin.yml keys changed.
- NEW TEST: PluginYmlParseTest (12 checks) — raw SnakeYAML parse plus
  Bukkit PluginDescriptionFile parse of plugin.yml, including
  "description contains Combat Mode (v6". Wired into TestMain.
- Tests: 169/169 pass (157 prior + 12 new). Rebuild deterministic —
  two consecutive builds byte-identical.
- New jar: 34,547 B / SHA-256
  99cf7211878c91ac43e0839aba48ebc21a8445a1b860e462f34ba018663ab8c4.
  Jar-internal plugin.yml parse-verified.
- Installed live Dec 8, 2026 (failsafe run 20261208-2337): config
  combat-mode block appended only, live players list preserved,
  outgoing v5 jar kept as ExcelTestMode-v5.jar.bak-20261208-prev6.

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
- Original jar: 34,488 B / SHA-256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78
  (superseded by the packaging-fix jar above; v5 live jar was 28,726 B /
  c67e60c99ecb4b0cdbc2196b218c4ef9b4f4e6c2de5f7324c16c2dd540d15dc4).
- Staging proof (Atom B): IrisBody pairing verified; 7/7 proof legs
  PASS on the paired build (spawned zombie + spawned ender dragon;
  dial 100 = 10/10 gated swings; dial 50 landed ratio 0.54; disarm
  refusal combat_mode_not_armed).

## v5 — Nov 28, 2026 (prior record PR #320)
Damage-floor fix line; see the v5 record package.
