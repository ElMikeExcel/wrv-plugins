# INSTALL PACKET - ExcelSharedDungeonLoot 0.1.0 (D139 Unit B)

Lint: 5965 B / max line 195 / non-ASCII 0
Status: FILE-READY by W6 (supervisor run 618, Nov 19, 2026). NOT FILED.
No install, no panel touch, no MANIFEST filing by this worker.

## PENDING - ExcelSharedDungeonLoot 0.1.0 (2026-11-19)
- **Packet:** `~/workspace/shared-dungeon-loot-20261119/INSTALL-PACKET.md`
- **Design:** `~/workspace/shared-dungeon-loot-20261119/DESIGN.md`
  (11,669 B / SHA-256 `6c0363bd8545820300aeaedef43f82689d52dc98aa74d98c39ad1413f870fb62`)
- **Live-premise receipts (REQUIRED - G1):** every live-state claim in
  this packet is receipted in
  `~/workspace/shared-dungeon-loot-20261119/RECEIPTS.md`
  (6,856 B / SHA-256 `224b6f1da2ae6bf2cf4a082ebd00aaa001b0df7eff65c48a59d697ed91fb327a`):
  - Live EliteMobs jar is `plugins/EliteMobs-10.9.10.jar`, 14,563,211 B /
    SHA-256 `4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd`,
    internal version 10.9.14 - receipt: W5 live pull 2026-11-19
    21:34-21:36 CST, Homebase rclone, exit 0 (RECEIPTS.md Sec. A2).
  - No `ExcelSharedDungeonLoot` jar or dir exists live - receipt: W6
    live `plugins/` lsjson, 548 entries, 2026-11-19 21:44:27-21:44:30
    CST, Homebase rclone, exit 0 (RECEIPTS.md Sec. A1).
  - Live `ItemSettings.yml` line 169
    `putLootDirectlyIntoPlayerInventory: false` (16,107 B /
    `ed93bc3c...56bd`) - receipt: W6 live pull, same run (RECEIPTS.md Sec. A1).
  - Live `Party.yml` line 13 `lootVoteMaximumLifetimeSeconds: 120`
    (8,511 B / `22009a15...`) - receipt: W6 live pull, same run (Sec. A1).
- **Candidate:** `~/workspace/shared-dungeon-loot-20261119/ExcelSharedDungeonLoot-0.1.0.jar`
  - 18,101 B / SHA-256 `a24f5410f234e11f33d8ca9a4faaa4a61071f1ce0cad9e742e7acc0c00ffa49d`;
  tests 26/26 PASS (Core 21/21 + PluginYml 2/2 + SeamBind 3/3);
  rig PASS (Paper 26.3-231 + live EM bytes, SEVERE 0, seam binds OK,
  `/sharedloot status` answers from console). Deterministic rebuild
  reproduces the candidate hash exactly.
- **Live-jar gate (STOP on mismatch):** live file
  `plugins/EliteMobs-10.9.10.jar` = 14,563,211 B /
  `4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd` -
  sourced from the live-premise receipt above, never from lineage.
  Console `em version` at install time must read 10.9.14 (the jar's
  internal version; the filename says 10.9.10 - see DESIGN.md Sec. 0).
  Any other jar hash or version = STOP and escalate.
- **Staged artifacts:** `~/workspace/shared-dungeon-loot-20261119/`
  (SHA256SUMS in the folder; `sha256sum -c SHA256SUMS` -> 2/2 OK) -
  candidate jar + source zip
  (`ExcelSharedDungeonLoot-0.1.0-source.zip`, 19,093 B /
  `1792d442cd39d76a96cd3aed43cb384a715519343efde1faf5d6dd88e3d817ed`).
  No config is staged: the jar ships its own default config.yml.
- **Scope:** ADD one new plugin jar
  (`plugins/ExcelSharedDungeonLoot-0.1.0.jar`); create its config dir
  on first boot (defaults: enabled=true, debug=false). What does NOT
  change: no EliteMobs file, config value, or data file is touched; no
  other plugin is touched; no player data is deleted; no world content
  changes. Removing the jar restores stock EliteMobs behaviour.
- **Gates:** marker discipline with re-checks before Shut Down and
  before Start; BACKUP FIRST + cap-at-6 (name prunees; never the Daily
  newest or the two newest manuals); emptiness `list` = 0/10 twice.
  (Jar-add install: no reload-only exemption; the plugin enables on boot.)
- **Boot verify:** log lines verbatim -
  `[ExcelSharedDungeonLoot] Enabling ExcelSharedDungeonLoot v0.1.0`,
  `[ExcelSharedDungeonLoot] EliteMobs link: UP - 10.9.14`,
  `[ExcelSharedDungeonLoot] Vote-suppression seam: OK: closeWithoutDistribution + participants/distributionTask/closed/loot bound on com.magmaguy.elitemobs.items.customloottable.SharedLootTable`,
  `[ExcelSharedDungeonLoot] ExcelSharedDungeonLoot v0.1.0 enabled (enabled=true, debug=false).`;
  guild LOCKED 5 of 5; SEVERE 0 attributable. Console
  `sharedloot status` must print the same link + seam lines and
  `Counters: snapshots=0 intercepts=0 ...` before any boss kill.
  Marker: `~/workspace/shared-dungeon-loot-20261119/INSTALLED.txt`
  (written by the install lane when installed).
- **Same-pass surfaces:** owed after install (not done by this worker):
  Guide knowledge/intents, website pair, What's New BOTH surfaces
  (website + in-game changelog), broadcaster tips check, in-game menus
  check.
- **Proof owed after install:** party of 2+ (Marvin or Jester) runs a
  dungeon boss; EVERY participant receives their own identical copy of
  the boss gear in inventory and NO Need/Greed vote prompt appears for
  that loot. Controls: solo run first (solo loot unchanged); lockout
  control (a locked-out member gets no loot while an eligible member
  does); class-loot check (whether a class item appears and whether it
  matches the top damager's class). Admin assist:
  `DungeonResetLockoutCommand` exists for re-testing without waiting
  out a lockout. A proof is only discharged by the tester's own
  report/screenshot.
- **Marker on install:** `~/workspace/shared-dungeon-loot-20261119/INSTALLED.txt`

## Verification by script output

- `sha256sum -c SHA256SUMS` in the build folder -> `ExcelSharedDungeonLoot-0.1.0.jar: OK`
  and `ExcelSharedDungeonLoot-0.1.0-source.zip: OK` (2/2 OK).
- Rebuild check: `./build.sh /tmp/rebuild-check.jar` in
  `ExcelSharedDungeonLoot/` -> SHA-256 `a24f5410...ffa49d` (== candidate).
- Tests: `./run-tests.sh` in `ExcelSharedDungeonLoot/` -> CoreTestMain
  PASS 21/21, PluginYmlTestMain PASS 2/2, SeamBindTestMain PASS 3/3.
- Rig: `rig-0.1.0/boot.log` - `grep -c SEVERE boot.log` -> 0;
  `grep "Vote-suppression seam: OK" boot.log` -> 1 hit at enable;
  `grep "sharedloot status" -A4` shows the console status output.
- Live-jar gate at install: `Get-FileHash` of live
  `plugins/EliteMobs-10.9.10.jar` (Homebase route) == `4a6bc4a7...44bd`
  and console `em version` reads 10.9.14; else STOP.
