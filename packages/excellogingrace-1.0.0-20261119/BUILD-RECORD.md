# ExcelLoginGrace 1.0.0 — login grace period — BUILD RECORD

- **Worker:** W3, board supervisor run 613
- **Date:** Thu Nov 19, 2026, ~6:30–6:50 PM CST (America/Chicago)
- **Decision:** D132 (Mike, Nov 19, 2026, 6:26 PM CST) + 6:27 PM
  addendum. On login/reconnect a player gets a 10-second grace
  window in ALL worlds (Mike widened the fleet's EliteMobs-only
  recommendation to all worlds). Grace ends early on the player's
  first move or attack. Nether precedent: protection holds until
  the player hits something; the moment they hit something they
  can take damage again.
- **Scope:** design + build + automated tests + mirror-rig test +
  install packet, staged under
  `~/workspace/grace-period-10s-20261119/`. NOT filed in the
  MANIFEST and NOT installed (parent seat files; failsafe
  installs). Board NOT pushed (parent seat's step).
- **Version:** ExcelLoginGrace **1.0.0** (new plugin). Build
  fingerprint:
  `EXC-GRACE-1.0.0-WRV-20261119-01-b47174` (suffix = first 6 hex
  of the SHA-256 of SPEC.md).
- **Candidate:** `ExcelLoginGrace-1.0.0.jar` — **8,245 B /
  SHA-256
  `8123f21ff7cbdffe181309d88e1770b2eeae0ac19b5662c61bbfca1d31be1396`**,
  double-build byte-identical (first build kept at
  `work/ExcelLoginGrace-1.0.0-build1.jar`, hash-identical).
- **Source:** `work/ExcelLoginGrace-1.0.0-source.zip` — 18,868 B /
  `130165267ccc33006bc73c5b5eb4f0db599f15ecdeabdf1030e85ff82eb6ae50`
  (SPEC.md, CHANGELOG.md, PLAYER-GUIDE.md, plugin.yml,
  config.yml, build.sh, run-tests.sh, src/ 4 files, tests/ 6
  files; no build/ dir). `SHA256SUMS` in this folder carries
  both hashes.

## Design decision — which plugin implements it

A small NEW standalone plugin, ExcelLoginGrace 1.0.0. No existing
plugin owns login damage immunity: ExcelDowned owns the downed
state, ExcelProtect owns logging/rollback, ExcelTDGuard is
Tower-Defense-scoped, and ExcelMobVeil owns mob-aggro veiling (a
different mechanic — veil hides the player from mobs; grace blocks
damage). A standalone plugin is the smallest reversible unit
(remove the jar and the feature is off; no other plugin's code
changes) and carries no dependency (no ExcelItems, no softdepend).
Full reasoning in `src/ExcelLoginGrace/SPEC.md`.

## Rules as built (SPEC.md)

1. `PlayerJoinEvent` grants grace until now + `grace-seconds`
   (default 10). A rejoin while graced restarts the window.
   One join chat line (configurable, on by default).
2. While graced, every `EntityDamageEvent` with the player as
   victim is cancelled — all causes, all worlds.
3. Grace ends early on first MOVE (block change; looking around
   does not count) or first ATTACK (dealing damage, or firing a
   bow — projectile shooters resolved). The triggering attack
   lands; from then on the player can take damage again.
4. Teleports do NOT end grace (server-directed movement, not
   the player's own move); respawns do NOT grant grace
   (login-only per D132). State is in-memory only; quit purges
   the entry; a 1-second sweep purges expired entries.
5. Config: `grace-seconds` (10, clamped 1–120),
   `message-on-join`, `join-message`, `debug`.
   `/logingrace status [player]` + `/logingrace reload`
   (`excelgrace.admin`, default op).
6. Nether-precedent source note: no Excel plugin source on disk
   implements a Nether grace to copy (bounded grep Nov 19,
   6:35 PM over the Excel build trees) — the build follows
   Mike's stated pattern (D132 + addendum) as written, not a
   recovered implementation.

## G-1 — Live-premise fresh pull (PASS)

Lane: Homebase SSH (probe PASS attempt 1, 6:32 PM) + rclone
remote `shockbyte:` on the PC. Script `rig/g1-pull-grace10s.ps1`;
raw output `live-pull/g1-pull-output.txt` (2026-11-19T18:33:29
-06:00). Live Paper jar at the Shockbyte root:
`paper-26.3-245.jar`. Live `plugins/` listing (91 jars)
contains NO LoginGrace entry — the install ADDS a jar and
swaps nothing; no live config/data to preserve. (One in-run
fix: rclone's host-key NOTICE to stderr killed the first
attempt under `$ErrorActionPreference='Stop'`; the script
now runs under `Continue` and the second attempt was clean.)

## G-3 — Automated suite (PASS)

Full suite on the candidate tree (`src/ExcelLoginGrace`,
`run-tests.sh`, plain-JVM house Check harness):
**80 tests found / 80 successful / 0 failed**
(`work/TEST-RESULTS-1.0.0.txt`, post-fix run):
GraceState 38 (grant/expiry boundary at exactly +10,000 ms,
move-with/without-block-change, attack ends, quit clears,
rejoin restarts, damage blocked/passes, other-player
unaffected, purge, custom duration), GraceSettings 14
(defaults, clamping 1–120, `%seconds%` substitution),
PluginYmlGuard 10 (name/version/main/api-version 1.21/
command/permission/fingerprint shape), ListenerWiring 18
(source pins: join grants, HIGHEST + ignoreCancelled damage
cancel, outgoing attack ends grace, bow shot ends grace,
projectile shooter resolved, block-coord move check, quit
clears, NO respawn grant, NO teleport end, 1-second sweep).

## G-4 — Mirror load (PASS)

Homebase mirror rig, Nov 19, 2026 ~6:38–6:44 PM CST. Full
record: `RIG-RESULTS.md` in this folder. Summary:
- FIRST boot FAILED the load (caught by the rig): Done
  22.849s, SEVERE 0, but 0 enabling lines — `Invalid
  plugin.yml`: the description line held an unquoted `: `.
  Fixed by quoting the description; rebuilt (new hash
  `8123f21f…`, 80/80, double-build byte-identical).
  The failed candidate (`69b2d04b…`) was never installed
  anywhere and is not kept as a jar.
- SECOND boot PASS: `Done (22.267s)`; SEVERE **0**; Enabling
  x1 (line 523); enable line x1 (line 524, fingerprint);
  census lists ExcelLoginGrace (1.0.0); WARN/ERROR
  mentioning ExcelLoginGrace: NONE.
- RCON: `list` = 0/10 players; `logingrace status` (console)
  → "ExcelLoginGrace 1.0.0 — grace 10s, all worlds."
- Restore: candidate + data folder removed, NO RESIDUE;
  pre/post jar censuses IDENTICAL; mirror left as found
  (STOPPED, no java running).

## D122 ship-it gate

Build loads clean on mirror + automated tests pass — both
halves done. The in-client move/attack flow was NOT run on
the mirror (rig is a load check only, per the G-4
convention); post-release player proof is owed, not a gate
(packet names it: log out in a mob-heavy area, log back in,
stand still while a mob hits, then move).

## Packet

- `INSTALL-PACKET.md` — staged draft packet (NOT filed).
  Lint: **5091 B / max line 79 / non-ASCII 1** (P3, self-true;
  the 1 non-ASCII char is the em-dash in the RCON quote).
  Live-jar gate is a fresh-add gate: the window re-verifies
  from a fresh pull that no `plugins/ExcelLoginGrace-*.jar`
  exists live before placing; if one appears, STOP.
- `RECEIPTS.md` — G1 receipts + build evidence.
- `RIG-RESULTS.md` — full rig record incl. the failed first
  boot and the fix.

## Surfaces check (named, per packet)

- **Player-facing behavior change: YES** — owed in the same
  pass as the install (parent seat / surfaces lane): website
  login-grace line + What's New (website AND in-game
  `ExcelWhatsNew` changelog). Guide: hibernated (no Guide
  leg; owed on wake). Tips: check at surfaces time. Menus:
  no menu change.
- Records (wrv-plugins draft PR + Drive deposit): owed at
  close-out / filing time, not this build run (no filing
  per dispatch).

## Proof owed AFTER install (not gates, per D122)

Post-release only, any player, Needs Testing: log out in a
mob-heavy area, log back in, stand still while a mob hits
them (no damage), then move (grace ends, damage applies);
second pass: attack right after login (grace ends on the
hit, the hit lands).

## Layout

- `ExcelLoginGrace-1.0.0.jar` (candidate),
  `SHA256SUMS`, `BUILD-RECORD.md` (this file),
  `INSTALL-PACKET.md`, `RECEIPTS.md`, `RIG-RESULTS.md` —
  this folder.
- `src/ExcelLoginGrace/` — the source tree that produced the
  candidate (src/, tests/, plugin.yml, config.yml, build.sh,
  run-tests.sh, SPEC.md, CHANGELOG.md, PLAYER-GUIDE.md).
- `work/candidate/` — copy of the source tree (no build/);
  `work/ExcelLoginGrace-1.0.0-source.zip` — the source zip;
  `work/TEST-RESULTS-1.0.0.txt` — 80/80 run;
  `work/ExcelLoginGrace-1.0.0-build1.jar` — first build of
  the fixed jar (hash-identical to the candidate);
  `work/build1.sha` / `work/build2.sha` — the two build hashes
  (both `8123f21f…`).
- `rig/` — G1 pull + G4 rig scripts, snapshots, check/RCON
  outputs. `live-pull/g1-pull-output.txt` — the G1 pull.
