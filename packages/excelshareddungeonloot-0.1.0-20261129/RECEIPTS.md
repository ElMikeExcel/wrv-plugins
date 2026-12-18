# RECEIPTS — ExcelSharedDungeonLoot 0.1.0 (D139 Unit B)

Worker: W6, supervisor run 618, Nov 19, 2026. All live claims below carry
same-day (Nov 19, 2026) live-pull receipts (G1). No claim rests on disk
lineage, build folders, or older records.

## §A. Live pulls (Homebase route, no fallback)

### A1. W6 pull — ItemSettings.yml + Party.yml + plugins listing
- Script: `w6-pull.ps1` in this folder (also on the PC at
  `C:\Users\mikeexcel\muse-tools\w6-pull.ps1`).
- Pull dir (PC): `C:\Users\mikeexcel\muse-tools\w6-r618-sharedloot-pull\`
  — PULL-LOG.txt: pull started 2026-11-19 21:44:27 -06:00, finished
  21:44:30 -06:00; rclone ItemSettings exit 0, rclone Party exit 0,
  rclone lsjson exit 0.
- VM copy: `live-pull-20261119/w6-r618-sharedloot-pull/` in this folder.
- `plugins/EliteMobs/ItemSettings.yml` — 16,107 B / SHA-256
  `ed93bc3cf65460ce0f19bae52e9df5d27795c47917e983ef2747065966cc56bd`
  (PC Get-FileHash == VM sha256sum, exact match). Line 169:
  `putLootDirectlyIntoPlayerInventory: false`.
- `plugins/EliteMobs/Party.yml` — 8,511 B / SHA-256
  `22009a154a929c07916f2ec8d4abc8d9374c68c05d8f62ae46200c91b39fff56`
  (== W3's held-copy hash — live file unchanged since the held copy).
  Line 13: `lootVoteMaximumLifetimeSeconds: 120`.
- `live-plugins-lsjson.txt` — 548 entries (UTF-16 file as written by
  PowerShell Out-File; decoded as UTF-16 for the census). Exactly ONE
  EliteMobs jar live: `EliteMobs-10.9.10.jar`, 14,563,211 B, ModTime
  2026-11-14T11:23:35-06:00. No entry named `*SharedDungeonLoot*`
  (the plugin is not installed). Held-aside files present (not live):
  `EliteMobs-10.9.10.jar.held-20261114-pre-em10914`, 14,303,365 B
  (the 10.9.12 bytes); `EliteMobs-10.9.10.jar.bak-20261031-pre10912`,
  14,231,143 B.

### A2. W5 pull — live jar (reused, same-day, full receipt in W5.md)
- Pull: `C:\Users\mikeexcel\muse-tools\w5-d139-pull\`, started
  2026-11-19 21:34:16 -06:00, finished 21:34:24 -06:00, rclone exit 0;
  jar pulled separately 21:35–21:36 CST, rclone exit 0.
- VM copy: `~/workspace/dungeon-loot-d139-20261119/live-pull-20261119/w5-d139-pull/EliteMobs-10.9.10.jar`
  — 14,563,211 B / SHA-256
  `4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd`
  (PC-side Get-FileHash == VM sha256sum, exact match).
- This jar is the compile-only dependency of the build (pinned by
  SHA-256 in `ExcelSharedDungeonLoot/build.sh` and `run-tests.sh`).

## §B. EliteMobs API pins (javap, live jar + 10.9.12 cross-check)

All of the following were verified present with the signatures used by
the plugin, in BOTH jars. Live file (filename 10.9.10, internal version 10.9.14): A2 path above. 10.9.12 file:
`~/workspace/elitemobs-10.9.12/EliteMobs-10.9.12.jar`, 14,303,365 B /
`3d796000d1d1073dab3dfebbdeddf2a23b6a2e93a1a02ec8515a6ca6afdb9954`.

| Member | Verified in |
|---|---|
| `EliteMobDeathEvent` — NOT cancellable (0 Cancellable/isCancelled matches) | live, 10.9.12 |
| `DungeonBossLockoutHandler.onInstancedBossDeath` — @EventHandler(LOW) | live, 10.9.12 |
| `CustomBossDeath.onEliteMobDeath` — @EventHandler(HIGHEST) | live, 10.9.12 |
| `DungeonBossLockoutHandler.processLockouts(InstancedBossEntity, Set, int)` public static | live, 10.9.12 |
| `DungeonBossLockoutHandler.getBossIdentifier(InstancedBossEntity)` public static | live, 10.9.12 |
| `PartyManager.shouldUsePartyLoot(Player, EliteEntity)` public static | live, 10.9.12 |
| `PartyManager.expandSharedCreditParticipants(Collection, EliteEntity)` public static | live, 10.9.12 |
| `PartyManager.getNearbyMembers(Player, Location)` / `(Party, Location)` public static | live, 10.9.12 |
| `SharedLootTable.addPartyLoot(EliteEntity, Player, ItemStack[, String, Collection])` public static | live, 10.9.12 |
| `SharedLootTable.getSharedLootTables()` public static | live, 10.9.12 |
| `SharedLootTable.closeWithoutDistribution()` private; fields `participants`, `distributionTask`, `closed`, `loot` private | live, 10.9.12 |
| `SharedLootTable.addLoot` schedules distribution `1200L` ticks | live, 10.9.12 |
| `CustomLootTable.bossDrop(Player, int, Location, EliteEntity[, boolean])` public | live, 10.9.12 |
| `CustomLootTable.getEntries()` public | live, 10.9.12 |
| `EliteCustomLootEntry.generateItemStack(int, Player, EliteEntity)` public | live, 10.9.12 |
| `EliteCustomLootEntry.willDrop(Player[, EliteEntity])` public | live, 10.9.12 |
| `EliteCustomLootEntry.isEquipment()` / `isClassLoot()` public | live, 10.9.12 |
| `ClassLootCoverage.enabled(CustomBossEntity)` / `generate(CustomBossEntity, int, Player)` public static | live, 10.9.12 |
| `PlayerData.isInMemory(UUID)` / `getDungeonBossLockout(UUID)` public static | live, 10.9.12 |
| `DungeonBossLockout.isLockedOut(String)` public | live, 10.9.12 |
| `CustomBossEntity.getCustomBossesConfigFields()` public | live, 10.9.12 |
| `CustomBossesConfigFields.getCustomLootTable()` / `getUniqueLootList()` public | live, 10.9.12 |
| `InstancedBossEntity.getDungeonInstance()` / `getLockoutPlayers()` public | live, 10.9.12 |
| `DungeonInstance.forWorld(UUID)` public static | live, 10.9.12 |
| `MatchInstance.getPlayerInstance(Player)` public static; `getParticipants()` / `getPlayers()` public | live, 10.9.12 |
| `ItemSettingsConfig.isPutLootDirectlyIntoPlayerInventory()` public static | live, 10.9.12 |
| `PartyConfig` — only loot key is `lootVoteMaximumLifetimeSeconds` (no vote on/off key) | live, 10.9.12 |

## §C. Build + test evidence (this folder)

- Candidate: `ExcelSharedDungeonLoot-0.1.0.jar` — 18,101 B / SHA-256
  `a24f5410f234e11f33d8ca9a4faaa4a61071f1ce0cad9e742e7acc0c00ffa49d`.
- Deterministic rebuild: second build to `/tmp/rebuild-check2.jar`
  produced the identical hash `a24f5410…ffa49d` (byte-identical).
  (An earlier candidate `59c6cf38…c4ea`, 18,099 B, was superseded by the
  plugin.yml YAML fix — see rig run 1 in RIG-RESULTS.md.)
- Source: `ExcelSharedDungeonLoot/` (4 sources + 3 test mains) + source zip (see
  SHA256SUMS in this folder).
- Tests (`ExcelSharedDungeonLoot/run-tests.sh`, JDK 25, `--release 21`):
  Run A CoreTestMain 21/21 PASS (eligibility 9, roll filter 8, delivery
  plan 4); Run A2 PluginYmlTestMain 2/2 PASS (plugin.yml + config.yml
  parse under SnakeYAML, as Paper does — added after rig run 1 caught an
  unquoted-colon YAML break); Run B SeamBindTestMain 3/3 PASS (positive
  bind vs the pinned live jar, negative bind fails closed, null-table
  calls fail closed). Total 26/26 PASS.
- Rig: `rig-0.1.0/` — RIG-RESULTS.md + boot.log + cmdfile.txt
  (Paper 26.3-231 scratch rig, live EliteMobs (internal 10.9.14) swapped
  in for the rig's 10.9.12, candidate jar SHA-verified before boot).
  Run 2 PASS: plugin loads + enables beside live EM, seam binds OK at
  runtime, `/sharedloot status` answers from console, SEVERE 0.
  Run 1 FAILED on the invalid plugin.yml (fixed + regression-tested).
