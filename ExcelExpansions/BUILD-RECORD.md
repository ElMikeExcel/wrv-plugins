# BUILD RECORD — ExcelExpansions 0.1.2 (person-merged ACTIVE counting)
Item: P-EXCELEXPANSIONS-012-PRIORITY-20261201 (Mike escalation Dec 1, 2026, 3:26 PM CT)
Lane: WRV worker (board supervisor dispatch). Date: Dec 1, 2026.
Base: the 0.1.1 tree in ~/workspace/excelexpansions-011-build-20261114/
(a build of 0.1.2 already existed in this folder from an earlier lane
pass — jar, 98 tests, harness proof — and was verified, completed,
and extended by this lane: +3 tests, live G1 receipts, a REAL mirror
boot, the settled config, the packet, and this filing.)

## Live premise (researched first, same-day G1 pulls — RECEIPTS.md)
- Live jar: plugins/ExcelExpansions-0.1.1.jar — 61,736 B /
  SHA-256 b9d26233fbef56520b4d9bd8d200093d85fa103e7ae51d17b50b729f9749ba91
  (pulled via bridge router Dec 1, 2026 ~4:12 PM CT; = 0.1.1 candidate
  of record). Live config: 3,062 B / 023a0f7b… with dynamic-floor "25"
  (live) and active-floor 3. Release-state: 7 released rows (M-02,
  M-30, M-06, M-08, M-11, M-25, M-26). Level store v1: Jester HLK 25,
  Marvin HLK 25. Full receipts: RECEIPTS.md (1,639 B / 81619b43…).

## What 0.1.2 changes (and only this)
- ACTIVE counts PERSONS, not accounts (Mike, Nov 30, 2026 FINAL):
  accounts mapped in the config persons block merge — window minutes
  SUM, band signal = MAX HighestLevelKilled, lastPlayed = latest.
- ACTIVE = played within 14 days (336h) AND >6 hours (>360 min,
  strict) of play inside the window, accrued per account from Bukkit
  Statistic.PLAY_ONE_MINUTE deltas in the level store (v2 format;
  v1 files load unchanged, minutes start at 0).
- Excluded by name/person: Mike (both accounts) and Rylie.
- Guard: watcher.active-floor 3 -> 2. Majority unchanged: strict,
  in_band x 2 > active_count. Dynamic floor stays 25 (live config
  value, preserved in the settled config). Releases stay Mike-tap
  only, one pack at a time — 0.1.2 auto-releases nothing.

## Candidate jar
- ExcelExpansions-0.1.2.jar — 67,021 B /
  SHA-256 38fee0cd0ec1b96204d74ccb4847686b42c38aa74e3d9fbd7c59c2ce57e4c158
  Build EXC-EXPANSIONS-0.1.2-WRV-20261201-01. Deterministic: two
  consecutive build.sh runs byte-identical (cmp clean, this lane).

## Tests — 101 PASS / 0 FAIL (TEST-RESULTS-012.txt)
WatcherTest 60/60 + ReleaseTest 41/41. Required coverage, all PASS:
person merge (2 accounts = 1 person, 200+200 min, level max);
Mike/Rylie exclusion (incl. by-name-only); >6h strict edge (360 no /
361 yes); 14-day window edges (336h in / 336h+1m out; 15d excluded);
guard=2 (1 active blocks; 2 active can go DUE); strict-majority
edges (2/2 DUE, 2/3 DUE, 2/4 NOT DUE, 3/4 DUE); guard=2 with the
real roster proposing M-03 (harness MIRROR-PROOF-012.txt 7/7 +
the real mirror boot below).

## Mirror proof — REAL BOOT (MIRROR-PROOF-BOOT-012.md)
PC test-server mirror, two boots, mirror restored byte-identical
after (hashes verified; 0 .held files; live server never touched):
- Boot 1: clean enable (57 rows, floor 25, SEVERE n/a) — no proposal,
  correctly: the store refresh overwrote fixture HLKs with the
  mirror's own stale EM DB values (Jester 22 / Marvin 23 < 25).
- Boot 2 (EM source isolated via an absent em-db-path — the designed
  fallback): enable line "ExcelExpansions 0.1.2: 57 manifest rows
  loaded; level store: 6 players; release state: 8 rows off initial;
  dynamic floor: 25"; Done (23.719s); SEVERE 0; and at +66s:
  "PROPOSAL RELEASE M-03 The Catacombs - 2 of 2 active person(s) in
  band" — M-03 left in state PROPOSED, not released. Per Mike's
  Dec 1, 4:05 PM mirror-first rule this closes the test; no live run.

## Filed
- Packet: packet-012/INSTALL-PACKET.md (3,878 B; P3 lint 3859 B /
  max line 75 / non-ASCII 5) with the candidate jar + settled config
  (3,811 B / 194929b1… — live config bytes + 0.1.2 watcher changes,
  floor "25" preserved) in packet-012/.
- MANIFEST: exactly ONE PENDING pointer stub (1,312 B) —
  "## PENDING — ExcelExpansions 0.1.2 (person-merged ACTIVE counting,
  guard 3 -> 2) — Dec 1, 2026" in ~/workspace/wrv-install-queue/MANIFEST.md.
  The FAILSAFE installs; this lane installed nothing, touched no panel.
- No GitHub publication this lane (nothing published; a records
  package, if wanted, rides the post-install surfaces follow-on).

## Surfaces staged (not placed) — surfaces/INDEX.md
What's New website draft, What's New in-game draft, README-012 Q&A,
Guide note. Tips + menus: no-change verdicts in the index.

## Follow-on fired (D228)
drop-1796163896200.json — post-install surfaces placement + the
proof-owed check (first live PROPOSAL after the roster banks >6h
post-install; expected M-03; no release without Mike's tap).

## Known behavior (named, by design)
The live v1 level store has no window minutes, so ACTIVE counting
starts accruing at install: the first dynamic proposal can only
appear after Jester + Marvin each bank >6 in-window hours post-install
(the resetting window can only under-count, never over-count). The
packet names this so the install window does not "fix" it.
