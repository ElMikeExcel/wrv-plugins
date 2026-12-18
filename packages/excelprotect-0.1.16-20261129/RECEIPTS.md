# RECEIPTS — P-DEATHRECORD-COMMAND-LABEL-20261129 (Nov 29, 2026)

Build lane record of record:
~/workspace/protect-deathrecord-label-fix-20261129/RECORD.md.
Finding of origin: F2 in
~/workspace/protect-exact-restore-build-20261129/SELF-TEST-AND-RECORDS.md.

## Artifacts
- ExcelProtect-0.1.16.jar — 305,806 B — sha256
  d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a
  (packet/ and tree/ copies byte-identical, verified at records time).
- Determinism: local-build.sh run twice on the final tree —
  byte-identical; fingerprint gate PASS
  (EXC-PROTECT-0.1.16-WRV-20261129-01-e14116).

## Live-lineage baseline (before any change)
- The copied 0.1.15 lineage tree (PR #330's tree of record) rebuilt
  UNMODIFIED with its own local-build.sh: jar byte-identical to the
  installed 0.1.15 packet jar (306,025 B, sha256 fb644613...),
  JUnit 135/135. The lineage is the live source, proven, not assumed.

## Tests (changed tree)
- ExcelProtect 0.1.16 `bash local-build.sh` (JUnit ProtectTest): 136
  found, 136 successful, 0 failed (135 baseline + the new
  pluginYmlDoesNotRegisterDeathrecord registration check).
- Jar diff vs 0.1.15 packet jar exactly scoped: ExcelProtect.class
  (+ CollectedLines inner class), plugin.yml, excel-build.txt.

## Rig load check (scratch rig only; live server never touched)
- Local Paper 26.2-123 scratch rig: ExcelProtect 0.1.16 +
  ExcelDeathRecord 0.3.1 (the live DeathRecord) loaded together; boot
  Done (72.5s), both enabled, no plugin SEVERE (only Paper's own
  version-fetcher ERRORs on the VM's SSL proxy, present before plugins
  enable). Console probes: `help deathrecord` -> ExcelDeathRecord's
  entry; `deathrecord restore SomePlayer` -> ExcelDeathRecord answered
  "no death records on file for SomePlayer" (Protect did NOT treat
  "restore" as a name); `excelprotect status` -> version=0.1.16;
  `excelprotect deaths SomePlayer` -> replacement lookup answers.
  Rig stopped cleanly via console `stop` (exit 0).
