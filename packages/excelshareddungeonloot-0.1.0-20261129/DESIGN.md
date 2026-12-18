# DESIGN — ExcelSharedDungeonLoot 0.1.0 (D139 Unit B)

Worker: W6, supervisor run 618, Nov 19, 2026. D139 (Mike, 9:16 PM): shared
dungeon loot for everyone (no split). Decisions: D142 — mechanics = IDENTICAL
COPY of the boss loot per eligible participant ("everyone gets the same
loot"); eligibility = party members in the instance at boss kill. D143 —
route = NEW small Excel plugin (cleanest rollback: delete one jar).

## 0. Version correction (FLAG, supervisor attention)

W3 built this unit's plan on EliteMobs **10.9.12**. W5's fresh live pull
tonight (21:34–21:36 CST) proved the live FILENAME is
`EliteMobs-10.9.10.jar` (14,563,211 B, SHA-256
`4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd`,
ModTime 2026-11-14T11:23:35-06:00; exactly one EliteMobs jar in live
`plugins/`, 548 entries). The rig boot in this leg proved one step
further: that jar's own `plugin.yml` says `version: 10.9.14`
("Enabling EliteMobs v10.9.14"), i.e. **live EliteMobs is 10.9.14 by its
own version string, wearing a 10.9.10 filename**. (The 10.9.12 jar's
internal version is genuinely 10.9.12 — checked the same way.) So both
earlier labels were wrong in different ways: W3's 10.9.12 (staged Oct 31,
held Nov 14 as `EliteMobs-10.9.10.jar.held-20261114-pre-em10914`, never
installed) and W5's 10.9.10 (filename, not version). **This plugin is
built and pinned against the live BYTES (SHA-256 `4a6bc4a7…`), which is
what matters:** every API pin below was verified by javap against that
exact jar, and the rig booted it as 10.9.14. The install packet's
live-jar gate cites filename + SHA-256 + internal version 10.9.14, and
the install lane must still confirm console `em version` at install
time (expected: 10.9.14).

## 1. Why a plugin, and why this shape (bytecode-grounded)

EliteMobs (live jar) has no loot-mode config key (W3 §2; re-verified here:
`PartyConfig` carries only `lootVoteMaximumLifetimeSeconds` among
loot keys; no vote on/off key exists). The split is the party Need/Greed
vote, entered per loot entry inside EliteMobs itself. There is NO public
API to cancel a vote once entered: `SharedLootTable.getLoot()` returns a
copy, there is no remove/close method, and `EliteMobDeathEvent` is not
cancellable (0 `Cancellable`/`isCancelled` matches in javap output).
So the plugin does NOT try to pre-empt EliteMobs' roll. It intercepts
after the roll, suppresses the vote table, and delivers its own single
roll. The full call chain (javap `-p -c` over the live jar — filename
10.9.10, internal version 10.9.14, SHA-256 `4a6bc4a7…`;
identical in 10.9.12):

- `DungeonBossLockoutHandler.onInstancedBossDeath` — `@EventHandler(LOW)`:
  for an `InstancedBossEntity` with a dungeon instance and
  `dungeonLockoutMinutes > 0`, builds the candidate set as
  `damagers.keySet() + PartyManager.expandSharedCreditParticipants(damagers, boss)`,
  calls `processLockouts(boss, candidates, minutes)` (public static), which
  skips NPC-metadata players and players with no EliteMobs data in memory,
  returns the already-locked-out set, applies FRESH lockouts to everyone
  else, and stores the locked-out set on the boss
  (`setLockoutPlayers`). Lockout is therefore applied BEFORE loot.
- `CustomBossDeath.onEliteMobDeath` — `@EventHandler(HIGHEST)`:
  `doLoot` skips locked-out players, then for each remaining damager calls
  `CustomLootTable.bossDrop(player, level, loc, entity)` (full table) and
  for each remaining shared-credit non-damager calls
  `bossDrop(..., true)` — the flag means equipment-only (non-equipment
  Elite entries are skipped). Inside `bossDrop`, each entry goes through
  `directDrop` (live `putLootDirectlyIntoPlayerInventory` is **false**,
  see §4, so the physical-drop path is taken) or `locationDrop`, both
  funnelling into private `groupDelivery`, which calls public
  `PartyManager.shouldUsePartyLoot(player, eliteEntity)` and, when true,
  `SharedLootTable.addPartyLoot(...)` — the vote entry point.
- `SharedLootTable.addLoot` schedules distribution with
  `scheduleDistribution(1200L)` = 1200 ticks = 60 seconds. The vote
  cannot resolve before that (players must also see the vote prompt and
  click). The plugin's +1 tick intercept is 1199 ticks ahead of it.

## 2. The intercept (two phases, fail-safe order)

Phase 1 — LOWEST listener on `EliteMobDeathEvent`. Runs BEFORE the LOW
lockout handler, so the lockout read is pre-mutation (a post-lockout read
could not tell a just-earned lockout from an old one). Only for
`InstancedBossEntity` with a non-null `DungeonInstance` and a non-empty
`uniqueLootList`. Snapshot (keyed by elite UUID, pruned after 60 s):
eligible = `computeEligible(damagers ∪ expandSharedCreditParticipants,
lockedOut, npc, notInMemory)` — the same input set and the same
exclusions as `processLockouts`, read through public APIs
(`PlayerData.isInMemory`, `PlayerData.getDungeonBossLockout(uuid)`,
`DungeonBossLockout.isLockedOut(DungeonBossLockoutHandler.getBossIdentifier(boss))`).
Reference player = top damager by damage share.

Phase 2 — MONITOR listener schedules a +1 tick sync task. The task:
1. `SharedLootTable.getSharedLootTables().get(elite)` — null means no vote
   happened (solo kill / all-personal): stand down, EliteMobs delivered.
2. Delivery set = reflected vote `participants` ∩ snapshot (snapshot is
   lockout-authoritative, the table set is vote-authoritative). If the
   reflected read fails, the snapshot alone is used. Empty set: stand down
   WITHOUT suppressing (suppressing would destroy loot).
3. Single roll (D142): iterate the boss `CustomLootTable` entries once;
   keep Elite equipment entries that are not class loot and pass
   `willDrop(refPlayer, boss)`; `generateItemStack(level, refPlayer, boss)`
   once per kept entry. Class loot: one `ClassLootCoverage.generate(boss,
   level, refPlayer)` when `ClassLootCoverage.enabled(boss)`. Empty roll:
   stand down WITHOUT suppressing (the stock vote distributes its own
   rolls instead).
4. Suppress FIRST via the seam (§3), verify, and ONLY then deliver.
   Suppression failure: stand down WITHOUT delivering (the vote will
   distribute; delivering as well would duplicate every item).
5. Deliver clones: per eligible player still online in the boss world,
   `inventory.addItem(clone)` per rolled item; overflow drops naturally at
   the player's location; one chat line per player. Counters logged.

Stand-down reasons recorded: `no-vote-table`, `empty-delivery-set`,
`empty-roll`, `no-reference-player`, `not-deliverable`, `seam-failed`,
`not-custom-boss`.

## 3. The vote-suppression seam (reflection, one place)

`VoteTableSeam` is the only class touching EliteMobs internals by
reflection. Resolved members (verified present in the live jar AND 10.9.12):
class `com.magmaguy.elitemobs.items.customloottable.SharedLootTable`;
private method `closeWithoutDistribution()`; private fields
`participants` (`LinkedHashMap<UUID, Player>`), `distributionTask`,
`closed`, `loot`. Bytecode note: `closeWithoutDistribution()` sets
`closed=true`, cancels the distribution task and cleans up loot menus —
it does NOT remove the table from the registry and does NOT clear the
entries, so the seam verifies `closed && task-gone && registry-removed`
and, when the primary close does not verify, runs a forced path (cancel
task, clear `loot`, set `closed=true`, remove from the public registry)
and verifies again. `distribute()` itself returns early when `closed`,
so a closed table can never distribute even if a verification step
were ever skipped. Any failure returns false and the caller stands down
without delivering. Seam resolution is logged at enable
(`/sharedloot status` reports it); a failed resolution means every
intercept stands down and stock behaviour proceeds.

## 4. Deliberate deviations and decisions (recorded, not hidden)

- **Delivery is to inventory, not a physical drop.** Live
  `ItemSettings.yml` line 169: `putLootDirectlyIntoPlayerInventory: false`
  — EliteMobs drops dungeon boss loot physically. N identical physical
  copies at the boss location would scatter, merge and confuse; inventory
  delivery (`addItem`, overflow dropped at the player) is the only sane
  shared-copy path. The personal deliveries EliteMobs makes itself are
  untouched and still drop physically, as today.
- **Class loot is rolled once, with the reference player's class.**
  `ClassLootCoverage.generate(boss, level, player)` is class-specific; one
  roll means everyone receives a copy of the top damager's class item.
  Per-class rolls were rejected: they contradict D142's literal reading
  ("everyone gets the same loot"). Whether class loot is even enabled for
  Primis bosses is unknown from config — the plugin handles both branches
  and logs the outcome; live proof must check it.
- **Reference player = top damager.** `willDrop` / difficulty matching
  need one player; the top damager is the natural killer reference.
  A party of mixed levels receives loot rolled at the top damager's
  level — the same level EliteMobs itself uses for the damager pass.
- **The vote table's own rolls are discarded, not reused.** The table
  holds the UNION of per-participant rolls (one roll per participant per
  entry), not one roll — cloning its contents to everyone would multiply
  loot by the participant count. The single roll replaces it.
- **Eligibility mirrors the vote's set, not the 10% damage rule.**
  D142 as specified: party members in the instance at boss kill, via
  EliteMobs' own `expandSharedCreditParticipants` — the same set the vote
  uses. Players who dealt damage but are not in the party are covered by
  the damagers half of the same set, exactly as EliteMobs computes it.

## 5. What stays untouched (spec)

- Per-player lockout gating in front of delivery: the snapshot is taken
  pre-lockout and lockout is never bypassed — a locked-out member gets no
  shared copy while an eligible member does (live proof control).
- Coins, Elite Scrolls, custom non-equipment items: never in the roll
  filter, never in the vote; EliteMobs delivers them personally as today.
- Party dungeon entry / ready checks: no party code is called except the
  read-only `expandSharedCreditParticipants` / `getNearbyMembers` family.
- No EliteMobs file, config value or data file is written. No player data
  is deleted. The plugin writes only its own config and log lines.

## 6. Reversibility and failure modes

Delete `ExcelSharedDungeonLoot-0.1.0.jar` → stock vote returns on next
boot. If the seam fails to bind on a future EliteMobs update, every
intercept stands down and the stock vote proceeds (logged + counted);
loot is never duplicated or destroyed by this plugin in any failure path
it controls. If EliteMobs is absent, the plugin logs the link DOWN and
does not register the listener. `/sharedloot status` (console/op) shows
version, EliteMobs link, seam state and all counters.

## 7. Proof owed (live, named tester — not a gate for filing)

Party of 2+ (Marvin or Jester) runs a dungeon boss: EVERY participant
receives their own identical copy of the boss gear in inventory and NO
Need/Greed vote prompt appears for that loot. Controls: solo run first
(solo loot unchanged); lockout control (a locked-out member gets no loot
while an eligible member does); class-loot check (whether a class item
appears and whether it matches the top damager's class). Admin assist:
`DungeonResetLockoutCommand` exists in the jar for re-testing without
waiting out a lockout. Same-pass surfaces owed after install (not done by
this worker): Guide knowledge/intents, website pair, What's New BOTH
surfaces, broadcaster tips check, in-game menus check.
