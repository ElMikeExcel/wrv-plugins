# RECEIPTS - ExcelEMFixes v68 (rebased, Supervisor run 1541)

- G1 live pull (bridge router, transports UP at
  2026-12-04T21:24Z; served by the router, no fallback
  used): live plugins/ExcelEMFixes-v65.jar copied
  2026-12-04T21:24Z to this folder's live-pull/
  = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d (matches
  the v65 build of record).
- Gate predecessor: live plugins/ExcelEMFixes-v67.jar = 1,349,652 B /
  ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105 (the
  rebased v67 candidate, installed before v68).
- Candidate: ExcelEMFixes-v68.jar in this folder
  = 1,362,010 B / SHA-256 78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3
  - two consecutive builds byte-identical.
- Base lineage: board-r1541-wave/build-emfixes-v68-rebased
  (cumulative chain v65 -> v66 -> v67 -> v68 -> v69;
  see board-r1541-wave/REBASE-V66-V69-RECORD.md).
- Tests: run-tests.sh TOTAL 2905 passed, 0 failed; expansions suite 196/196
  incl. ReconcileTest 15/15;
  eliteladder/shareddungeonloot/rewardguard/seallog/guildgate suites exit 0;
  sealalerts suite 24 pass / 4 fail, same loopback environmental as v66.
  Logs: board-r1541-wave/run-tests-*-v68-rebased.log.
