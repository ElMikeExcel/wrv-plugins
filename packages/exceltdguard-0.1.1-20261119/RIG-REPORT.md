# ExcelTDGuard 0.1.1 — MIRROR RIG REPORT

Run: Thu Nov 19, 2026, 3:43–4:01 PM CST — board supervisor run 607,
worker W4. Rig: Homebase mirror ONLY
(`C:\Users\mikeexcel\wrv-testserver\server`, port 25566, RCON 25511)
via `ssh -F ~/.ssh/config mike-pc`. Live server, panel, MANIFEST,
backlog, state, and board were never touched.

## Candidate (verified before placement)

- `ExcelTDGuard-0.1.1.jar` — 33,995 B
  SHA-256 `5200f3b1b2aa8cce20de46f8d0bccb1951f96f6d3d8233b82d59673c09ec2c5b`
  (matches BUILD-RECORD.md; re-verified on the mirror after scp
  placement — identical hash in `plugins/` on Boots A2 and B).
- The FIRST candidate jar (SHA-256 `0c81d1d5…`, tests 158/158)
  failed to load on Boot A (see Incident below) and was superseded
  before any further boot. It was never installed anywhere.

## Found state (snapshot before any change)

Mirror was RUNNING (java pid 30612, started 15:40:21) as the
sibling DeathProtection 0.2.2 rig's found-state boot: 0 players
online (RCON `list`), only periodic ExcelMagicGate sweep lines in
the log. Full pre-run snapshot (jar census with SHA-256 per jar,
dimensions, flags) saved on the mirror at
`stage-tdguard-r607\snapshot-pre.txt` (copy:
`rig/snapshot-pre.txt` beside this report's build folder).
Found flags: EternalTD jar ABSENT, EternalTD data folder ABSENT,
ExcelTDGuard jar/folder ABSENT, `etd_spawn` ABSENT. This build did
not touch the running server until the sibling worker returned
(W3.md, 3:46 PM) with its rig complete; a 5-minute wait-and-recheck
probe confirmed the sibling's server was its finished found-state
boot (same pid 30612, no new stage writes in ~8 minutes) before
this rig stopped it.

## Incident — Boot A: Invalid plugin.yml (caught, fixed, re-proven)

- Boot A (15:51:37, pid 28248): `Done (24s)`, SEVERE 0 — but
  `Enabling ExcelTDGuard v0.1.1` count **0**, no ExcelTDGuard
  lines at all, no data folder, `/exceltdguard` unknown via RCON.
- Diagnosis: `[ServerMain/ERROR]: [DirectoryProviderSource] Error
  loading plugin: Invalid plugin.yml` (latest.log line 4). Cause:
  the 0.1.1 `plugin.yml` description contained "0.1.1:
  session-end restore" — a colon+space inside a YAML plain scalar,
  which SnakeYAML rejects (verified locally with PyYAML:
  "mapping values are not allowed here", line 6, column 439).
- The 158/158 unit tests had passed because PluginYmlGuardTest
  only did substring checks and never parsed the YAML — a test gap.
- Fix: description now reads "0.1.1 - session-end restore"; a YAML
  plain-scalar safety pin was added to PluginYmlGuardTest (no
  description value contains ": "); rebuilt jar (SHA-256
  `5200f3b1…`, double-build + clean-room identical, tests 159/159)
  is the candidate that passed Boots A2, B, and C below.

## Boots

### Boot A2 — EternalTD ABSENT (found plugin set + fixed TDGuard) — 15:55:22, pid 8204

- `Done (24.258s)!`
- Enabling line (latest.log line 479):
  `[ExcelTDGuard] Enabling ExcelTDGuard v0.1.1` — count **exactly 1**
- Enabled line (line 480):
  `[ExcelTDGuard] ExcelTDGuard enabled: TD names [etd_spawn] prefixes [etd_], sweep every 100 ticks, snapshots held: 0`
- **SEVERE count: 0** for the whole boot.
- Plugin list (boot log line 6) includes `ExcelTDGuard (0.1.1)`.
- EternalTD enabling count 0 — plugin enabled and idled harmlessly
  without it, per SCOPE §4/§8 (softdepend, predicate never matches).
- RCON: `list` 0 players; `/exceltdguard status` ->
  `ExcelTDGuard: TD names [etd_spawn], name prefixes [etd_], keys [minecraft:etd_spawn], key prefixes [minecraft:etd_]; sweep 100 ticks; snapshots held: 0`;
  `/exceltdguard reload` -> `ExcelTDGuard: config reloaded.` — status
  identical after reload.
- Config file creation: `plugins/ExcelTDGuard/config.yml` (3,012 B)
  created on enable, carrying `entry-flight-guard-max-ticks: 200`.
- One cosmetic script wart (not a candidate issue): check-r607.ps1
  line 27 throws `You cannot call a method on a null-valued
  expression` when the `*TDGuard*` filter also matches the
  `ExcelTDGuard` data folder (Get-FileHash on a directory returns
  null). The jar line still prints with the correct hash; the
  script's counts above were read from the log, not from that line.

### Boot B — EternalTD PRESENT — 15:56:38, pid 20340

EternalTD replicated exactly as the TD probe placed it: jar (SHA-256
`3e0a14bacd31d6ea3d4c57fbbea6a89963d38790ba40134f6255d7eab8180c48` — the
scope's installed-bytes hash) + live pre-seed `config.yml` + the six
content-import zips in `plugins/EternalTD/imports/`.

- `Done (23.320s)!`
- Enabling line (line 495): `[ExcelTDGuard] Enabling ExcelTDGuard v0.1.1`
  — count **exactly 1**; enabled line 496 identical in shape to Boot A2.
- **Softdepend ordering proven:** `[EternalTD] Enabling EternalTD v1.7.10`
  at line 403, BEFORE ExcelTDGuard at line 495.
- **SEVERE count: 0** for the whole boot, including EternalTD's
  first-boot blueprint conversion and content imports.
- `snapshots.yml` created (12 B, content `players: {}`) by the
  on-disable save at the graceful stop of Boot A2 and read back intact
  on Boot B — the designed path (the store saves on mutation and on
  disable; with zero players no snapshot can be taken client-less).
- RCON: `list` 0 players; status/reload identical to Boot A2.

### Boot C — RESTORED found state — 15:59:49, pid 31124 (left running)

- `Done (23.419s)!`, **SEVERE 0**, ExcelTDGuard mentions in log: **0**,
  EternalTD mentions: **0**, RCON `list`: 0 players. This is the state
  the mirror was found in (running).

## Client-less rig checks — 23 pass / 0 fail

| # | Check | A2 (absent) | B (present) | C (restored) |
|---|---|---|---|---|
| 1 | Boot reaches `Done (...)` | PASS (24.258s) | PASS (23.320s) | PASS (23.419s) |
| 2 | `Enabling ExcelTDGuard v0.1.1` exactly once | PASS (1) | PASS (1) | PASS (0, restored) |
| 3 | `ExcelTDGuard enabled:` line w/ probe defaults | PASS | PASS | — |
| 4 | SEVERE count = 0 (whole boot) | PASS (0) | PASS (0) | PASS (0) |
| 5 | `/exceltdguard status` via RCON | PASS | PASS | — |
| 6 | `/exceltdguard reload` via RCON | PASS | PASS | — |
| 7 | Config/snapshot file creation path | PASS (config 3,012 B, guard key 200) | PASS (snapshots.yml 12 B) | — |
| 8 | Loads with EternalTD absent / present per scope | PASS (idles) | PASS (after ETD) | — |
| 9 | Softdepend ordering (ETD before TDGuard) | — | PASS (403 < 495) | — |
| 10 | `list` = 0 players | PASS | PASS | PASS |
| 11 | Post-run census identical to pre-run | — | — | PASS (diff empty) |

Counts: A2 = 8, B = 9, C/restore = 6; total **23 pass / 0 fail**.
(The failed Boot A is recorded as the incident above, not as a check
against the final candidate.)

NOT run (need a client/bot, outside this task's client-less scope):
the in-client session checks (enter TD, drain food, quit → restored;
move at match start without touching ground → no flight; creative
control → untouched). Per BUILD-RECORD.md and the D122 ship-it rule
these are the post-install proof, not a gate on this load proof.

## Mirror restoration — CONFIRMED

- Stopped gracefully (RCON `stop`, 0 players) after Boot B; removed:
  `plugins/ExcelTDGuard-0.1.1.jar`, `plugins/ExcelTDGuard/`,
  `plugins/EternalTD-1.7.10.jar`, `plugins/EternalTD/`,
  `world/dimensions/minecraft/etd_spawn/`, plus this rig's Boot B
  by-products (the `eternaltd_blueprint_conversion OUTDATED` /
  `upgraded` folders and the FreeMinecraftModels
  `models/EternalTD default towers` folder, both created by the
  Boot B import at 15:57). Kept (0.1.0 precedent): the six MagmaCore
  `eternaltd-*.json` import manifests — Boot B re-derived them
  byte-identically from the same zips; ResourcePackManager/FMM-output
  EternalTD files are dated Nov 15 — pre-existing, untouched.
- Post-run census diff vs the pre-run snapshot: **jar census,
  dimensions, and server-root listings identical** (diff empty;
  only timestamp and the new java pid differ). Post snapshot:
  `rig/snapshot-post.txt`.
- Mirror left RUNNING in its found state (Boot C, pid 31124, 0 players),
  exactly as found. Rig scripts + command files used are in `rig/`
  beside this report's build folder and on the mirror under
  `stage-tdguard-r607\`.

## Verdict

**LOAD PROOF PASS.** ExcelTDGuard 0.1.1 loads clean on the mirror with
EternalTD absent and present: enabling line exactly once per boot,
SEVERE 0 on every boot, softdepend ordering proven, console
status/reload correct, config + snapshot file paths verified.
Checks: **23 pass / 0 fail** (client-less subset). The invalid-plugin.yml
incident in the first candidate jar was caught by this rig, fixed in
source with a regression pin, and the fixed jar re-proved on all
three boots.
