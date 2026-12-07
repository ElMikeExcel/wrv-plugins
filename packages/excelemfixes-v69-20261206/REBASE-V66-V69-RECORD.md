# REBASE RECORD - ExcelEMFixes v66/v67/v68/v69 cumulative re-base

- Lane: WRV worker, Board Supervisor run 1541
- Claim handle: drop-1796417367339.json / claimer
  board-supervisor / run 1541 (dispatch_claim.py check ->
  CLAIMED at lane start, claimed_at 2026-12-04T21:09:08Z)
- Date: Fri Dec 4, 2026 (~3:10-3:30 PM CT)
- Venue: offline build/test on the VM (no live testing;
  mirror-boot proofs owed - see Follow-on)
- Source evidence: wrv-install-queue/runs/
  20261204-1437-failsafe/RUN-RECORD.md (live = v65 only;
  all four filed candidates on non-cumulative bases)

## Gate chain (each packet's required predecessor)

- v66 gate = live v65 jar: 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
- v67 gate = rebased v66 candidate: 1,329,135 B /
  6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6
- v68 gate = rebased v67 candidate: 1,349,652 B /
  ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105
- v69 gate = rebased v68 candidate: 1,362,010 B /
  78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3

## G1 live-premise receipt (fresh, this lane)

- Bridge router probe 2026-12-04T21:24Z: all transports
  UP, no fallback used. Live plugins/ExcelEMFixes-v65.jar
  copied via bridge copy to board-r1541-wave/live-pull/
  (and into each packet's live-pull/) = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
  - matches the v65 build of record and the failsafe's
  fresh gate hash.

## v66 - rebased onto live v65 lineage

- Base lineage: build-emfixes-v65 (packet-v65 build of
  record) -> board-r1541-wave/build-emfixes-v66-rebased
- Merge applied: farmable-grants.yml (new, 25 sets: 7
  grants + 18 fully-wired incl. the 4 GAP-5 Catacombs
  sets), FarmableGrantRegistry.java (new),
  FarmableGrantService, GearSetsModule,
  FarmableGearSetDefaults, PackBindings, config.yml
  farmable sections - all from build-emfixes-v66-gap2.
  FarmableGrantDefaults.java deleted (retired by GAP-2;
  only remaining reference is a javadoc comment).
  RETAINED from v65 (the original v66 base lacked them):
  questxp/QuestDiscovery.java, QuestXpModule/Table
  auto-register code + tests, quest-xp.yml auto-register
  block. Version stamps v66 (plugin.yml incl. the v66
  farmable description, ExcelEMFixes.VERSION, 4
  version-pinning tests, README, build.sh incl.
  farmable-grants.yml in the jar cp line, run-tests.sh
  compile list: Registry swapped for Defaults +
  QuestDiscovery retained).
- Tests: run-tests.sh TOTAL 2877 passed, 0 failed
  (2868 original v66 + 9 retained QuestDiscovery checks);
  FarmableSetsTest 69/69; GearSetAutoRegisterTest 52/52;
  expansions, eliteladder, shareddungeonloot,
  rewardguard, seallog, guildgate suites exit 0.
  sealalerts: 24 pass / 4 fail - loopback HTTP receives
  no bytes in this seat (pins 39117-39121 verified
  intact in WebhookSenderTest.java; the original v66
  lane recorded the same environmental EXIT 1; the
  sealalerts module is untouched by this rebase).
  Logs: board-r1541-wave/run-tests-*-v66-rebased.log
- Build x2: byte-identical. Candidate:
  packet-v66-gap2/ExcelEMFixes-v66.jar = 1,329,135 B /
  6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6
- Packet updated: board-r1540-wave/packet-v66-gap2/
  INSTALL-PACKET.md + RECEIPTS.md. Lint: 3,691 B /
  max line 117 / non-ASCII 0.

## v67 - rebased onto rebased v66

- Base lineage: build-emfixes-v66-rebased ->
  board-r1541-wave/build-emfixes-v67-rebased
- Merge applied (from build-emfixes-v67, whose base was
  v65): dropguide/DropRegeneration.java (new),
  DropGuideModule, DropIndex; tracker/
  TrackerRegeneration.java (new), TrackerCatalog,
  TrackerModule; shared/EmDiscoveryScan.java (new);
  tests IndexRegenerationTest (new), TestMain.
  Rebase fix: the original v67 sub-suite scripts glob
  shared/*.java, so EmDiscoveryScan broke the
  rewardguard/seallog/guildgate/sealalerts compiles
  (the original lane never ran those suites). The four
  scripts in the rebased v67/v68/v69 trees now also
  compile DropIndex, DropRegeneration,
  TrackerRegeneration and TrackerCatalog.
- Tests: run-tests.sh TOTAL 2905 passed, 0 failed;
  expansions, eliteladder, shareddungeonloot,
  rewardguard, seallog, guildgate suites exit 0;
  sealalerts 24 pass / 4 fail (same loopback
  environmental as v66). Logs:
  board-r1541-wave/run-tests-*-v67-rebased.log
- Build x2: byte-identical. Candidate:
  packet-v67/ExcelEMFixes-v67.jar = 1,349,652 B /
  ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105
- Packet updated: board-r1540-wave/packet-v67/
  INSTALL-PACKET.md + RECEIPTS.md. Lint: 3,521 B /
  max line 124 / non-ASCII 0.

## v68 - rebased onto rebased v67

- Base lineage: build-emfixes-v67-rebased ->
  board-r1541-wave/build-emfixes-v68-rebased
- Merge applied (from GAP3/build-tree, whose base was
  the v64 lineage): expansions/core/Reconciler.java
  (new), ExpansionsModule, tests-expansions/
  ReconcileTest.java (new), run-tests-expansions.sh
  (ReconcileTest added), config.yml reconcile block
  (known-unregistered, 15 names) inserted at the same
  expansions-section position as the GAP3 original.
  RETAINED from the cumulative base (the GAP3 base
  lacked them): QuestDiscovery + farmable registry +
  drops/tracker regeneration.
- Tests: run-tests.sh TOTAL 2905 passed, 0 failed;
  expansions suite 196/196 incl. ReconcileTest 15/15;
  eliteladder, shareddungeonloot, rewardguard, seallog,
  guildgate suites exit 0; sealalerts 24 pass / 4 fail
  (same loopback environmental). Logs:
  board-r1541-wave/run-tests-*-v68-rebased.log
- Build x2: byte-identical. Candidate:
  GAP3/packet/ExcelEMFixes-v68.jar = 1,362,010 B /
  78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3
- Packet updated: board-r1540-wave/GAP3/packet/
  INSTALL-PACKET.md + RECEIPTS.md. Lint: 3,354 B /
  max line 101 / non-ASCII 0.

## v69 - rebased onto rebased v68

- Base lineage: build-emfixes-v68-rebased ->
  board-r1541-wave/build-emfixes-v69-rebased
- Merge applied (from build-emfixes-v69, whose base was
  the original v67): shared/EmDiscoveryScan,
  tracker/TrackerModule, tracker/TrackerRegeneration,
  tests IndexRegenerationTest (dungeon-derivation
  version). All v66 farmable/Catacombs, v67
  regeneration and v68 reconciler content retained -
  verified in the built jar: plugin.yml version v69;
  farmable-grants.yml, QuestDiscovery.class,
  FarmableGrantRegistry.class, DropRegeneration.class,
  TrackerRegeneration.class, EmDiscoveryScan.class and
  expansions/core/Reconciler.class all present.
- Tests: run-tests.sh TOTAL 2915 passed, 0 failed
  (2905 + 10 dungeon-derivation checks); expansions,
  eliteladder, shareddungeonloot, rewardguard, seallog,
  guildgate suites exit 0; sealalerts 24 pass / 4 fail
  (same loopback environmental). Logs:
  board-r1541-wave/run-tests-*-v69-rebased.log
- Build x2: byte-identical. Candidate:
  packet-v69/ExcelEMFixes-v69.jar = 1,369,040 B /
  fca028819cd55d1d601e8e71d21e62b00d82bf9e60229fa2ffcc9c7eadfacb7c
- Packet updated: board-r1540-wave/packet-v69/
  INSTALL-PACKET.md + RECEIPTS.md. Lint: 3,436 B /
  max line 109 / non-ASCII 0.

## Versions that could not be rebased

- None. All 4 of 4 versions rebased, built x2
  byte-identical, and test-passed as above. The only
  non-green suite is sealalerts (24/28) on every
  version, an environmental loopback failure in this
  seat, pre-existing on the original v66 lane and in a
  module none of the four versions touch.

## Follow-on filed (D228)

- drop-1796419538469.json - mirror-boot proofs of the
  four rebased candidates (MIRROR venue, newest genuine
  snapshot named by the proof lane; boot lines per each
  packet's Boot verify section). No MANIFEST entries
  were filed by this lane - the Supervisor files the
  pointer stubs; all four packets are staged ready in
  their board-r1540-wave packet folders with the
  predecessor gate chain above.
