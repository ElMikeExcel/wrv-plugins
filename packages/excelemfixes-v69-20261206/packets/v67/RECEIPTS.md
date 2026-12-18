# RECEIPTS - ExcelEMFixes v67 (rebased, Supervisor run 1541)

- G1 live pull (bridge router, transports UP at
  2026-12-04T21:24Z; served by the router, no fallback
  used): live plugins/ExcelEMFixes-v65.jar copied
  2026-12-04T21:24Z to this folder's live-pull/
  = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d (matches
  the v65 build of record).
- Gate predecessor: live plugins/ExcelEMFixes-v66.jar = 1,329,135 B /
  6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6 (the
  rebased v66 candidate, installed before v67).
- Candidate: ExcelEMFixes-v67.jar in this folder
  = 1,349,652 B / SHA-256 ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105
  - two consecutive builds byte-identical.
- Base lineage: board-r1541-wave/build-emfixes-v67-rebased
  (cumulative chain v65 -> v66 -> v67 -> v68 -> v69;
  see board-r1541-wave/REBASE-V66-V69-RECORD.md).
- Tests: run-tests.sh TOTAL 2905 passed, 0 failed;
  expansions/eliteladder/shareddungeonloot/rewardguard/seallog/guildgate
  suites exit 0 (rewardguard/seallog/guildgate/sealalerts compile lists fixed
  in the rebase to include the dropguide/tracker regeneration classes
  EmDiscoveryScan needs - the original v67 scripts globbed shared/*.java
  without them); sealalerts suite 24 pass / 4 fail, same loopback
  environmental as v66.
  Logs: board-r1541-wave/run-tests-*-v67-rebased.log.
