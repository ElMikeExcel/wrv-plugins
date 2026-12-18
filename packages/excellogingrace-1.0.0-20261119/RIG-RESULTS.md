# ExcelLoginGrace 1.0.0 — RIG RESULTS (G-4, Homebase mirror)

- **Worker:** W3, board supervisor run 613
- **Date:** Thu Nov 19, 2026, ~6:38–6:44 PM CST (America/Chicago)
- **Mirror:** `C:\Users\mikeexcel\wrv-testserver\server` (Homebase)
- **Candidate:** `ExcelLoginGrace-1.0.0.jar` — 8,245 B / SHA-256
  `8123f21ff7cbdffe181309d88e1770b2eeae0ac19b5662c61bbfca1d31be1396`
- **Scripts:** `rig/g4-*.ps1` (adapted from the DP 0.2.2 G4 rig;
  place/boot/check/rcon/stop/restore/snapshot for a NEW plugin —
  no resident jar to set aside).

## Found state (pre-snapshot, 6:38 PM)

- NO JAVA RUNNING on the mirror (found state = stopped).
- `plugins/ExcelLoginGrace-1.0.0.jar` absent;
  `plugins/ExcelLoginGrace/` absent; no `.bak-g4` files.
- Pre-snapshot census: `rig/snapshot-pre.txt`.

## First boot — FAILED TO LOAD (caught by the rig, 6:39 PM)

- Boot: Done (22.849s), SEVERE 0 — but "Enabling
  ExcelLoginGrace v1.0.0" count 0 and NO ExcelLoginGrace
  lines at all.
- Root cause (from latest.log): `Invalid plugin.yml`
  (`InvalidDescriptionException`) — the plugin.yml
  `description:` line contained an unquoted `: ` ("...Nov 19
  2026): 10 seconds..."), which is invalid YAML in a plain
  scalar. The jar was well-formed; the description was not.
- Response: mirror stopped via RCON (`g4-stop.ps1`, java
  exited ~6s), candidate removed (`g4-restore.ps1`,
  NO RESIDUE), description quoted in plugin.yml, jar rebuilt
  (new hash `8123f21f…`, 80/80 tests, double-build
  byte-identical — first build kept as
  `work/ExcelLoginGrace-1.0.0-build1.jar`, hash-identical to
  the candidate), plugin.yml YAML-validated with
  `yaml.safe_load` (YAML-OK ExcelLoginGrace 1.0.0 1.21).
  The failed candidate (`69b2d04b…`, 8,244 B) was NEVER
  installed anywhere and is not kept as a jar.

## Second boot — PASS (6:41 PM)

- Boot: Done (22.267s), SEVERE **0** (whole log).
- `Enabling ExcelLoginGrace v1.0.0` count **1** (line 523).
- Enable line count **1** (line 524):
  `[ExcelLoginGrace] ExcelLoginGrace enabled: login grace 10s
  (all worlds; ends on first move or attack)
  [EXC-GRACE-1.0.0-WRV-20261119-01-b47174]`
- Plugin census line (line 6) lists `ExcelLoginGrace (1.0.0)`.
- WARN/ERROR lines mentioning ExcelLoginGrace: NONE.
- Full check output: `rig/g4-check-output.txt`.

## RCON (6:42 PM)

- `list` → "There are 0 out of maximum 10 players online."
  (`rig/g4-rcon-list.txt`)
- `logingrace status` (console) → "ExcelLoginGrace 1.0.0 —
  grace 10s, all worlds. Usage: /logingrace status <player>"
  (`rig/g4-rcon-status.txt`) — the command is registered and
  live. (Note: the rig's `|` command separator is mangled by
  cmd on the PC side, so the two RCON commands ran as
  separate calls; the combined-call failure was a harness
  quoting issue, not a server issue.)

## Restore (6:43 PM)

- Mirror stopped via RCON (java exited ~6s).
- Candidate jar + `plugins/ExcelLoginGrace/` data folder
  removed; "candidate present: False", "folder present:
  False", NO RESIDUE.
- Post-snapshot census (`rig/snapshot-post.txt`) is
  IDENTICAL to the pre-snapshot census (diff over the jar
  census lines: no output). Mirror left as found: STOPPED,
  no java running.

## Verdict: G-4 PASS

Build loads clean on the mirror + automated tests pass =
the D122 ship-it gate is met for filing. The in-client
move/attack flow was NOT run on the mirror (load check
only, per the G-4 convention); post-release player proof
is owed, not a gate.
