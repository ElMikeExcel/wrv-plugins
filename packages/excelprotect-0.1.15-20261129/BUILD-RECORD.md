# excelprotect-0.1.15-20261129 — BUILD RECORD

ExcelProtect 0.1.15 — exact-restore close-out (with ExcelDeathRecord
0.3.1). Built and installed Nov 29, 2026. Backlog:
P-PROTECT-EXACT-RESTORE-20261129.

## The defect

Mike's bar (Nov 29, 2026): when an item is lost, the restore must
return the SAME EXACT item, byte for byte — never a rebuild. The
Nov 23 restore of Jester's vanishing loss handed back a reconstruction
(shield enchantments stronger than the original, boot damage repaired)
because no exact copy existed anywhere:

- ExcelProtect's standing inventory snapshots (join / leave /
  world-change) were FINGERPRINT-ONLY, so a vanishing loss — no death,
  no destroyed item entity, Jester's shape — had no byte-exact copy in
  any record.
- A failed item serialization was silent: the entry simply had no
  payload and nobody could tell why, in either plugin.

Already live and NOT changed by this release (verified against the
live lineage): ExcelDeathRecord's restore system itself (typed + tap
menu, /lostfound, restores.csv, once-only guard) already hands back
stored bytes or nothing, never a rebuild.

## Provenance — the base tree IS the live source (verified)

The first build lane's candidates (Protect 0.1.2) were built on a
stale workspace lineage and were STOP-gated and superseded — see
packet/SUPERSEDED.md in the build folder. The lineage lane proved the
live lineage with jar-level evidence (lineage/LINEAGE-VERDICT.md +
LIVE-EVIDENCE.md in the build folder):

- Live ExcelProtect-0.1.14.jar pulled read-only via the bridge router:
  305,260 B, sha256 b4b7fb0cac741f4b86853c575e72ea7b611b9653fda4d95e5d55913d7bf1dd85
  (local sha256 == PC-side Get-FileHash).
- Source of the live jar = ~/workspace/excelprotect-ridfix-20261124/build-tree/.
  REPRODUCTION PROOF: the unmodified tree rebuilds the live jar
  BYTE-IDENTICALLY, JUnit 133/133.
- 0.1.15 was ported on a COPY of that tree
  (lineage/protect-0.1.15/ in the build folder); the pristine tree is
  untouched.

## Changes (exactly)

- Players.inventorySnapshot passes cfg.snapshotPayloads() (new
  Settings key `detail.snapshot-payloads`, default true) instead of
  fingerprint-only — every standing snapshot now carries byte-exact
  payloads for the carried items, so a vanishing loss is recoverable
  exactly. config.yml documents the key and its size cost;
  `detail.snapshot-payloads: false` restores the old size at the cost
  of the fix. The live config was NOT overwritten at install — the key
  defaults to true in code.
- ItemFact gains captureFailed (set only when a payload was attempted
  and serialization threw); JSON writes "capture_failed": true only
  when set; slotListFromJson parses it back (new Json.boolField);
  container merges propagate it; DeathRecord imports propagate the
  0.3.1 capture-failed mark.

## Tests

- JUnit ProtectTest: 135 found / 135 successful / 0 failed (133
  baseline + captureFailedMarkerRoundTrips + snapshotPayloadsDefaultOn),
  run inside local-build.sh; fingerprint gate PASS.
- Rig boot smoke (scratch Paper 26.2 rig, both new jars together, rig
  restored afterward): "[ExcelProtect] READY version=0.1.15";
  `excelprotect status` answers version=0.1.15; no plugin errors.

## Candidate

- ExcelProtect-0.1.15.jar — 306,025 B — sha256
  fb644613dc83ec961a0086ba38adf5f87a990edb4f218d5f92cf4eba4dc22200
- Deterministic: local-build.sh run twice on the final tree —
  byte-identical. Build fingerprint
  EXC-PROTECT-0.1.15-WRV-20261129-01-e14115.
- Jar NOT in git (Drive deposit, hash-referenced in FINGERPRINTS.md).

## Install of record

Window wrv-install-failsafe-20261129-1734, Nov 29, 2026 (chained
Install 2 of 2 with ExcelDeathRecord 0.3.1): backup
snapshot-11292026.1740; live-baseline gate PASS fresh on PC (0.1.14
b4b7fb0c...); placed 0.1.15 fb644613...; no config overwrite, no data
migration; boot Done 17:44:05 CT, READY version=0.1.15, SEVERE 0; end
state ONLINE, 0 players. Full record: INSTALLED.txt in this package.

## Filing

- This package: packages/excelprotect-0.1.15-20261129/ in
  ElMikeExcel/wrv-plugins, branch record/excelprotect-0.1.15-20261129,
  OPEN DRAFT record PR (never merged, house rule).
- Post-install self-test (staged death/restore byte-compare + Protect
  snapshot-payload check) runs as its own parent-dispatched lane;
  verdicts land in the build folder's SELF-TEST-AND-RECORDS.md.
