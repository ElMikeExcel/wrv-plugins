# V70 Re-base Record — BUILT, packet + stub filed PENDING

- Lane: WRV build worker, Board Supervisor run 1584 (v70 re-base lane).
- Claim handle: drop-1796462686753.json, claimer board-supervisor,
  run 1584, item P-ROAD-AUDIT-D3-VAMPIRE-BAND-20261204
  (claimed 2026-12-05T09:25:17Z). Drop read first (found in
  ~/hooks/state/followon-drops/drop-1796462686753.json), stop
  record V65-BUILD-RECORD.md §5 read in full before any action.
- Outcome: **ExcelEMFixes v70 BUILT from the v69 tree, full
  suite run, candidate stamped into the re-issued packet and
  the new MANIFEST PENDING stub. NOT installed — the failsafe
  owns the install.**

## 1. G1 fresh-pull receipt (gate passed, no mismatch)

- Bridge router probe 2026-12-05T09:25Z: all transports UP;
  copy served by chisel, no fallback.
- Live `D:\muse-servers\wrv\plugins\ExcelEMFixes-v69.jar`
  pulled 2026-12-05T09:27Z to
  ~/workspace/board-r1584-wave/v70-live-pull/ExcelEMFixes-v69-live.jar
  = 1,359,085 B / 216d59dcead6e64bdae71bd75eba24ee67d734dedf
  a957a32a5e1233f6ca1e2a — EXACT match to the expected gate.
- Bundled entry extracted from that pull:
  expansions-releases.yml = 58,741 B /
  e52ee1339f047bc284ef3081986bf95dc54478b5ea3b25760ba7018852e6cd74
  — EXACT match to expected. The live bundled entry (not the
  staged-final file) is the base for the band edits.

## 2. Build tree + changes

- Tree: ~/workspace/board-r1584-wave/build-emfixes-v70-rebased
  (copy of ~/workspace/board-r1541-wave/build-emfixes-v69-rebased).
- Releases data: band fields (band_min/band_max/band_source/
  band_note/band_text/trigger_text) for M-27, M-28, M-29
  transferred from the staged file onto the LIVE entry.
  Result: 59,793 B / 3c3f869b68e6c0f5f9f88025696e746b57e063f
  9621082f009c9eb33d88decf3. diff vs the live entry = ONLY
  those three blocks (17 lines); Dec 4 storyline order and
  M-43 text preserved. YAML parse verified.
  (M-27 Diamond 100-200 / M-28 assert 120-140 / M-29 Binder 140-180.)
- Proposer sources: base-identity re-verified BEFORE replacing —
  v69-tree Watcher.java 81bfd418… and ReleaseService.java
  00fea18a… are byte-identical to the fold v62 tree copies
  (the staged files' bases). Staged copies dropped in:
  Watcher.java cccd84d9…, ReleaseService.java 0e81d327…
  (hashes in packet RECEIPTS.md).
- Version stamps v69 -> v70: plugin.yml, ExcelEMFixes.VERSION,
  build.sh OUT=ExcelEMFixes-v70.jar, plus the version-pinning
  tests (BridgeStatusTestMain, TimedEventGuideTest,
  RewardGuardStatusTests, PluginYmlTestMain).
- Config: src/config.yml line 2861 comment only —
  M-27 Diamond League Arena (100-150) -> (100-200).

## 3. Test updates (packet scope + order-driven fixtures)

- FixedBandAutoReleaseTest.java: M-29 assertions 100-150 ->
  140-180, DUE-at-140 / NOT_DUE-at-140/139, floor 140;
  M-27 labels 100-150 -> 100-200; ADDED M-27 band assertion
  (band_min 100 / band_max 200).
- WatcherTest.java: M-29 band assertion -> 140-180.
- One fix attempt used, for assertions the LIVE data order
  invalidated (not band values): WatcherTest "dynamic rows no
  invented band_min" now excludes M-28 (asserted 120-140 by
  ruling) and asserts M-28's band; WatcherTest M-03 strict-
  majority cases now pass the live-order predecessor slugs
  (primis, goblin-kingdom, story-mode-chapter-one, the-oasis —
  verdict before the fix: "phase order blocked by M-06");
  FixedBandAutoReleaseTest's end-to-end fixture now excludes
  M-24 explicitly (in the live order M-24 is phase 3, so the
  old phase<5 fixture pre-released the pack under test).
- Residual noted, out of packet scope: Proposer.java line 34
  still formats a verdict string citing "Mike Dec 3 2026
  100-150 ruling" (the floor value it prints is dynamic and
  now reads 140). Not in the packet's staged scope; left
  untouched, named here for the supervisor.

## 4. Build + test results (structured)

- Build x2: byte-identical. Candidate:
  ExcelEMFixes-v70.jar = 1,369,951 B / SHA-256
  14b1a61dc179aa1dcae786ac49aa367db76d054129b3535a51764ea6f5d04c12
  Jar verified: plugin.yml version v70; bundled
  expansions-releases.yml = 59,793 B / 3c3f869b… (same as
  source); bundled config.yml carries the (100-200) comment.
- run-tests.sh (main): TOTAL 2915 passed, 0 failed.
- run-tests-expansions.sh: exit 0 — WatcherTest 60/0,
  FixedBandAutoReleaseTest 29/0, AutoReleaseTest 41/0,
  ReleaseTest 23/0, LadderTest 15/0, ReconcileTest 15/0,
  MirrorProof 7/0, MigrationTest 7/0. Total 197/0.
  ReconcileTest WAS included in the suite run.
- run-tests-eliteladder.sh: 278 passed, 0 failed.
- guildgate / rewardguard / seallog / shareddungeonloot:
  all exit 0.
- run-tests-sealalerts.sh (run sequentially, pins
  39117-39121 verified intact in WebhookSenderTest.java):
  24 passed / 4 failed — all 4 in WebhookSenderTest with
  "HTTP/1.1 header parser received no bytes": the known seat
  loopback environment fault, identical to the 4 recorded on
  the untouched v66 re-base (REBASE-V66-V69-RECORD.md). The
  sealalerts module is untouched by this build; no approval
  card was waited on.

## 5. Filing

- Packet: ~/workspace/board-r1584-wave/packet-v70/
  INSTALL-PACKET.md = 4,368 B / 879de172625762984fd34f9dfbf
  62ba8a1cb3f6b281a80d8e9ffbc74484ec6cf; lint 4277 B
  pre-stamp / max line 129 / non-ASCII 41;
  packet_version_check.py = PASS (v70 plain v-number).
  RECEIPTS.md in the same folder (a10551d0…) carries the G1
  receipt, base-identity checks, and candidate stamps.
  Candidate jar copy: packet-v70/ExcelEMFixes-v70.jar.
- MANIFEST stub (~/workspace/wrv-install-queue/MANIFEST.md,
  immediately after the SUPERSEDED v65 entry):
  "## PENDING — ExcelEMFixes v70 (final endgame bands: M-27
  Diamond 100-200, M-28 assert 120-140, M-29 Binder 140-180)
  — Dec 5, 2026" — pointer-shaped, 1,520 B (heading through
  proof-owed line); live-jar gate corrected to live v69
  (1,359,085 B / 216d59dc…); proof-owed line = the packet's
  post-install proposer proof (M-29 verdict line naming
  asserted band 140-180) — no separate drop filed for it.

## 6. Limits honored / follow-ons

- No install, no panel action, no purchase, no send/post,
  no deletion. Venue: none (VM compile + unit tests only).
- Follow-on drops owed: NONE — the only remaining step is
  the failsafe's install of the filed PENDING v70 entry,
  which the MANIFEST filing itself queues. No drop written.
- Publication claim: n/a — no push made by this lane.
