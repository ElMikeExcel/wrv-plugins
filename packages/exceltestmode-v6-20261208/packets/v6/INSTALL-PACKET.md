# INSTALL PACKET — ExcelTestMode v6 (Combat Mode)
Lint: 4835 B / max line 123 / non-ASCII 18 — Version-scheme: PASS

## PENDING — ExcelTestMode v6 (Dec 8, 2026)
- **Candidate:** ExcelTestMode-v6.jar — 34,547 B / SHA-256 99cf7211878c91ac43e0839aba48ebc21a8445a1b860e462f34ba018663ab8c4
  plugin.yml version v6, main exceltestmode.ExcelTestMode; tests 169/169 pass
  (157 prior + 12 new PluginYmlParseTest checks: raw SnakeYAML parse +
  Bukkit PluginDescriptionFile parse of plugin.yml — regression check for
  the Dec 8, 2026 failsafe 20261208-2322 boot-verify failure, where the
  unquoted multi-line description made SnakeYAML fail at line 17; the
  description is now a YAML block scalar containing all three paragraphs
  including the v6 Combat Mode paragraph formerly stranded after the
  permissions block); deterministic build, byte-identical rebuild
  verified Dec 8, 2026 (build record:
  ~/workspace/combat-mode-20261208/testmode-v6/, evidence file
  evidence-min-FO-DROP-1796793226025.md in the fleet dir).
- **Live-jar gate (STOP on mismatch):** live file plugins/ExcelTestMode-v5.jar
  = 28,726 B / SHA-256 c67e60c99ecb4b0cdbc2196b218c4ef9b4f4e6c2de5f7324c16c2dd540d15dc4
  — installed Nov 28, 2026 by failsafe window wrv-install-failsafe-20261128-2021
  (MANIFEST-ARCHIVE.md INSTALLED record for ExcelTestMode v5). The window
  re-verifies this hash on the live file at swap time; a mismatch is a STOP.
- Marker on install: /home/hatch/workspace/wrv-install-queue/packets/2026-12-08-exceltestmode-v6-combatmode/INSTALLED.txt

## Why

Combat Mode (Atom A of the Combat Mode build, Dec 8, 2026, Mike's design in
~/workspace/embodiment-design-20261208/combat-mode/DESIGN.md): a player already
listed in Test Mode can be armed for machine-style combat from the console.
This is the server half the IrisBody client reads its orders from; Atom B
(the staging proof with the body) is a separate ledger row dependent on
this install landing.

## What changes

Single jar swap: ExcelTestMode v5 -> v6, plus one config block.

- NEW: exceltestmode/CombatMode.class + CombatMode$Session.class.
- Commands added: /testmode <player> combat on|off and
  /testmode <player> combat accuracy <0-100>. Arming is refused for
  players not on the Test Mode list ("Combat Mode only exists inside a
  Test Mode session").
- Combat state is session-scoped ONLY: in-memory, default OFF, cleared on
  delist, on PlayerQuit, and on plugin disable. It is never written to
  config or any file. Accuracy is clamped to [0,100], NaN falls back to
  100.0. Arming/disarming sends the player a plain chat marker
  ([ExcelTestMode] COMBATMODE ARMED accuracy=<n> / DISARMED) that the
  IrisBody mod reads; every ARM/REARM/DISARM/ACCURACY event is logged to
  the server log and to combat-mode.log in the plugin folder.
- Config: v6 bundled config.yml (11,014 B / SHA-256
  c151c9fdf2a7da8578ee46026f3081b0c1ab699d6671c8dba581bbd1feb062ba,
  deploy-config.yml in this folder) is byte-identical to the v5 deploy
  config EXCEPT one appended block:
    combat-mode:
      default-accuracy: 100.0
      log-file: combat-mode.log
  Install action: back up the live config first, then ADD that block to
  the live config (or place deploy-config.yml only if the live players
  list is empty and verified so in the window). NEVER overwrite the live
  config blindly — the live players list lives in it. YAML-validate
  after the edit.
- Nothing else changes: all v5 behavior (damage floor, MONITOR clamp,
  floor enforcement, gain suppression hooks for mcMMO/Jobs/EliteMobs,
  ExcelDowned block) is carried over unchanged.

## Install shape

- Standard gated jar swap in a verified-empty window only (list 0/10
  twice, ~60 s apart). Backup first (snapshot, cap-at-6 per house rules).
- Swap: live ExcelTestMode-v5.jar -> ExcelTestMode-v5.jar.bak-20261208-prev6;
  place ExcelTestMode-v6.jar from this folder; verify placed hash equals
  the candidate hash above. Jar census after swap: exactly one active
  ExcelTestMode jar.
- Marker discipline: re-check the install marker before Shut Down and
  again before Start (house v2 marker protocol).
- Boot verify: server Done line present; "[ExcelTestMode]" enable lines
  clean including the v5 gain-suppression/floor lines; plugin list shows
  ExcelTestMode v6; console /testmode status answers; SEVERE 0
  attributable; guild state unchanged (OPEN 5 of 5 at last record).
- Rollback: restore ExcelTestMode-v5.jar from its .bak, restore the live
  config from its pre-v6 backup, restart. Combat state is in-memory only,
  so rollback loses nothing persisted.

## Surfaces owed

None player-facing: ExcelTestMode is an internal fleet testing tool, not
a gameplay feature — no What's New entry, no Guide knowledge, no menus,
no announcement (same treatment as v1-v5). README.md in this folder is
the operator Q&A. GitHub deposit / full records package for Combat Mode
v6 is a separate already-filed follow-on paperwork row, not part of this
packet.

## Proof owed after install

Atom B staging proof (separate ledger row): a listed test player is
armed from the console, the ARMED marker + accuracy dial are observed,
combat-mode.log records the events, and disarm/delist/quit each clear
the session state. That proof is owed after this install lands; it does
not gate this filing.
