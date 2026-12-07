# excelemfixes-v77-20261207 — BUILD RECORD

Cumulative chain v72→v77 on the v71 lineage; the
deposited source tree is the cumulative v77 tree
(build folder of record:
~/workspace/sharedloot-votefix-20261207/build).

v77 change (the head of the chain): SharedDungeonLoot
vote-table poll fix — DungeonLootListener.intercept
polls EliteMobs' SharedLootTable over a bounded window
(VOTE_TABLE_POLL_INTERVAL_TICKS=10,
VOTE_TABLE_POLL_MAX_ATTEMPTS=21, first lookup at +1
tick, last at tick 201) instead of standing down on
the first "no-vote-table" miss.

Tests (v77 tree, Dec 7, 2026; jar
655723f03ebca7897d6d103dc7e6409051a1b795e35c6a0c50e3306590a86e40):
- shareddungeonloot: CoreTestMain PASS 30/30 (incl.
  all 9 vote-table poll assertions); PluginYmlTestMain
  PASS 2/2; SeamBindTestMain PASS 3/3 against pinned
  EliteMobs 10.9.10.
- run-tests.sh (main pack suite): exit 0, 0 failures.
- eliteladder: 278 passed, 0 failed. guildgate: ALL
  PASS. rewardguard: PASS. seallog: 4/4.
- Pre-existing, NOT v77-caused (the v77 diff touches
  only the shareddungeonloot module): expansions
  WatcherTest 56 pass / 4 fail — stale band
  expectations after the Binder re-level / Diamond
  band / v71 M-11 data changes; sealalerts 24/28 —
  4 webhook tests fail with HttpTimeoutException
  against the local stub in the VM environment.
  Recorded honestly in the fleet evidence record for
  P-SHAREDLOOT-VOTE-TABLE-FIX-20261207.

Installs:
- v77: window wrv-install-failsafe-20261207-0652,
  Mon Dec 7, 2026, 06:53–06:59 CST — Done (33.110s),
  SEVERE 0, "Shared Dungeon Loot module enabled",
  guild OPEN 5 of 5, live-jar gate v76 exact.
  Marker: packets/v77/INSTALLED.txt.
