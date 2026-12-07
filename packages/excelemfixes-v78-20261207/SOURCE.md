# excelemfixes-v78-20261207 — SOURCE record

ExcelEMFixes v78 (single-version increment on the v77
lineage deposited in PR #369), deposited Dec 7, 2026.
Author: Mike (Wink Reyes Valley).

Provenance: build folder of record on the VM —
~/workspace/sharedloot-votefix2-20261207/build (the
cumulative v78 tree, copied fresh from the v77 tree).
The deposited source/ tree is that tree, byte-copied
per the v63/v69/v71/v77 package convention (no libs/,
no build/ output, no deploy/ folder, no jars inside
source/). Built and tested with the tree's own
build.sh / run-tests.sh harness. Full v78 fix detail:
the fleet evidence record for
P-SHAREDLOOT-VOTE-TABLE-FIX2-20261207; install detail
in packets/v78/ (v78 is filed for install, not yet
installed at deposit time).

What v78 is:
- v78 = SharedDungeonLoot partyLootTables fix
  (round 2). Root cause, proven from EliteMobs
  10.9.10 bytecode: SharedLootTable keeps TWO
  registries — sharedLootTables (only registry with a
  public getter) and partyLootTables (keyed by party
  id, no public getter). Catacombs boss loot entries
  are legacy-format (no difficultyid), so party kills
  register ONLY in partyLootTables; the v71/v77 lookup
  in getSharedLootTables() could never observe them.
  v78's VoteTableSeam also binds partyLootTables by
  reflection, findTable searches both registries
  (elite UUID first, party id second), and
  suppression verifies + force-removes in BOTH
  registries. The v77 bounded poll is kept. Full
  detail in CHANGELOG.md and BUILD-RECORD.md.

Jar deposited in this package (as built):
- ExcelEMFixes-v78.jar 1,417,667 B /
  20172431e19e3d2278e470a80d2c1dbbeece6236ae700496dbf6ebc839309baa

All parts are Mike's own work (ExcelEMFixes is a WRV
plugin built against the EliteMobs API; no upstream
source is included beyond API usage).

Publication claim: PENDING (filled by amend after the
draft PR is opened; duplicate check run via
pr-exists.sh for excelemfixes-v78 before any push)
