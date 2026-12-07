# ExcelEMFixes v78 — Changelog

Release date: Dec 7, 2026
Jar: ExcelEMFixes-v78.jar — 1,417,667 bytes
SHA-256: 20172431e19e3d2278e470a80d2c1dbbeece6236ae700496dbf6ebc839309baa
Previous version: v77 (655723f03ebca7897d6d103dc7e6409051a1b795e35c6a0c50e3306590a86e40)

## Fixed
- SharedDungeonLoot: party dungeon kills now actually
  deliver shared loot. Root cause (proven from
  EliteMobs 10.9.10 bytecode): SharedLootTable keeps
  two registries — sharedLootTables (the only one with
  a public getter) and partyLootTables (keyed by party
  id, no public getter). Legacy-format Catacombs boss
  loot entries (filename + chance only, no
  difficultyid) route exclusively to the party
  registry, so the v71/v77 lookup in
  getSharedLootTables() could never observe a party
  vote table at any poll timing. In the v77 mirror
  re-proof this produced 13/13 party kills standing
  down "no-vote-table" with 0 deliveries, and exactly
  one vote announcement (the party table persists
  across kills and announces only at creation).

## Changed
- VoteTableSeam: also binds partyLootTables (static)
  and the eliteEntity / partyId instance fields by
  reflection. findTable(elite, eliteUuid, partyId):
  shared-registry identity fast path, then a
  both-registries scan matched by the new pure core
  SharedLootCore.pickVoteTable — elite UUID first,
  party id second (covers a persistent party table
  whose eliteEntity still points at an earlier kill).
- DungeonLootListener: lookup goes through
  seam.findTable with the party id resolved fresh per
  poll attempt via PartyManager.getParty (reference
  player, then eligible participants). On a find,
  debug logs "shared-loot vote table found: ...
  tableElite=... tableParty=..." so proofs can see
  which registry matched.
- Suppression: suppress()/verifySuppressed() now
  verify and force-remove the table in BOTH
  registries (EliteMobs 10.9.10
  closeWithoutDistribution() removes it from neither).

## Unchanged / safety
- The v77 bounded vote-table poll is kept (covers
  dungeon/class-loot registration timing).
- Fail-safe order unchanged: suppress + verify BEFORE
  any clone delivery; any failure stands down and
  stock EliteMobs proceeds. If the party registry
  alone fails to bind, the seam still resolves but a
  party table's suppression cannot verify, so the
  listener stands down.
- No config change; no data migration. JAR-only swap
  v77 → v78; rollback is restoring the v77 jar.

## Known issue / residue
- A party table can hold pending loot from an earlier
  kill of the same party. The first resolving
  intercept suppresses the shared party table and
  delivers its own kill's roll to
  table-participants ∩ snapshot; an earlier kill that
  stood down for an unrelated reason (empty roll)
  could have its pending entries cleared with the
  table. The GAP-4 re-proof watches for multi-kill
  accumulation before first suppression.

## Tests
- SharedDungeonLoot: CoreTestMain 39/39 PASS (incl. 9
  new pickVoteTable checks: shared by elite UUID;
  party by elite UUID; party by party id for an
  earlier kill's table; foreign party not picked;
  elite match beats party match; null-party
  fallbacks; empty/null lists), PluginYmlTestMain
  2/2 PASS, SeamBindTestMain 5/5 PASS against pinned
  EliteMobs 10.9.10 (incl. partyLootTables binding).
- Full pack suite run-tests.sh: 2982 passed, 0 failed.
- Deterministic build: two consecutive builds
  byte-identical.
