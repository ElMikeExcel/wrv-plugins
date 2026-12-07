# RECEIPTS - ExcelEMFixes v69 (rebased, Supervisor run 1541)

- G1 live pull (bridge router, transports UP at
  2026-12-04T21:24Z; served by the router, no fallback
  used): live plugins/ExcelEMFixes-v65.jar copied
  2026-12-04T21:24Z to this folder's live-pull/
  = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d (matches
  the v65 build of record).
- Gate predecessor: live plugins/ExcelEMFixes-v68.jar = 1,362,010 B /
  78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3 (the
  rebased v68 candidate, installed before v69).
- Candidate: ExcelEMFixes-v69.jar in this folder
  = 1,369,040 B / SHA-256 fca028819cd55d1d601e8e71d21e62b00d82bf9e60229fa2ffcc9c7eadfacb7c
  - two consecutive builds byte-identical.
- Base lineage: board-r1541-wave/build-emfixes-v69-rebased
  (cumulative chain v65 -> v66 -> v67 -> v68 -> v69;
  see board-r1541-wave/REBASE-V66-V69-RECORD.md).
- Tests: run-tests.sh TOTAL 2915 passed, 0 failed (2905 rebased v67/v68 + 10
  dungeon-derivation checks); expansions suite exit 0;
  eliteladder/shareddungeonloot/rewardguard/seallog/guildgate suites exit 0;
  sealalerts suite 24 pass / 4 fail, same loop forward environmental as v66.
  Logs: board-r1541-wave/run-tests-*-v69-rebased.log.
