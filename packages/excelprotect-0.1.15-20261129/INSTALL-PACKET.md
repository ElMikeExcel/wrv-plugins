# Install packet — ExcelDeathRecord 0.3.1 + ExcelProtect 0.1.15 (exact-restore close-out)

Backlog: P-PROTECT-EXACT-RESTORE-20261129. Built 2026-11-29 on the LIVE
lineage (lineage lane; verdict + evidence in
`~/workspace/protect-exact-restore-build-20261129/lineage/LINEAGE-VERDICT.md`).
Supersedes the earlier 0.1.1 / 0.1.2 packet, which was built on a stale
source lineage and carried a STOP gate — see SUPERSEDED.md in this folder.
This packet has NO stop gate: the lineage question is resolved with
jar-level evidence, below.

## What this closes

Mike's bar (2026-11-29): when an item is lost, the restore must return
the SAME EXACT item, byte for byte — never a rebuild. The lineage lane
found the live plugins already carry most of that; this install closes
the remaining holes:

- ExcelProtect's standing inventory snapshots were FINGERPRINT-ONLY, so
  a vanishing loss (no death, no destroyed item entity — Jester's
  shape) had no exact copy anywhere. 0.1.15 snapshots carry byte-exact
  payloads (detail.snapshot-payloads, default true).
- ExcelDeathRecord never captured the ENDER CHEST at death. 0.3.1
  captures it as its own record section and restores from it safely
  (skip-by-default, see below).
- A failed item serialization used to be silent in BOTH plugins — the
  entry just had no exact copy and nobody could tell why. Both now
  carry an explicit capture-failed marker, and a DeathRecord restore
  refuses a capture-failed entry by name.

Already live, NOT changed by this install (verified in the live 0.3.0
source, lineage/GAP-ANALYSIS.md): the DeathRecord restore system itself
(/deathrecord restore, tap menu, /lostfound, restores.csv trail,
once-only guard, XP restore, Burn Ledger restores) — it already hands
back the stored bytes or nothing, never a rebuild.

## Lineage (resolved — evidence, not filenames)

Live jars pulled read-only via the bridge router 2026-11-29 (local
sha256 == PC-side Get-FileHash):

- ExcelDeathRecord-0.3.0.jar — 145,593 B — sha256
  6c7f3f2cdd17cdd9f27223f6f11ad88d9d0fe5f8566675ca3c6fccb4e90aaa50
- ExcelProtect-0.1.14.jar — 305,260 B — sha256
  b4b7fb0cac741f4b86853c575e72ea7b611b9653fda4d95e5d55913d7bf1dd85

Sources: DeathRecord = ~/workspace/exceldeathrecord/SOURCE-0.3.0/
(GitHub wrv-plugins draft PR #67, 63/63 blob-verified; PR body records
the live jar's hash). Protect = ~/workspace/excelprotect-ridfix-20261124/
build-tree/ — REPRODUCTION PROOF: the unmodified tree rebuilds the live
jar BYTE-IDENTICALLY (b4b7fb0c...), JUnit 133/133. The ports were made
on copies of those trees (lineage/deathrecord-0.3.1/,
lineage/protect-0.1.15/); the pristine trees are untouched.

## Candidates

- ExcelDeathRecord-0.3.1.jar — 147,737 B — sha256
  d77fc3cb75bed6eb1e3ad0138a3d52d3e341102af5bebde36dc9dc7b03b161ec
  (deterministic, A/B byte-identical)
- ExcelProtect-0.1.15.jar — 306,025 B — sha256
  fb644613dc83ec961a0086ba38adf5f87a990edb4f218d5f92cf4eba4dc22200
  (deterministic, A/B byte-identical; build fingerprint
  EXC-PROTECT-0.1.15-WRV-20261129-01-e14115)

## Live-baseline check (at the window, before Shut Down)

Pull the two live jars again and hash them. They must still equal the
0.3.0 / 0.1.14 hashes above. If either differs, STOP: the live lineage
moved since this packet was built — re-run the lineage check before
swapping anything. (This is a freshness check on a resolved question,
not the old STOP gate.)

## Scope

Two jar swaps in D:/muse-servers/wrv/plugins, nothing else:

- ExcelDeathRecord-0.3.0.jar -> ExcelDeathRecord-0.3.1.jar
- ExcelProtect-0.1.14.jar -> ExcelProtect-0.1.15.jar

NO live config overwrite: 0.1.15's new key (detail.snapshot-payloads)
defaults to true in code, so the live ExcelProtect config.yml stays
untouched (the config.yml in the Protect port tree documents the key
for the record). NO data migration: DeathRecord 0.3.1 reads every
pre-0.3.1 record unchanged (new sections/keys are additive; a
pre-0.3.1 reader folds ender-chest items into the inventory section —
disclosed in the changelog — so a rollback loses no items). Protect
snapshot streams simply gain "bytes" fields; older streams parse
unchanged, and a rolled-back 0.1.14 ignores the new fields.

Behavior notes for the window record:

- DeathRecord restore numbering: restorable() now appends ender-chest
  items AFTER the drops/inventory items, so every pre-existing item
  number keeps its meaning; ender items are the new tail numbers.
- Ender restores are conservative by design: an un-restored ender item
  is SKIPPED unless the restore carries force ("Still in the ender
  chest: ... Add force to give it again."), because dying never emptied
  the ender chest — an unforced restore would duplicate the item. With
  force, the stack goes into the receiver's ender chest (recorded slot
  when free), never overwriting anything.
- ExcelProtect snapshot streams grow (a payload per carried item per
  join/leave/world-change snapshot). That is the accepted cost of the
  vanishing-loss fix; detail.snapshot-payloads: false restores the old
  size at the cost of the fix.

## Tests (all green before filing)

- DeathRecord plain-JVM suite: 266 passed / 0 failed (242 baseline on
  the pristine 0.3.0 tree + 24 new ExactRestoreTest checks: byte
  round-trip, ender section + restore-mark round-trips, restorable
  ordering, capture-failed in both ledgers, pre-0.3.1 record parse).
  run-compat.sh vs the true 0.1.0 core: PASS / PASS.
- Protect JUnit: 135 / 135 (133 baseline + captureFailedMarkerRoundTrips
  + snapshotPayloadsDefaultOn), run inside local-build.sh; fingerprint
  gate PASS.
- Rig boot smoke (scratch Paper 26.2 rig, both jars together, rig
  restored afterward): "ExcelDeathRecord 0.3.1 enabled — death ledger +
  Burn Ledger watching; restore ready (menu + typed),
  bedrock-forms=ready, display-zone=America/Chicago, log=restores.csv";
  "[ExcelProtect] READY version=0.1.15"; /deathrecord prints both
  restore usage lines; excelprotect status answers version=0.1.15; no
  plugin errors.

## Install steps (normal failsafe shape)

1. Standard gate: server verified empty (or Mike's word); backup first
   (the window snapshot covers the server; ALSO copy the two outgoing
   jars aside in plugins/ as keepsakes per house habit).
2. Live-baseline check above.
3. Shut Down. Swap the two jars. Start.
4. Boot verify in the fresh log:
   - "ExcelDeathRecord 0.3.1 enabled" + "restore ready (menu + typed)"
   - "[ExcelProtect] READY version=0.1.15"
   - no SEVERE / plugin ERROR lines from either plugin.
5. Console smoke: `deathrecord` prints usage incl. both restore lines;
   `excelprotect status` answers version=0.1.15.
6. Write INSTALLED.txt in the build folder
   (~/workspace/protect-exact-restore-build-20261129/INSTALLED.txt).

## Rollback

Shut Down, remove the two new jars, restore the two outgoing jars from
the window backup / keepsake copies, Start. No data rollback needed
(additive formats both ways, per Scope).

## Post-install self-test (parent seat, per the standing rule)

Staged session on the live server (test mode on; EM world not needed —
these are inventory mechanics), then full restore of the staged account:

1. Put a damaged, enchanted, custom-named item in the test player's
   inventory AND a distinct marked item in their ender chest; note both
   items' exact fingerprints.
2. Join/leave once: the new inventory_snapshot line in Protect's
   snapshots stream carries "bytes" payloads for the carried items.
3. Stage a death (keepInventory off for the staged player): the death
   record carries the inventory item with bytes AND an ender-chest
   section holding the ender item.
4. /deathrecord restore the inventory item: the returned stack
   byte-compares equal to the staged original (damage, enchants, name);
   a restores.csv row exists; a second restore of the same item is
   refused without force.
5. Restore attempt on the ender item WITHOUT force: skipped with the
   "Still in the ender chest" message. WITH force: the item lands in
   the ender chest; the original ender contents are untouched (no
   duplicate of anything else, nothing overwritten).
6. Screenshot the restore menu showing the ender item listed, for Mike.
