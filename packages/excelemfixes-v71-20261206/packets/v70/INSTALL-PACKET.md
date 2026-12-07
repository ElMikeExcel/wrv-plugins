# INSTALL PACKET — ExcelEMFixes v70 — final endgame bands (M-27 Diamond 100-200, M-28 120-140, M-29 140-180)

- Item: P-ROAD-AUDIT-D3-VAMPIRE-BAND-20261204
- Claim handle: drop-1796462686753.json, claimer board-supervisor,
  run 1584 (claimed 2026-12-05T09:25:17Z) — RE-BASED BUILD lane.
  This packet supersedes the gated v65 packet (live premise
  false, G1; record ~/workspace/board-r1584-wave/
  V65-BUILD-RECORD.md §5). DO NOT INSTALL the v65 packet.
- Lint: 4277 B / max line 129 / non-ASCII 41 (pre-stamp count)
- Version-scheme: PASS (packet_version_check.py, Dec 5, 2026 —
  ExcelEMFixes candidate v70 is a plain v-number)

## PENDING — ExcelEMFixes v70 (final endgame bands: M-27 Diamond 100-200, M-28 assert 120-140, M-29 Binder 140-180) — Dec 5, 2026

- **Packet:** ~/workspace/board-r1584-wave/packet-v70/INSTALL-PACKET.md
- **Live-premise receipts:** see RECEIPTS.md in this folder:
  fresh bridge pull Dec 5, 2026 09:27Z of the live jar
  (1,359,085 B / 216d59dc…) and its bundled
  expansions-releases.yml entry (58,741 B / e52ee133…).
- **Candidate:** ExcelEMFixes v70 —
  ~/workspace/board-r1584-wave/packet-v70/ExcelEMFixes-v70.jar
  = 1,369,951 B / SHA-256
  14b1a61dc179aa1dcae786ac49aa367db76d054129b3535a51764ea6f5d04c12;
  built from ~/workspace/board-r1584-wave/build-emfixes-v70-rebased
  (copy of the v69-rebased tree); build x2 byte-identical.
  Tests: main run-tests.sh TOTAL 2915 passed, 0 failed;
  expansions suite 197 passed, 0 failed (WatcherTest 60,
  FixedBandAutoReleaseTest 29, ReconcileTest included,
  MigrationTest included); eliteladder 278/0; guildgate,
  rewardguard, seallog, shareddungeonloot suites exit 0;
  sealalerts 24/28 — the 4 failures are the known seat
  loopback environment fault (WebhookSenderTest HTTP receives
  no bytes in this seat; pins 39117-39121 verified intact;
  same 4 recorded on the untouched v66 re-base; module
  untouched by this build).
- **Live-jar gate (STOP on mismatch):** live
  plugins/ExcelEMFixes-v69.jar = 1,359,085 B /
  216d59dcead6e64bdae71bd75eba24ee67d734dedfa957a32a5e1233f6ca1e2a
  — sourced from the fresh pull in RECEIPTS.md; the install
  gate re-pulls and re-hashes fresh.
- **Scope:** jar swap ONLY. Changes vs live v69: (1) bundled
  expansions-releases.yml = the LIVE bundled entry with only
  the M-27/M-28/M-29 band blocks edited (M-27 band_max
  150 -> 200; M-28 band_min/max null -> 120/140 asserted;
  M-29 band_min/max 100/150 -> 140/180; band source/note/
  text/trigger strings per Mike's Dec 5, 2026 rulings) —
  new entry 59,793 B / 3c3f869b… (full hash in RECEIPTS.md);
  storyline order + M-43 text from live preserved.
  (2) Proposer sources Watcher.java (M-29 floor 100 -> 140,
  verdict strings 140-180) + ReleaseService.java (band
  comments), staged copies dropped in after base-identity
  verification (RECEIPTS.md). (3) Version stamps v69 -> v70
  (plugin.yml, ExcelEMFixes.VERSION, build.sh OUT).
  (4) Bundled config.yml line 2861 comment only: M-27
  Diamond (100-150) -> (100-200). NO live config change
  (watcher.dynamic-floors M-28 = 120 already live). NO
  data/state change. No other pack's band changes.
- **Gates:** BACKUP FIRST + cap-at-6 (name prunees; never the
  Daily newest or the two newest manuals); marker discipline
  with re-checks before Shut Down and before Start;
  emptiness `list` = 0/10 twice; live-jar provenance gate
  re-hashes the fresh download.
- **Boot verify:** ExcelEMFixes v70 enable lines clean;
  expansions module loads the bundled releases data (M-27
  100/200, M-28 120/140, M-29 140/180 readable in the
  proposer's row dump); guild LOCKED count as live;
  SEVERE 0 attributable. Marker: the packet folder's
  INSTALLED.txt.
- **Same-pass surfaces:** in-game text (Guide, menus,
  What's New) for these bands is already INSTALLED as the
  Dec 5, 2026 TEXT entry (MANIFEST); website pair already
  published per FINAL-BANDS-RECORD.md /
  DIAMOND-AMENDMENT-RECORD.md in ~/workspace/board-r1584-wave/.
  Nothing further owed by this packet.
- **Proof owed after install:** proposer verdict line for
  M-29 naming the asserted band 140-180 on the next watcher
  tick; M-28 row evaluable at floor 120; M-27 row readable
  as band 100-200 with floor 100 (release timing unchanged).
  No player proof (data-only change).
- **Publication claim:** n/a — no push made by the build lane.
