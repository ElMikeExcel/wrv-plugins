# RECEIPTS — P-EMGUIDE-BROKEN-ROUTES-20261202 (ExcelEMFixes v49)

## G1 live premise (Dec 2, 2026, this lane)
- live-pull/ExcelEMFixes-v46-live.jar (Homebase bridge pull by the
  first relay lane, on disk in this folder; re-hashed by this lane
  Dec 2, 2026, 20:21 CT): 910,300 B /
  201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0
  — matches the v47/v48 packets' live gate hash.
- live-pull/EliteMobs-live.jar (same pull): 7822a42a838b95528d7427
  def3a3bcff8cf3d94cde0ccae263373d5b7ef1b1b6. The mirror/snapshot
  EliteMobs jar (file name EliteMobs-10.9.10.jar) hashes to the
  same value — live EliteMobs = mirror EliteMobs byte-for-byte.
- Absence premise: NO clarity-menus.yml exists in the live/mirror
  ExcelEMFixes data folder (positive directory listing of the
  mirror plugins\ExcelEMFixes folder via bridge, Dec 2, 2026,
  ~20:10 CT: config.yml + .bak files, drops-index.yml,
  quest-destinations.yml, seal-restore.yml, tracker-catalog.yml,
  ledgers/logs — no clarity-menus.yml). The jar's bundled
  clarity-menus.yml is therefore the live route table; a jar swap
  changes the routes with no data-folder file to place.

## EliteMobs API verification (javap, JDK 25, this lane)
Every EmMenuBridge call verified present with the exact signature
in BOTH the live EliteMobs jar (above) and the compile libs jar
(EliteMobs-10.9.10.jar):
- CustomShopMenu.customShopInitializer(Player) — static
- ProceduralShopMenu.shopInitializer(Player) — static
- RepairMenu.constructRepairMenu(Player)
- ItemEnchantmentMenu(Player) — constructor
- EliteScrollMenu(Player) — constructor
- UnbindMenu.constructUnbinderMenu(Player)
- SkillBonusMenu.openWeaponSelectMenu(Player) — static
- EconomyHandler.checkCurrency(UUID) -> double
- EconomyHandler.formatCurrency(double) -> String
- PlayerData.getQuests(UUID) -> List<Quest>
- Quest.getQuestName() -> String

## Mirror refresh verification (snapshot-12022026.2008)
Latest snapshot: D:\muse-servers\backups\snapshot-12022026.2008.
Via bridge Get-FileHash, Dec 2, 2026, ~20:12 CT:
- snapshot ExcelEMFixes-v46.jar 201b1742... = mirror copy 201b1742...
- snapshot EliteMobs-10.9.10.jar 7822a42a... = mirror copy 7822a42a...
Refresh verified for both surfaces under test; the candidate swap
then replaced exactly the ExcelEMFixes surface.

## Mirror proof (receipts/mirror-boot-v49.log)
- Prep script v49-prep.ps1 on the mirror host verified the
  candidate's SHA-256 on the PC side before swapping
  (4B6C9DEE... match), renamed mirror v46 jar to .proof-bak,
  held ExcelRestartCountdown-1.2.0.jar (.held); DungeonRig.jar
  absent on the mirror (hold-miss, same as the v47 lane noted).
- Boot log: "ExcelEMFixes v49 ready — modules: [... clarity-menus
  ...]" (31 modules), "Done (46.355s)", SEVERE count 0.
- Restore (v49-restore-result.txt on the mirror host): RCON stop
  ("Stopping the server"), port 25566 free, v49 jar removed, v46
  jar restored byte-identical (201b1742...), .held count 0,
  v49 leftovers 0, mirror stopped.
