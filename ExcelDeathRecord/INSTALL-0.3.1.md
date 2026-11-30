# ExcelDeathRecord 0.3.1 (exact-restore close-out): install record

Jar: `ExcelDeathRecord-0.3.1.jar`
SHA-256: `d77fc3cb75bed6eb1e3ad0138a3d52d3e341102af5bebde36dc9dc7b03b161ec`
(147,737 B; deterministic — A/B builds byte-identical.)
Built with `./build.sh` from this tree (the live 0.3.0 lineage, recovered
from PR #67 and blob-verified; the port was made on a copy, the pristine
0.3.0 tree is untouched).
Status: INSTALLED LIVE Nov 29, 2026, 5:44 PM CT (window
wrv-install-failsafe-20261129-1734, chained Install 2 of 2 with
ExcelProtect 0.1.15).

## What 0.3.1 changes (full notes in CHANGELOG.md)

- Death snapshots record the ENDER CHEST as its own section
  (`ender-chest:`, slots `ender-N`). Ender items are numbered after the
  drops/inventory items (pre-0.3.1 item numbers unchanged) and restore
  INTO the receiver's ender chest — recorded slot when free, never an
  overwrite — and only with force: an unforced restore SKIPS them
  ("Still in the ender chest: ... Add force to give it again."),
  because dying never emptied the ender chest.
- Capture-failed marker: a failed item serialization is written as
  `capture-failed: true` in death and Burn Ledger records (only when
  set; older records parse unchanged). Record views flag such items
  ("[capture failed — no exact copy stored]") and a restore refuses
  them by name. Nothing is ever rebuilt from summary fields.
- Nothing else: the restore system itself (typed + tap menu,
  /lostfound, restores.csv, once-only guard, XP restore) was already
  live in 0.3.0 and is unchanged.

## Install of record

1. Gate: RCON list x2 both 0 players. Backup: snapshot-11292026.1740
   (shared window backup); outgoing jar kept in plugins/ as
   ExcelDeathRecord-0.3.0.jar.bak-20261129-pre031.
2. Live-baseline gate PASS fresh on PC: live 0.3.0 jar
   6c7f3f2c... (145,593 B) matched the packet before the swap.
3. Swap 0.3.0 -> 0.3.1 in D:/muse-servers/wrv/plugins. No config
   overwrite, no data migration (new record sections/keys are
   additive; pre-0.3.1 records read unchanged).
4. Boot Done 17:44:05 CT (32.996s): "ExcelDeathRecord 0.3.1 enabled —
   death ledger + Burn Ledger watching; restore ready (menu + typed)";
   console `deathrecord` printed usage incl. both restore lines;
   SEVERE 0. End state ONLINE, 0 players.
   Full record: build folder INSTALLED.txt +
   ~/workspace/wrv-install-queue/runs/20261129-1734-failsafe/RUN-RECORD.md.

## Rollback

Shut Down, remove ExcelDeathRecord-0.3.1.jar, restore
ExcelDeathRecord-0.3.0.jar.bak-20261129-pre031, Start. No data rollback
needed: a 0.3.0 reader folds ender-chest items into the inventory
section (items are not lost, the section boundary is) and ignores the
capture-failed key.

## Tests

- ./run-tests.sh: 266 passed / 0 failed (242 baseline on the pristine
  0.3.0 tree + 24 new ExactRestoreTest checks: byte round-trip, ender
  section + restore-mark round-trips, restorable ordering,
  capture-failed in both ledgers, pre-0.3.1 record parse).
- ./run-compat.sh vs the true 0.1.0 core: PASS / PASS.
- Rig boot smoke (scratch Paper 26.2 rig, with ExcelProtect 0.1.15):
  clean enable line as above; no plugin errors.
- Post-install self-test (staged death -> restore byte-compare, ender
  skip/force legs, once-only refusal, restores.csv row, restore-menu
  screenshot) runs as its own parent-dispatched lane; verdicts land in
  the build folder's SELF-TEST-AND-RECORDS.md
  (~/workspace/protect-exact-restore-build-20261129/).
