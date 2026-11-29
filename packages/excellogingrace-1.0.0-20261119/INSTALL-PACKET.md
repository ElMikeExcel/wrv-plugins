# PENDING - ExcelLoginGrace 1.0.0 (login grace period, D132, Nov 19, 2026)

- Lint: 5078 B / max line 79 / non-ASCII 1 (P3, run 613 W3)
- Packet: ~/workspace/grace-period-10s-20261119/INSTALL-PACKET.md
- Receipts: ~/workspace/grace-period-10s-20261119/RECEIPTS.md
  (G1 below, same-day live pull Nov 19, 2026, 6:33 PM CST)
- Build record: ~/workspace/grace-period-10s-20261119/BUILD-RECORD.md
- Rig record: ~/workspace/grace-period-10s-20261119/RIG-RESULTS.md
- Drafted by: board supervisor run 613 worker W3; NOT filed in the
  MANIFEST (the parent seat files; MANIFEST write is the supervisor's
  alone). NOT installed (the failsafe owns installs).

## Live-premise receipts (G1, fresh Nov 19, 2026, 6:33 PM CST)

- Live server jar at the Shockbyte root: paper-26.3-245.jar
  (rclone root listing, Homebase route, probe PASS attempt 1;
  pull output: live-pull/g1-pull-output.txt).
- NO ExcelLoginGrace jar live: the same-day live plugins-dir
  listing (91 live plugin jars) contains no LoginGrace entry,
  so this install ADDS a jar and swaps nothing.
- No live config or data to preserve: the plugin has never
  been installed, so there is no live config.yml or data
  folder. The candidate ships its own default config.yml
  (grace-seconds 10) inside the jar.

## Candidate

- ~/workspace/grace-period-10s-20261119/ExcelLoginGrace-1.0.0.jar -
  8,245 B / SHA-256
  8123f21ff7cbdffe181309d88e1770b2eeae0ac19b5662c61bbfca1d31be1396
- Build: EXC-GRACE-1.0.0-WRV-20261119-01-b47174
- Tests: 80/80 PASS (GraceState 38 + GraceSettings 14 +
  PluginYmlGuard 10 + ListenerWiring 18;
  work/TEST-RESULTS-1.0.0.txt), double-build byte-identical.
- Source: ExcelLoginGrace-1.0.0-source.zip -
  18,868 B /
  130165267ccc33006bc73c5b5eb4f0db599f15ecdeabdf1030e85ff82eb6ae50
  (in ~/workspace/grace-period-10s-20261119/work/)
- Rig: G-4 PASS on the Homebase mirror (RIG-RESULTS.md:
  Done 22.267s, SEVERE 0, enabling x1, enable line x1 with
  fingerprint, RCON list 0 + /logingrace status live).

## Live-jar gate (STOP on mismatch)

- There is NO live jar to gate on: this is a fresh add, not a
  swap. The installing window re-verifies from a fresh pull
  that no plugins/ExcelLoginGrace-*.jar exists live before
  placing the candidate; if one appears, STOP and escalate
  (a duplicate would mean another lane filed first).

## Scope

- Changes: ONE new jar placed (ExcelLoginGrace-1.0.0.jar);
  on first boot it writes its default config.yml under
  plugins/ExcelLoginGrace/ (grace-seconds 10, join message on,
  debug off). Behavior: 10 seconds of no-damage protection
  on login/reconnect in ALL worlds, ending early on the
  player's first move (block change) or first attack
  (D132 + Nether precedent). Admin: /logingrace status
  [player] and /logingrace reload (excelgrace.admin, op).
- Does NOT change: any existing plugin, jar, config, or data
  file; no dependency (no ExcelItems, no softdepend); no
  database, no persistence (grace state is in-memory only).
  Teleports do not end grace; respawns do not grant it
  (login-only per D132). No per-world or per-permission
  gating (Mike widened it to ALL worlds).
- Known follow-up (NOT in this build): the in-client
  move/attack flow was NOT run on the mirror (rig is a load
  check only, per the G-4 convention). Post-release player
  proof is owed (see below).

## Gates (install window, failsafe-owned)

- Marker discipline per D67 v2 with re-checks before
  Shut Down and before Start.
- BACKUP FIRST + cap-at-6 (name prunees; never the Daily
  newest or the two newest manuals); emptiness `list` = 0/10
  twice.
- Fresh-pull re-verification of the no-live-jar gate above
  at the window (never cite this packet's receipt as the
  gate itself).

## Boot verify

- Enable lines verbatim: "[ExcelLoginGrace] Enabling
  ExcelLoginGrace v1.0.0" x1; "[ExcelLoginGrace]
  ExcelLoginGrace enabled: login grace 10s (all worlds; ends
  on first move or attack) [EXC-GRACE-1.0.0-WRV-20261119-01-b47174]"
  x1. SEVERE 0 attributable. RCON: `list` = 0 players;
  `logingrace status` prints "ExcelLoginGrace 1.0.0 — grace
  10s, all worlds." Marker: ~/workspace/grace-period-10s-20261119/INSTALLED.txt
  (written by the installing lane on conversion).

## Same-pass surfaces

- Player-facing behavior change: YES. Owed in the same pass
  as the install (parent seat / surfaces lane): website
  login-grace line + What's New (website AND in-game
  ExcelWhatsNew changelog). Guide: hibernated (no Guide
  leg; the taught text is owed on wake). Tips: check at
  surfaces time whether any tip contradicts the grace.
  Menus: no menu change (no new menu entry).
- Records (wrv-plugins draft PR + Drive deposit): owed at
  close-out / filing time, not this build run (no filing
  per dispatch).

## Proof owed after install

- Post-release only, any player, Needs Testing: log out in
  a mob-heavy area, log back in, stand still while a mob
  hits them (no damage taken), then move (grace ends, damage
  applies again). A second pass: attack something right
  after login (grace ends on the hit, the hit lands).
  Not a gate per D122.
