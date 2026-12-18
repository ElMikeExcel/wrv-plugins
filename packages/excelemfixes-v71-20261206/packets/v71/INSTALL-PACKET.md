# INSTALL PACKET — ExcelEMFixes v71 — Goblin Kingdom (M-11) band 1-10 asserted

- Item: P-GOBLIN-BAND-ASSERT-20261206
- Claim handle: drop-1796585242257.json, claimer board-dispatcher,
  run board-dispatcher-20261206-1327 (claimed 2026-12-06T19:28:26Z).
- Authority: Mike ruling Dec 6, 2026, 1:27 PM CT (Minecraft chat) —
  the Roadmap's authored quest levels 1-10 are adopted as Goblin
  Kingdom's official band. Evidence:
  ~/workspace/duet-tests/teleporter-census-rebuilt-by-duet.md

## PENDING — ExcelEMFixes v71 (Goblin Kingdom M-11 band 1-10 asserted) — Dec 6, 2026

- **Packet:** ~/workspace/goblin-band-assert-20261206/packet-v71/INSTALL-PACKET.md
- **Live-premise receipts:** see RECEIPTS.md in this folder:
  fresh bridge pull Dec 6, 2026 19:31Z of the live jar
  ExcelEMFixes-v70.jar (1,369,951 B / 14b1a61d…) and its bundled
  expansions-releases.yml entry (59,793 B / 3c3f869b…) — both
  EXACT matches to the installed v70 record.
- **Candidate:** ExcelEMFixes v71 —
  ~/workspace/goblin-band-assert-20261206/packet-v71/ExcelEMFixes-v71.jar
  = 1,369,989 B / SHA-256
  586941d3342e2ba39707ed1eb6741b0c3a41569e2c3fd0ec6bab94a011c424a8;
  built from ~/workspace/goblin-band-assert-20261206/build-emfixes-v71
  (copy of the v70-rebased tree); build x2 byte-identical.
  Tests: main run-tests.sh TOTAL 2915 passed, 0 failed;
  expansions suite 201 passed, 0 failed (WatcherTest 60,
  FixedBandAutoReleaseTest 33 incl. 4 new M-11 checks,
  ReconcileTest + MigrationTest included); eliteladder 278/0;
  guildgate, rewardguard, seallog, shareddungeonloot suites
  exit 0; sealalerts 24/28 — the 4 failures are the known seat
  loopback environment fault (WebhookSenderTest HTTP receives
  no bytes in this seat; same 4 recorded on the untouched v66
  and v70 builds; module untouched by this build).
- **Live-jar gate (STOP on mismatch):** live
  plugins/ExcelEMFixes-v70.jar = 1,369,951 B /
  14b1a61dc179aa1dcae786ac49aa367db76d054129b3535a51764ea6f5d04c12
  — sourced from the fresh pull in RECEIPTS.md; the install
  gate re-pulls and re-hashes fresh.
- **Scope:** jar swap ONLY. Changes vs live v70: (1) bundled
  expansions-releases.yml = the LIVE bundled entry with only
  the M-11 Goblin Kingdom block edited (5 lines): band_min
  null -> 1, band_max null -> 10, band_source now cites the
  ruling ("asserted band 1-10: Mike ruling Dec 6, 2026 - the
  Roadmap's authored quest levels 1-10 adopted as the pack's
  band"), band_text + trigger_text aligned, header comment
  updated — new entry 60,008 B / c5943741… (full hash in
  RECEIPTS.md). No other pack's data changes. (2) Version
  stamps v70 -> v71 (plugin.yml, ExcelEMFixes.VERSION,
  build.sh OUT, version-pinning tests). (3) Expansions test
  updates only (WatcherTest M-11 assertion flipped to
  asserted 1-10; FixedBandAutoReleaseTest M-11 checks) —
  tests are not bundled in the jar. NO code change, NO live
  config change, NO data/state change.
- **Behavior note:** M-11 is already released/live; the
  watcher now evaluates it against floor 1 instead of
  NOT_EVALUABLE. M-11 is NOT in the fixed-band auto-release
  named set (M-24/M-27/M-29) — it keeps the tap path,
  asserted by test. The live teleporter label already reads
  "Lvls 1-10 (quest chain)" — no player-facing change.
- **Gates:** BACKUP FIRST + cap-at-6 (name prunees; never the
  Daily newest or the two newest manuals); marker discipline
  with re-checks before Shut Down and before Start;
  emptiness `list` = 0/10 twice; live-jar provenance gate
  re-hashes the fresh download.
- **Boot verify:** ExcelEMFixes v71 enable lines clean;
  expansions module loads the bundled releases data (M-11
  readable as band 1/10 in the proposer's row dump); guild
  LOCKED count as live; SEVERE 0 attributable. Marker: the
  packet folder's INSTALLED.txt.
- **Same-pass surfaces:** Roadmap band line, Duet band table
  and teleporter census updated by the build lane (census
  9 of 9, UNKNOWN closed); Guide/website checked by the build
  lane — see the lane REPORT.md. Nothing further owed by
  this packet.
- **Proof owed after install:** proposer/watcher row dump or
  verdict line for M-11 naming band 1-10 (floor 1) on the
  next watcher tick. No player proof (data-only change).
- **Publication claim:** n/a — no push made by the build lane.
