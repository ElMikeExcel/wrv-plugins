# ExcelTDGuard 0.1.1 — BUILD RECORD

Built Thu Nov 19, 2026, by board supervisor run 607 worker W4, per
`~/workspace/marvin-triage-20261119/TRIAGE-RECORD.md` (11,401 B /
SHA-256 `4892feaa…` — verified present at build start) — Marvin's
Nov 19 Bugs 2 + 3, one build. STAGED ONLY — not filed to MANIFEST,
not installed, live server and panel untouched.

## Diagnosis (from source, not from the session record alone)

**Bug 2 — hunger stays depleted after a match / `/etd quit`.**
Root cause found in source: 0.1.0 restores only on a TD → non-TD
world crossing, but `/etd quit` and match end teleport the player
from a session clone to the HUB (`etd_spawn`) — and the hub IS a
TD world (probe PROBE-RESULT.md §4.6: "quit lands the player
back in the HUB (etd_spawn, 0,65,0), not the overworld"; SCOPE.md
§6: "TD→TD crossings are no-ops; the final hub→overworld crossing
restores"). So at quit/match end no restore ever fired; the player
sat in the hub with food still depleted, exactly as Marvin
reported. The fix lives in **TDGuard** — no EternalTD change.

**Bug 3 — flying at match start if the player moves before
touching ground.** Root cause found in source: EternalTD's
`GameInventory.equipPlayer`, called on every session entry,
unconditionally runs setFlySpeed(0.3) → setAllowFlight(true) →
setFlying(true) (SCOPE.md §1 #5) — every player starts every
match already flying. SCOPE §9 says denying flight *inside* TD
is a Mike design decision, not a fix for this custody plugin —
but the bounded behaviour the triage orders ("suppress flight on
TD match entry until grounded") is implementable in **TDGuard**
without denying in-session flight as a standing state: force
flying off each tick until the player touches ground, then stop.
After grounding, EternalTD's own `setPreventFlyToggle(true)`
keeps the player grounded — the steady-state session behaviour
Marvin describes ("only happens if you never touch the ground").
No MagmaGuy-side EternalTD change is needed for this fix, and
none is requested. Residual boundary, stated plainly: the guard
does not police flight later in a match; if a live proof ever
shows flight returning mid-match after grounding, that is an
EternalTD-side matter for the MagmaGuy route, not this build.

## What it is (0.1.1 changes over 0.1.0)

- **Session boundary (Bug 2):** crossings are now classified by
  kind — OUTSIDE / HUB / SESSION (`TDPredicate.isHubWorld` /
  `isSessionWorld`: the hub is the exact-match `etd_spawn`, a
  session clone is TD-by-prefix but not the hub). The new pure
  transition `TransitionLogic.onWorldCrossing` replaces the
  boolean crossing in production: session-clone → hub RESTORES
  the food trio exactly at session end (match end / `/etd quit`);
  hub → session-clone SNAPSHOTS when none is held, so a second
  match after a session-end restore gets a fresh pre-session
  snapshot; session → session RESTORES then re-snapshots (direct
  session hop). The disconnect-residue rule survives: a snapshot
  is never overwritten while one is held, so re-entry keeps the
  ORIGINAL pre-TD state. The legacy boolean `onCrossing` is kept
  only for its historical pins and is marked legacy in code.
- **Entry flight guard (Bug 3):** on every entry into a session
  clone, when the held snapshot had allowFlight=false, the player
  is SURVIVAL/ADVENTURE, and they hold no keep-flight permission
  (`FlightDecision.suppressOnSessionEntry`), a repeating task
  forces `setFlying(false)` every tick until the player is on
  ground, leaves the session clone, logs out, or the window
  expires (default 200 ticks = 10 s, new config key
  `entry-flight-guard-max-ticks`, clamped [20, 1200]). Only
  `setFlying(false)` is forced — `allowFlight` is left as
  EternalTD set it, so the guard never rewrites the session's
  own flight state. The sweep reconciles missed entries the same
  way. Guard tasks are tracked per player, cancelled on disable,
  and an old guard's expiry never cancels a newer guard.
- **Shape:** 9 main classes, 1,565 lines of Java (src + tests).
  New: `TransitionLogic.WorldKind` + `CrossingAction`,
  `TDPredicate` hub/session kinds,
  `FlightDecision.suppressOnSessionEntry`,
  `TDGuardSettings.entryFlightGuardMaxTicks`.
  `plugin.yml` version 0.1.1; `config.yml` gains the guard key.

## Base gate — 0.1.0 rebuilt byte-identical first

Before any 0.1.1 edit, the copied 0.1.0 tree was rebuilt
unmodified: `ExcelTDGuard-0.1.0.jar` — **29,983 bytes**,
SHA-256 `738aae7f35bf05ae5411cd0ecb61635fbb6f641ea0afe6326e3be4b0eabb742e`
— byte-identical to the 0.1.0 BUILD-RECORD (three-way: build 1 =
build 2 = clean-room in the 0.1.0 record; this run's rebuild
matches the same hash).

## Unit tests (plain JVM, house Check harness)

**159 checks, 0 failures** — new suite `SessionBoundaryTest`
(42 checks) plus the 0.1.0 suites (116 checks, including the
relabelled legacy crossing pins) plus one new YAML-safety pin
(see the rig incident below).

| Suite | Checks | Pins |
|---|---|---|
| SnapshotTest | 22 | unchanged from 0.1.0 |
| TDPredicateTest | 16 | unchanged from 0.1.0 |
| TransitionLogicTest | 26 | legacy boolean pins kept, TD→TD rows relabelled LEGACY 0.1.0 (production now uses onWorldCrossing) |
| FlightDecisionTest | 18 | unchanged from 0.1.0 |
| TDGuardSettingsTest | 21 | + guard default 200, guard clamps 20 / 1200 |
| PluginYmlGuardTest | 14 | version pin 0.1.1, guard-key pin, + YAML plain-scalar safety pin (no description value contains ": " — added after the rig caught an invalid plugin.yml, see below) |
| SessionBoundaryTest | 42 | hub/session kinds (12), kind crossing table incl. two-match scripted sequence (24), entry-guard decision table (8) — incl. the two Bug pins: session→hub RESTORES, survival no-pre-flight gets the guard |

One test failure was caught and fixed during the build: the
first `onWorldCrossing` draft early-returned NOOP on any
same-kind crossing, which swallowed session→session hops
(2 FAILs); the fix exempts SESSION→SESSION from the early
return. Full test output: run `./run-tests.sh` in
`src/ExcelTDGuard/`.

## Deterministic build

- Build ID: `ExcelTDGuard-0.1.1` (deterministic jar: fixed entry
  order, fixed timestamp 2026-11-19T00:00:00Z, no manifest —
  house pattern).
- **Double-build: two consecutive builds byte-identical.**
- **Clean-room rebuild from the source zip: byte-identical,
  tests 159/159.** Three-way match (build 1 = build 2 =
  clean-room). (The first candidate jar, SHA-256 `0c81d1d5…`,
  was also double-built and clean-room identical at 158/158
  before the rig caught its invalid plugin.yml; it was
  superseded by the fixed jar above and must not be filed.)
- One compile note (unchanged from 0.1.0): `Player#isOnGround`
  is deprecated in the Paper 26.2 API — compiles with a
  deprecation warning only and remains the ground test the sweep
  and the entry guard need.

## Jar census

The jar contains exactly the 18 compiled class entries (9 classes
+ inner enums, incl. new `TransitionLogic$CrossingAction` and
`TransitionLogic$WorldKind`) plus `plugin.yml` and `config.yml`
(20 entries), and `plugin.yml` parses to the guarded identity
(version 0.1.1, softdepend EternalTD, no hard depend).

## Mirror rig — PASS (23 pass / 0 fail) — full record in RIG-REPORT.md

D122 ship-it needs build-loads-clean-on-mirror + automated tests
pass; both halves are now done (tests 159/159 above; rig below).
Mirror ONLY (`C:\Users\mikeexcel\wrv-testserver\server`, port
25566, RCON 25511) via `ssh -F ~/.ssh/config mike-pc`. Live
server, panel, MANIFEST, backlog, state, and board untouched.

- Found state: the mirror was RUNNING under the sibling
  DeathProtection 0.2.2 rig (java pid 30612, started 3:40:21 PM)
  when this build started. This build did NOT touch it until
  that worker returned (W3.md, 3:46 PM) with its rig complete
  and the mirror left running in found state — then this rig
  ran. Pre-state snapshot (jar census with SHA-256 per jar,
  dimensions, flags) in `rig/snapshot-pre.txt`.
- Boot A2 (EternalTD absent, fixed jar): `Done (24.258s)`;
  `Enabling ExcelTDGuard v0.1.1` exactly once (line 479);
  enabled line with probe defaults, snapshots held: 0; SEVERE 0;
  RCON `/exceltdguard status` + `reload` correct; config.yml
  created (3,012 B) carrying `entry-flight-guard-max-ticks: 200`;
  jar hash on the mirror EXACT vs the candidate.
- Boot B (EternalTD present): `Done (23.320s)`; SEVERE 0;
  `[EternalTD] Enabling EternalTD v1.7.10` (line 403) BEFORE
  `[ExcelTDGuard] Enabling ExcelTDGuard v0.1.1` (line 495) —
  softdepend ordering proven; `snapshots.yml` created (12 B,
  `players: {}`); RCON status/reload correct; 0 players.
- Boot C (restored found state): `Done (23.419s)`; SEVERE 0;
  ExcelTDGuard mentions 0, EternalTD mentions 0; RCON `list` 0
  players. Mirror left RUNNING in found state (java pid 31124).
- Restore verified: post-run jar census IDENTICAL to pre-run
  (89 jars — diff empty); dimensions and server-root listings
  identical after removing this rig's Boot B by-products
  (blueprint-conversion folders + FMM `EternalTD default towers`
  folder, both created by the Boot B import). The MagmaCore
  import manifests Boot B re-derived are byte-identical to the
  found state and were kept (0.1.0 precedent).
- Rig incident (caught, fixed, re-proven): the FIRST candidate
  jar (SHA-256 `0c81d1d5…`, tests 158/158) FAILED to load on
  Boot A — `[ServerMain/ERROR]: [DirectoryProviderSource] Error
  loading plugin: Invalid plugin.yml`, enabling count 0, SEVERE
  0. Cause: the 0.1.1 `plugin.yml` description contained
  "0.1.1: session-end restore" — a colon+space inside a YAML
  plain scalar, which SnakeYAML rejects (verified locally with
  PyYAML: "mapping values are not allowed here", line 6, column
  439). The 158/158 tests had passed because PluginYmlGuardTest
  only did substring checks and never parsed the YAML — a test
  gap. Fix: description now reads "0.1.1 - session-end restore";
  a YAML plain-scalar safety pin was added to
  PluginYmlGuardTest (no description value contains ": ");
  rebuilt jar SHA-256
  `5200f3b1b2aa8cce20de46f8d0bccb1951f96f6d3d8233b82d59673c09ec2c5b`
  (double-build + clean-room identical, tests 159/159), which is
  the jar that passed Boots A2/B/C. The superseded `0c81d1d5…`
  jar was never installed anywhere and must not be filed.
- Client-less rig checks (0.1.0 pattern): the in-client session
  checks (enter TD, drain food, quit → restored; move at match
  start without touching ground → no flight) were NOT run on
  the mirror — they are the post-install proof, run after
  release per D122, never a filing gate.

## G1 live-premise pull — DONE, same-day Nov 19, 3:50 PM CST

Fresh pull via Homebase rclone (method copied from the sibling
W3 pull, proven the same day): live
`ExcelTDGuard-0.1.0.jar` 29,983 B / SHA-256
`738aae7f35bf05ae5411cd0ecb61635fbb6f641ea0afe6326e3be4b0eabb742e`
EXACT vs baseline; live `EternalTD-1.7.10.jar` 4,491,584 B /
SHA-256
`3e0a14bacd31d6ea3d4c57fbbea6a89963d38790ba40134f6255d7eab8180c48`
EXACT vs baseline; live `ExcelTDGuard/config.yml` 2,153 B /
SHA-256
`e4284b1c78b125b60677221ddfdaa077018893dd4a30c98925373e2009c5a3ff`
(0.1.0 shape, no `entry-flight-guard-max-ticks` key — reads as
default 200, as the packet notes). Pulled files in `live-pull/`
beside this record; hashes verified on the PC and again locally
after download. Receipts carried in INSTALL-PACKET.md.

## Artifact (structured evidence)

- Jar: `ExcelTDGuard-0.1.1.jar` — **33,995 bytes**
  SHA-256 `5200f3b1b2aa8cce20de46f8d0bccb1951f96f6d3d8233b82d59673c09ec2c5b`
  MD5 `782b5b0d52a77ae2d68310c211615254`
- Source zip: `ExcelTDGuard-0.1.1-source.zip` — **81,639 bytes**
  SHA-256 `12fdf7b3bcc53341cc5465b7d63fa1bee8c2fc71f5532c5a0214c0718042c083`
  MD5 `32a95e8d9f2c90a484e0800f4bbd5de4`
- Hashes also in `SHA256SUMS` beside this record.
- Source tree: `src/ExcelTDGuard/` (src/, tests/, plugin.yml,
  config.yml, build.sh, run-tests.sh). Rebuild: `./build.sh`;
  tests: `./run-tests.sh`.
- Packet draft: `INSTALL-PACKET.md` beside this record
  (parent seat files; NOT filed to MANIFEST by this build).

## Which side each fix landed on

- Bug 2 (hunger/saturation restore on match end + `/etd quit`):
  **TDGuard-side** (session-boundary restore). No EternalTD
  config or code change. No MagmaGuy message.
- Bug 3 (fly at match start before touching ground):
  **TDGuard-side** (bounded entry flight guard, stops on ground
  contact). No EternalTD config or code change. No MagmaGuy
  message. Neither fix was silently dropped; neither needs a
  MagmaGuy-side change for the triage's required behaviour.

## Not done here (by task instruction)

No MANIFEST filing, no live/panel contact beyond the read-only
G1 pull above, no installs, no purchases, no emails, no
backlog/state/board edits.
Owed downstream (filing chain, parent seat): post-install proof
is Marvin's Test 5B sequence re-run after release (enter at full
hunger, play until hunger drops, quit — food bar back to exactly
full; enter a match, move immediately without touching ground —
no flight; flight state after exit matches pre-entry state);
same-pass surfaces at install time (What's New BOTH + website
pair; Guide held under hibernation). The superseded first
candidate jar (`0c81d1d5…`) must NOT be filed — only the fixed
jar (`5200f3b1…`) is the candidate.
