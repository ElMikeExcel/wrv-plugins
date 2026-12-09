# BUILD RECORD — ExcelTestMode v6 (Combat Mode)

- Dates: Dec 8, 2026 (original build + verification; packaging fix and
  live install the same day)
- Build workspace: ~/workspace/combat-mode-20261208/testmode-v6/
- Main class: exceltestmode.ExcelTestMode (plugin.yml version v6)

## Original v6 verification (Atom A, FO-DROP-1796793226025)
- Tests: `bash run-tests.sh` — TOTAL: 157 passed, 0 failed. Includes 19
  CombatModeTest checks: dial clamping 0–100 / NaN fallback to 100.0,
  default OFF, arm/disarm lifecycle, marker formats, log-line format.
- Rebuild: `bash build.sh` — deterministic, byte-identical.
- Original jar: 34,488 B / SHA-256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78.
- Source behavior verified by reading: combat commands, refusal for
  non-listed players, session-scoped in-memory state (cleared on
  onDisable / PlayerQuit / delist; saveConfig writes only the players
  list), every ARM/REARM/DISARM/ACCURACY logged via combatEvent to the
  server log + combat-mode.log.

## Pairing + staging proof (Atom B, FO-DROP-1796793226026)
- IrisBody rebuilt against v6; pairing contract verified (body takes
  accuracy ONLY from the server's COMBATMODE ARMED marker).
- Staging proof run 3, 2026-12-09T05:32:01–05:32:53Z: 7/7 legs PASS —
  C0 tools present; C1 arm at 100 via real v6 console commands; C2
  non-LivingEntity filter; C3 spawned zombie killed (4 swings,
  19.82 dmg); C4 spawned ender dragon 10/10 gated swings at dial 100
  (22 dmg); C5 dial 50 landed ratio 0.54; C6 disarm refusal.
  Server-side oracle: combat-mode.log ARM accuracy=100.0 and ACCURACY
  accuracy=50.0 by=CONSOLE.
- Proof note: the staging run used a staging copy of the original jar
  with only the defective plugin.yml line commented out (every .class
  byte-identical), because the original jar would not load — see the
  packaging fix below.

## Packaging fix (FO-DROP-1796794291159)
- Root cause: plugin.yml description was an unquoted multi-line plain
  scalar; the v6 paragraph sat after the permissions block at 1-space
  indent and parsed as a new block mapping — Paper
  InvalidDescriptionException; first install attempt rolled back to v5.
- Fix: description converted to a YAML block scalar (`description: |`)
  holding all three paragraphs. No other keys changed.
- New test: PluginYmlParseTest.java (12 checks) wired into TestMain.
- Tests: 169/169 passed. Rebuild deterministic (two consecutive builds
  byte-identical). Jar-internal plugin.yml parse-verified.
- Fixed jar: 34,547 B / SHA-256
  99cf7211878c91ac43e0839aba48ebc21a8445a1b860e462f34ba018663ab8c4.

## Live install (failsafe run 20261208-2337, Dec 8, 2026)
- Swap with server stopped and offline verified: outgoing
  ExcelTestMode-v5.jar renamed to ExcelTestMode-v5.jar.bak-20261208-prev6;
  landed jar 34,547 B / 99cf7211…; config combat-mode block appended
  only (live players list preserved; pull-back YAML-OK); jar census
  total 90, duplicates {} — exactly one ExcelTestMode jar.
- Full install record: wrv-install-queue/MANIFEST-ARCHIVE.md,
  "INSTALLED — ExcelTestMode v6 — Dec 8, 2026 (failsafe run
  20261208-2337)".
