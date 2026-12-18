# Build record — ExcelBossTrial v14

- Build folder: ~/workspace/bosstrial-binder-fix-20261207/ (src-v14 =
  patched source; the v13 package in that folder is the base record).
- Tests: acceptance gate compile-tree.sh PASS — 111 sources,
  112/112 harnesses, 0 failures, including PoolClampOverflowTest (11),
  PhaseCarrySwapTest (19), GoneCloseSuppressionTest (25),
  CapExemptGateTest (11).
- Install: failsafe run 20261208-0207, Dec 8, 2026 — swap v13 -> v14,
  boot verify Done (32.663s), "ExcelBossTrial v14 awake: ENABLED",
  SEVERE 0, pull-back jar byte-identical to candidate. Full record:
  ~/workspace/wrv-install-queue/runs/20261208-0207-failsafe/RUN-RECORD.md
- Same-pass surfaces: website What's New entry
  cl-bosstrial-v14-binder-phase-fix published (website PR #447, merged
  Dec 8, 2026); in-game ExcelWhatsNew entry and ExcelGuide knowledge
  note filed as MANIFEST TEXT entries in the same pass.
- Rollback: restore ExcelBossTrial-v13.jar (pre-install backup retained
  on Homebase); claims and trial state stored by v14 stay valid under
  v13 (storage format unchanged).
