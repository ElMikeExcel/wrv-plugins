# INSTALL PACKET — ExcelExpansions 0.1.2 (person-merged ACTIVE counting)
Lint: 3859 B / max line 75 / non-ASCII 5
Item: P-EXCELEXPANSIONS-012-PRIORITY-20261201 (Mike escalation Dec 1, 2026)

## What changes
- Jar swap: ExcelExpansions-0.1.1.jar -> ExcelExpansions-0.1.2.jar.
- Config swap: live config -> filing/config.yml.settled (copy in this
  packet folder), which is the LIVE config bytes plus only: active-floor
  3 -> 2, active-min-hours 6, excluded-persons/names (Mike + Rylie),
  and the persons map. dynamic-floor stays "25" (quoted string).
- Nothing else: level-store.txt and release-state.txt are NOT replaced
  (the 0.1.2 store loader reads the live v1 file; window minutes start
  at 0 and accrue from Bukkit PLAY_ONE_MINUTE samples after install).

## Live-premise receipts (G1)
See RECEIPTS.md in the build folder (path + hash in the MANIFEST stub):
live jar 0.1.1 61,736 B / b9d26233…; live config 3,062 B / 023a0f7b…
with dynamic-floor "25" + active-floor 3; release-state 7 released
rows; level-store v1, Jester + Marvin HLK 25. Pulled Dec 1, 2026 via
the bridge router. Re-pull at window start; STOP on any mismatch.

## Candidate
- ExcelExpansions-0.1.2.jar (this folder): 67,021 B /
  SHA-256 38fee0cd0ec1b96204d74ccb4847686b42c38aa74e3d9fbd7c59c2ce57e4c158
  Build EXC-EXPANSIONS-0.1.2-WRV-20261201-01. Deterministic: two
  consecutive build.sh runs byte-identical (cmp clean).
- config.yml.settled (this folder): 3,811 B /
  SHA-256 194929b17c6b5019ec921b8bc076021cef7196a725518af979f2563059465166

## Tests + proof (script output, build folder)
- TEST-RESULTS-012.txt: WatcherTest RESULT pass=60 fail=0 +
  ReleaseTest RESULT pass=41 fail=0 (101 total). Covers person merge,
  Mike/Rylie exclusion, >6h strict + 336h window edges, guard=2
  (1 active blocks, 2 can go DUE), strict majority 2/4 NOT due /
  3/4 DUE / 2/2 DUE / 2/3 DUE.
- MIRROR-PROOF-BOOT-012.md: real mirror boot (PC test server) —
  PROPOSAL RELEASE M-03 The Catacombs, "2 of 2 active person(s) in
  band", M-03 left proposed (no auto-release), SEVERE 0, mirror
  restored byte-identical. Harness proof MIRROR-PROOF-012.txt 7/7.

## Gates
Marker discipline (re-check before Shut Down + before Start);
BACKUP FIRST + cap-at-6 (name prunees; never the Daily newest or the
two newest manuals); emptiness list = 0 twice. In-place .bak copies:
live jar -> ExcelExpansions-0.1.1.jar.bak-011, live config ->
config.yml.bak-20261201-ee012 before either swap.

## Boot verify (script lines)
- Log line: "ExcelExpansions 0.1.2: 57 manifest rows loaded" and
  "dynamic floor: 25" (grep latest.log).
- SEVERE 0 attributable; guild state unchanged.
- /excelexpansions status answers version 0.1.2.
Marker: ~/workspace/excelexpansions-012-build-20261201/INSTALLED.txt

## Known behavior to name at close-out
The live v1 level store carries no window minutes, so nobody counts
as ACTIVE until they bank >6 hours of play AFTER the install (the
counter can only under-count, never over-count). The first dynamic
proposal (expected M-03 Catacombs) therefore lands only after Jester
+ Marvin accrue in-window hours post-install. This is by design in
the 0.1.2 build record; do not "fix" it in the window.

## Same-pass surfaces
Staged in the build folder surfaces/ (INDEX.md): What's New website
+ in-game drafts, README-012 Q&A, Guide note. Tips + menus: no-change
verdicts recorded in the index. Placement is the post-install
surfaces leg (D228 drop filed by the build lane).
Beacon-sync: NOT APPLICABLE — this packet flips no pack's state; it
changes only how the watcher counts. No release happens at install.

## Proof owed after install
Supervisor self-test (mirror-first rule already discharged the
watcher proof on the mirror; no live re-run): after the roster banks
>6h post-install, confirm the first PROPOSAL line in the live log
names M-03 and that no pack released without a tap.
