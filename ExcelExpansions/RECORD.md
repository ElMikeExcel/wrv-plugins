# RECORD — ExcelExpansions 0.1.4 (auto-release for ladder packs) — BUILD part (1)
Item: P-EXCELEXPANSIONS-AUTO-RELEASE-20261203
Lane: WRV worker, Board Supervisor run 1475. Claim handle verified at
start: drop-1796336262481.json / board-supervisor / run 1475 /
CLAIMED 2026-12-03T22:22:50Z. PC quiet: active=false.
Venue: MIRROR (closes the test; no live re-run).

## Verdict: BUILT + PROVEN ON MIRROR + PACKET READY (not filed in
## MANIFEST by this lane — the Supervisor files; no install by this lane)

## Live premise (fresh, Dec 3, 2026 22:24 UTC, bridge/chisel, no fallback)
- Live jar ExcelExpansions-0.1.3.jar: 68,624 B / 33c967bff78d5d727acf8a746e6cd377d127f8a3eb37cc4a7c61dd7ee652ebed
- Live config.yml: 4,886 B / 5dfc40f816f412cb47ea6f7b1f00e2e20a41441baf93fd2f1df7ef7e0c6fc698
- Live release-state.txt: 2,517 B / 20fdf15a469c733390fe80a00927ae40f6be2aa327f14cb813ca7972803d5fd9 (8 released: M-02, M-06, M-08, M-11, M-12, M-25, M-26, M-30)
- Live level-store.txt: 2,245 B / a6bfbd20ba404e73a0a36e8df9ec7b9f8cc70c56bb16e6de132aa5a56af3416c
Full table: RECEIPTS.md (8a724f886daf303be48f6e455855c85e1807251bbbef8aa8f0efa7b19cc0000c)

## What 0.1.4 changes (only this)
1. AUTO-RELEASE: ReleaseService.autoRelease(row, state, pluginsDir, now)
   + ReleaseService.autoReleasable(row, ladder) = dynamic AND
   non-seasonal AND row id present in watcher.dynamic-floors. Host
   proposerTick: a fresh RELEASE proposal that is autoReleasable (and
   release.auto-release=true, the settled config value) is flipped +
   state-advanced in the SAME tick, no token, no tap. One headline
   proposal per tick (existing rule) = one auto-release per evaluation
   cycle, storyline order (proposer iterates the manifest in order).
   releasedBy = "auto-release <date> (ExcelExpansions 0.1.4; Mike
   Dec 3 2026 ruling - DUE ladder pack, no tap)"; state note + log line
   name the automatic follow-ons: beacon sync verification + What's
   New (in-game + website) + Guide note + player announcement.
   Flip failure = FLIP_FAILED, row stays proposed, tap card delivered
   as fallback. Fixed-band, seasonal, and retirement proposals are
   never auto-released (autoReleasable false; tested).
2. Status-header cosmetic fix: the hardcoded literal "ExcelExpansions
   0.1.2" (ExcelExpansions.java status command) now reads 0.1.4 and
   "auto-release ON for ladder packs (Mike Dec 3 2026), tap for all
   other packs" (was "NO auto-release (Mike tap only)").
3. plugin.yml 0.1.4; config settled = live bytes + release.auto-release:
   true (set false = full revert to tap-only).

## Candidate
- ExcelExpansions-0.1.4.jar: 69,733 B / 0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca
  Build EXC-EXPANSIONS-0.1.4-WRV-20261203-01; deterministic (2 builds identical).
- config.yml.settled: 5,236 B / aad8aea66e34c2192402d6bdd7539c768dfc087716ba69990a813fd998754d3a

## Tests: 146/146 PASS, 0 FAIL lines
WatcherTest 60/60, ReleaseTest 41/41, MirrorProof 7/7, LadderTest
23/23, AutoReleaseTest 15/15 (autoReleasable scope incl. M-12/seasonal/
fixed negatives; DUE-at-35 proposal -> autoRelease RELEASED with no
tap; every M-03 content file flipped; double-release ALREADY_RELEASED;
no-proposal REJECTED; flip failure stays proposed).
Files: build/TEST-RESULTS-014.txt, MIRROR-PROOF-014.txt,
LADDER-TEST-RESULTS-014.txt, AUTORELEASE-TEST-RESULTS-014.txt.

## Mirror proof (MIRROR — PC wrv-testserver; refresh source: Dec 3,
## 2026 live pull above; mirror pre-state jar = live 0.1.3 hash;
## candidate hash verified on PC before every boot; SEVERE 0 both)
- Boot A (roster HLK 25/25, live release-state): enable line
  "ExcelExpansions 0.1.4: 57 manifest rows loaded ... per-pack dynamic
  floors: M-03=35 ... M-28=120"; NO proposal, NO auto-release;
  catacombs_lair.yml first line stays "isEnabled: false"; M-03 absent
  from post-boot release-state.
- Boot B (roster HLK 35/40): log line verbatim —
  "AUTO-RELEASE M-03 The Catacombs - 2 of 2 active person(s) in band
  (dynamic floor 35 for M-03) | The Catacombs auto-released by
  auto-release 2026-12-03 (ExcelExpansions 0.1.4; Mike Dec 3 2026
  ruling - DUE ladder pack, no tap) | automatic follow-ons owed:
  beacon sync verification + Whats New (in-game + website) + Guide
  note + player announcement"
  + "AUTO-RELEASE flip EliteMobs/content_packages/catacombs_lair.yml
  - FLIPPED (isEnabled -> true)"; post-boot state M-03|released with
  releasedBy auto-release (evidence-B-release-state.txt:
  b9f5261c5c630e8c924af92b1c607a37954b55a319451cf1ebc1e6a53dd12594);
  catacombs first line "isEnabled: true".
- Restore: mirror restored byte-identical (restore-log.txt: every EE
  data file + jar match=True, catacombs match=True, 0 .held files).
Evidence: mirror-stage/{stage,boot-A,boot-B,restore,all}-log.txt,
evidence-{A,B}-release-state.txt. NOTE: the bridge `run` that launched
the boots timed out at 120 s mid-operation; per the no-refire rule it
was NOT re-run — completion was verified by read-back of the PC logs
(all-boots end + restore verified), which is the evidence above.

## Packet (ready for the Supervisor to file in MANIFEST)
packet-014/INSTALL-PACKET.md: 5,312 B / SHA-256 a97378e2797b78470b374ed75fbe670cb1eecd63085ff2700a39bc96985c6fed
Lint: 5311 B / max line 73 / non-ASCII 0 (P3 PASS)
packet-014/ also carries the candidate jar + config.yml.settled
(hashes above). Pointer stub for MANIFEST: "PENDING - ExcelExpansions
0.1.4 (auto-release for ladder packs) - Dec 3, 2026", packet path
~/workspace/excelexpansions-autorelease-20261203/packet-014/INSTALL-PACKET.md,
live-jar gate 0.1.3 68,624 B / 33c967bf...

## INTERIM RULE (in the packet, README-014.md, and the build design)
Until 0.1.4 installs, a DUE pack (incl. M-03 at the Dec 4 re-check,
gate 35) is released by the fleet manually without asking Mike.

## Follow-ons fired (D228)
1. Post-install verification of 0.1.4 (live enable line, status header
   reads 0.1.4, config hash, first tick behavior).
2. First-auto-release surfaces package (beacon sync verification +
   What's New both surfaces + Guide note + player announcement) when
   the first live AUTO-RELEASE line appears.
3. Records publication: 0.1.4 records package to wrv-plugins as an
   OPEN DRAFT PR via Homebase native git (this lane staged the package
   in records-package/; no GitHub push from this seat).
Drop files are named in the lane's return to the Supervisor.
