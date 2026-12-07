# excelemfixes-v78-20261207 — BUILD RECORD

Single-version increment v77→v78 on the cumulative
lineage; the deposited source tree is the cumulative
v78 tree (build folder of record:
~/workspace/sharedloot-votefix2-20261207/build, copied
fresh from the v77 tree; only the shareddungeonloot
module, plugin.yml version, and test version pins
changed from v77).

v78 change: SharedDungeonLoot vote-table fix round 2 —
search BOTH EliteMobs SharedLootTable registries.
VoteTableSeam binds partyLootTables (static) plus
eliteEntity / partyId (instance) by reflection;
findTable(elite, eliteUuid, partyId) uses the shared-
registry identity fast path, then a both-registries
scan matched by SharedLootCore.pickVoteTable (elite
UUID first, party id second — the party-id match
covers a persistent party table created by an earlier
kill of the same party). suppress()/verifySuppressed()
verify and force-remove in BOTH registries (EliteMobs
10.9.10 closeWithoutDistribution removes from neither).
DungeonLootListener resolves the party id fresh per
poll attempt via PartyManager.getParty and debug-logs
the found table's elite/party ids. Fail-safe order
unchanged: suppress + verify BEFORE any clone delivery;
if the party registry alone fails to bind, a party
table's suppression cannot verify and the listener
stands down. The v77 bounded poll is kept.

Known residue (named for the GAP-4 re-proof): a party
table can hold pending loot from an earlier kill of
the same party; the first resolving intercept
suppresses the shared party table and delivers its own
kill's roll to table-participants ∩ snapshot — an
earlier kill that stood down for an unrelated reason
(empty roll) could have its pending entries cleared
with the table.

Tests (v78 tree, Dec 7, 2026; jar
20172431e19e3d2278e470a80d2c1dbbeece6236ae700496dbf6ebc839309baa):
- run-tests-shareddungeonloot.sh: CoreTestMain PASS
  39/39 (30 v77 checks + 9 new pickVoteTable checks);
  PluginYmlTestMain PASS 2/2; SeamBindTestMain PASS
  5/5 against pinned EliteMobs 10.9.10, including
  "party registry (partyLootTables) bound (v78)".
- run-tests.sh (main pack suite): 2982 passed,
  0 failed, exit 0.
- Build: ./build.sh twice — byte-identical
  (deterministic).

Install status at deposit time: v78 is filed in the
WRV install queue (packet in packets/v78/; JAR-ONLY
v77→v78 swap, live-jar gate v77
655723f03ebca7897d6d103dc7e6409051a1b795e35c6a0c50e3306590a86e40);
not yet installed. The GAP-4 party re-proof is gated
on v78 going live.
