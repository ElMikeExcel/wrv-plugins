# INSTALL PACKET — ExcelEMFixes v78 (SharedDungeonLoot vote-table fix round 2: BOTH EliteMobs registries)
Filed Dec 7, 2026 by fleet desk worker (task P-SHAREDLOOT-VOTE-TABLE-FIX2-20261207, attempt 2, generation 3).

## Defect record
- v77 re-proof FAILED (P-GAP4-PARTY-PROOF attempt 2, on v77 in the mirror):
  13/13 party kills, eligible=2, suppressed=0, delivered=0,
  standDowns={no-vote-table=13}; every stand-down after the full v77 poll
  (21 lookups over 201 ticks). EliteMobs announced a vote exactly once
  (07:56:25 CST, "Shared loot awaiting a roll ... 1 items", both bots).
  Evidence: ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/gap4-party-proof-attempt2-evidence-P-GAP4-PARTY-PROOF.md
- ROOT CAUSE (proven this task by CFR decompilation of the pinned
  EliteMobs 10.9.10 jar — NOT a timing problem, the v77 poll was
  searching the wrong map): SharedLootTable keeps TWO registries.
  sharedLootTables (HashMap<EliteEntity, SharedLootTable>, the only
  registry with a public getter) receives tables from the dungeon /
  class-loot paths (new SharedLootTable(elite)). partyLootTables
  (Map<UUID partyId, SharedLootTable>, NO public getter) receives every
  table created by SharedLootTable.addPartyLoot.
  EliteCustomLootEntry.groupDelivery routes a boss-loot entry to the
  dungeon path ONLY when the entry carries a difficultyid AND the
  player is in a DungeonInstance; legacy entries without a difficultyid
  fall through to the party path. Catacombs party kills therefore
  register in partyLootTables — keyed by PARTY id, and the table
  persists across kills (announcing only at creation, which is why
  exactly one vote announced in 13 kills) — so a lookup in
  getSharedLootTables() can NEVER observe them, at any poll timing.
  EliteEntity does not override equals/hashCode (identity keying in the
  shared registry was ruled out as a cause).
- Build evidence: ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/sharedloot-votefix2-evidence-P-SHAREDLOOT-VOTE-TABLE-FIX2-20261207.md

## Fix (v78)
- VoteTableSeam now also binds the party registry by reflection
  (static field partyLootTables; instance fields eliteEntity, partyId)
  and findTable() searches BOTH registries: shared-registry identity
  fast path, then a scan matched by the pure core
  (SharedLootCore.pickVoteTable): table elite UUID first, then the
  kill party's id (PartyManager.getParty on the snapshot's reference /
  eligible players) — the party-id match covers a party table created
  by an EARLIER kill of the same party, whose eliteEntity still points
  at that earlier boss.
- Suppression now verifies and force-removes in BOTH registries
  (10.9.10's closeWithoutDistribution removes the table from NEITHER
  registry; the forced path already had to remove it from the shared
  one and now removes it from the party one too). Fail-safe order is
  unchanged: suppress + verify BEFORE any clone is delivered; any
  failure stands down and stock EliteMobs proceeds.
- The v77 poll is kept (harmless; covers the class-loot/dungeon path's
  registration timing). Debug now logs the found table's elite/party
  ids ("shared-loot vote table found: ... tableElite=... tableParty=...")
  so the GAP-4 re-proof can see which registry matched.
- KNOWN RESIDUE (for the re-proof to watch): a party table can hold
  pending loot from an earlier kill of the same party. Under v78 the
  first kill whose intercept resolves suppresses the shared party
  table and delivers that kill's own roll to the table participants
  intersected with its snapshot; if an earlier kill stood down for an
  unrelated reason (e.g. empty-roll) its pending vote entries would be
  cleared with the table. Watch the re-proof logs for multi-kill
  accumulation before the first suppression.

## Candidate
- **Candidate:** ExcelEMFixes-v78.jar
- ExcelEMFixes-v78.jar — 1,417,667 B / sha256
  20172431e19e3d2278e470a80d2c1dbbeece6236ae700496dbf6ebc839309baa
  at ~/workspace/sharedloot-votefix2-20261207/build/ExcelEMFixes-v78.jar
  (deterministic build: two consecutive builds byte-identical).
- Tests (Dec 7, 2026, this task): run-tests-shareddungeonloot.sh —
  CoreTestMain PASS 39/39 (incl. 9 new pickVoteTable checks: shared by
  elite UUID, party by elite UUID, party by party id for an earlier
  kill's table, foreign party not picked, elite match beats party
  match, null-party fallbacks), PluginYmlTestMain PASS 2/2,
  SeamBindTestMain PASS 5/5 against pinned EliteMobs 10.9.10 (incl.
  partyLootTables binds on the real jar). Main pack suite
  run-tests.sh: 2982 passed, 0 failed, exit 0.

## Live-jar gate (STOP on mismatch)
- Live plugins/ExcelEMFixes-v77.jar = 1,414,556 B /
  655723f03ebca7897d6d103dc7e6409051a1b795e35c6a0c50e3306590a86e40
  (installed Dec 7, 2026 per MANIFEST-ARCHIVE v77 record).
  Re-pull and re-hash at window start; STOP on mismatch.

## Scope
- JAR-ONLY swap: ExcelEMFixes-v77.jar -> ExcelEMFixes-v78.jar.
  NO config change (the shared-dungeon-loot module section is
  unchanged). NO data migration.
- Rollback: outgoing v77 jar renamed to ExcelEMFixes-v77.jar.bak in
  plugins/ (plus the byte-identical build copy at
  ~/workspace/sharedloot-votefix-20261207/build/ExcelEMFixes-v77.jar).
  Rollback = restore v77 jar + restart.

## Gates
- Standard failsafe discipline: own v2 marker with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6; emptiness
  list = 0/10 twice before the swap.

## Boot verify
- Log lines: "Shared Dungeon Loot module enabled"; "Vote-suppression
  seam: OK: ... partyLootTables bound=true"; guild OPEN 5 of 5;
  SEVERE 0 attributable to ExcelEMFixes; list-after 0/10.
- Marker: ~/workspace/sharedloot-votefix2-20261207/packet-v78/INSTALLED.txt

## After install
- P-GAP4-PARTY-PROOF delivery-leg re-proof is blocked on this build
  (its recheck fires on this task's Done; the session lane re-runs the
  mirror proof on v78). Do NOT close that task with this packet.
- Same-pass surfaces owed at install: ExcelWhatsNew in-game entry +
  ExcelGuide note + website What's New for the v78 party-loot fix
  (player-facing wording stays as the v77 entry promised: party
  dungeon loot delivers identical copies to the whole party — v78
  makes that actually work for party kills).
- GitHub records deposit for v78 is a follow-on (the v72–v77 chain
  deposit pattern, PR #369 precedent): file it when this task closes;
  do not entangle it with the install window.
