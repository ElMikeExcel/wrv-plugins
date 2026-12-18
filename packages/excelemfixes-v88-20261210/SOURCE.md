# excelemfixes-v88-20261210 — SOURCE record

ExcelEMFixes v88 (single-version increment on the v87 lineage),
deposited Dec 10, 2026.
Author: Mike (Wink Reyes Valley).

Provenance: build folder of record on the VM —
~/workspace/rewards-inbox-v88-20261210/claude-v88-tree (the
cumulative v88 tree). The deposited source/ tree is that tree,
byte-copied per the v63/v69/v71/v77/v78 package convention (no
libs/, no build/ output, no jars inside source/). Built and tested
with the tree's own build.sh / run-tests-rewardsinbox.sh harness.
Full v88 detail: CHANGELOG.md and BUILD-RECORD.md in this package;
install detail in packets/v88/ (v88 is filed for install, PENDING-HELD
on its mirror test, not yet installed at deposit time).

What v88 is:
- v88 = Rewards Inbox per-player view choice. A View button in
  /rewards switches chest view / list view; the choice persists per
  player (defaults Java=chest, Bedrock=list). The list view uses the
  TapDetails plugin via a reflection-only soft-depend bridge when
  present (first tap shows details, Select claims) and claims
  directly without it, exactly as v87. Protected delivery paths are
  byte-identical to v86/v87 (wiring-test verified).

Jar deposited in this package (as built):
- ExcelEMFixes-v88.jar 1,542,021 B /
  7ee126863ceb23881eb686c50b69ad1a1a7400b15d18e68bf46b7943e4eb3506

All parts are Mike's own work (ExcelEMFixes is a WRV plugin built
against the EliteMobs API; no upstream source is included beyond
API usage).

Publication claim: DEPOSITED Dec 10, 2026 â€” branch
record/excelemfixes-v88-20261210, draft PR #377:
https://github.com/ElMikeExcel/wrv-plugins/pull/377
(duplicate check run via gh pr list search for excelemfixes-v88
before any push: no prior v88 PR existed)
