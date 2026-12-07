# RECEIPTS - ExcelEMFixes v66 (rebased, Supervisor run 1541)

- G1 live pull (bridge router, transports UP at
  2026-12-04T21:24Z; served by the router, no fallback
  used): live plugins/ExcelEMFixes-v65.jar copied
  2026-12-04T21:24Z to this folder's live-pull/
  = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d (matches
  the v65 build of record).
- Gate predecessor: live plugins/ExcelEMFixes-v65.jar = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d.
- Candidate: ExcelEMFixes-v66.jar in this folder
  = 1,329,135 B / SHA-256 6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6
  - two consecutive builds byte-identical.
- Base lineage: board-r1541-wave/build-emfixes-v66-rebased
  (cumulative chain v65 -> v66 -> v67 -> v68 -> v69;
  see board-r1541-wave/REBASE-V66-V69-RECORD.md).
- Tests: run-tests.sh TOTAL 2877 passed, 0 failed (2868 original v66 + 9
  retained v65 QuestDiscovery checks); FarmableSetsTest 69/69;
  GearSetAutoRegisterTest 52/52;
  expansions/eliteladder/shareddungeonloot/rewardguard/seallog/guildgate
  suites exit 0; sealalerts suite 24 pass / 4 fail - loopback HTTP
  environmental in this seat (pinned ports 39117-39121 intact; same failure
  the original v66 lane recorded), module untouched by this rebase.
  Logs: board-r1541-wave/run-tests-*-v66-rebased.log.
