# RECEIPTS — P-PROTECT-EXACT-RESTORE-20261129, lineage + port lane (Nov 29, 2026)

Supersedes the first build lane's receipts for the packet (its 0.1.1 /
0.1.2 artifacts are record-only; see packet/SUPERSEDED.md). The audit of
record (~/workspace/protect-exact-restore-audit-20261129/AUDIT.md) stands
for the defect analysis; its source trees turned out to be a stale
lineage — the lineage verdict and jar-level evidence live in
~/workspace/protect-exact-restore-build-20261129/lineage/LINEAGE-VERDICT.md
and lineage/LIVE-EVIDENCE.md.

## Artifacts (packet/)
- ExcelDeathRecord-0.3.1.jar — 147,737 B — sha256 d77fc3cb75bed6eb1e3ad0138a3d52d3e341102af5bebde36dc9dc7b03b161ec
- ExcelProtect-0.1.15.jar — 306,025 B — sha256 fb644613dc83ec961a0086ba38adf5f87a990edb4f218d5f92cf4eba4dc22200
- packet/SHA256SUMS carries both hashes; verification: `cd packet && sha256sum -c SHA256SUMS`
- Determinism: DeathRecord built twice from the port tree — byte-identical
  (build/ExcelDeathRecord-0.3.1-A.jar == -B.jar). Protect local-build.sh
  run twice on the final tree — byte-identical; fingerprint gate PASS
  (EXC-PROTECT-0.1.15-WRV-20261129-01-e14115).

## Live-lineage baselines (before any port change)
- Live jars pulled read-only via the bridge router; local sha256 ==
  PC-side Get-FileHash: DeathRecord 0.3.0 145,593 B / 6c7f3f2c...;
  Protect 0.1.14 305,260 B / b4b7fb0c... (lineage/live-jars/).
- Protect source tree (excelprotect-ridfix-20261124/build-tree)
  rebuilt UNMODIFIED: jar byte-identical to the live jar, JUnit 133/133.
- DeathRecord SOURCE-0.3.0 suite UNMODIFIED: 242 passed / 0 failed.

## Tests (ported trees)
- ExcelDeathRecord 0.3.1 `./run-tests.sh`: TOTAL: 266 passed, 0 failed
  (242 baseline + 24 new ExactRestoreTest checks). Byte round-trip:
  capture -> RecordFormat write/read -> stored Base64 identical, decoded
  payload byte-for-byte. Also: ender section + restore-mark round-trips,
  restorable ordering (ender tail, old numbers unchanged), capture-failed
  round-trips in the death record AND the Burn Ledger, clean entries
  write no marker line, pre-0.3.1 record text parses clean.
  run-compat.sh with OLD = the true 0.1.0 core: PASS / PASS (0.1.0 reader
  accepts marked records, marks ignored).
- ExcelProtect 0.1.15 `bash local-build.sh` (JUnit ProtectTest): 135
  found, 135 successful, 0 failed (133 baseline + captureFailedMarkerRoundTrips
  + snapshotPayloadsDefaultOn).

## Rig boot smoke (scratch rig only; live server never touched)
- ~/workspace/exceldeathrecord/rig-server (Paper 26.2): BOTH new jars
  swapped in together, booted clean: "ExcelDeathRecord 0.3.1 enabled —
  death ledger + Burn Ledger watching; restore ready (menu + typed),
  bedrock-forms=ready, display-zone=America/Chicago, log=restores.csv";
  "[ExcelProtect] READY version=0.1.15". Console `deathrecord` printed
  usage incl. both restore lines; `excelprotect status` answered
  version=0.1.15. Only ERROR lines were sandbox network fetch noise
  (Yggdrasil / Paper version fetch). Rig restored afterward (0.1.0 jar
  back, new jars + the smoke's ExcelProtect data folder removed).

## Source state
- DeathRecord port tree: ~/workspace/protect-exact-restore-build-20261129/
  lineage/deathrecord-0.3.1/ (copy of SOURCE-0.3.0; pristine tree
  untouched). Changes: core/DeathRecord, core/DeathSnapshot,
  core/RecordFormat, core/BurnFormat, core/RecordIndex, ItemCapture,
  ExcelDeathRecord, RestoreService, plugin.yml x2, build.sh, CHANGELOG,
  tests/ExactRestoreTest (new) + TestMain registration.
- Protect port tree: ~/workspace/protect-exact-restore-build-20261129/
  lineage/protect-0.1.15/ (copy of the ridfix build-tree; pristine tree
  untouched). Changes: ItemFact, Json (boolField), Containers, Adapters,
  Importer, Players, Settings, ExcelProtect, plugin.yml, config.yml,
  local-build.sh, tests/ProtectTest (+13 constructor updates, +2 tests).
