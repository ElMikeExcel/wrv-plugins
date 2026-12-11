package excelemfixes.exceldrops;
import java.nio.file.*;
import java.util.*;
/** Caller-integration test (v83): fails when the chest-creation entry
 *  point has no caller — the exact gap the 12/12 pure-logic harness
 *  could not see on v82. Run with the v83 source root as arg[0]. */
public final class ExcelDropsWiringTest {
  static int pass=0, fail=0;
  static void check(String n, boolean c){ if(c){pass++; System.out.println("PASS "+n);} else {fail++; System.out.println("FAIL "+n);} }
  static String read(Path p) throws Exception { return Files.readString(p); }
  public static void main(String[] a) throws Exception {
    Path src = Paths.get(a[0]).resolve("src/excelemfixes/exceldrops");
    String listener = read(src.resolve("ExcelDropsBossListener.java"));
    String fix = read(src.resolve("ExcelDropsFixModule.java"));
    String module = read(src.resolve("ExcelDropsModule.java"));
    check("listener-calls-handleTrackedBossDeath", listener.contains("handleTrackedBossDeath"));
    check("listener-listens-EliteMobDeathEvent", listener.contains("EliteMobDeathEvent"));
    check("fixmodule-calls-onTrackedBossDeath", fix.contains("drops.onTrackedBossDeath("));
    check("fixmodule-registers-boss-listener", fix.contains("registerEvents(new ExcelDropsBossListener(this)"));
    check("fixmodule-registers-gui-listener", fix.contains("registerEvents(this, ctx.plugin())"));
    check("gui-click-handler", fix.contains("onGuiClick") && fix.contains("InventoryClickEvent") && fix.contains("ExcelDropsChestHolder"));
    // LEG 5 (FO-DROP-1796883822733): dedicated GUI class, 27 slots, lore=status, anchor open
    String gui = read(src.resolve("ExcelDropsChestGui.java"));
    check("gui-openChest", gui.contains("Bukkit.createInventory(new ExcelDropsChestHolder"));
    check("leg5-gui-27-slots", gui.contains("GUI_SIZE = 27") && gui.contains("Bukkit.createInventory(new ExcelDropsChestHolder(chest.chestId)") && gui.contains("GUI_SIZE, TITLE"));
    check("leg5-gui-one-slot-per-item", gui.contains("inv.setItem(i, view)") && gui.contains("chest.items.get(i)"));
    check("leg5-gui-lore-is-item-status", gui.contains("statusLine(item, chest.eligible.size())") && gui.contains("Status: UNROLLED") && gui.contains("Status: ROLLING") && gui.contains("Status: WON"));
    check("leg5-fixmodule-renders-via-gui", fix.contains("ExcelDropsChestGui.render(player, chest"));
    check("leg5-click-is-cast", gui.contains("choiceFor") && gui.contains("RollResolver.Choice.NEED") && gui.contains("RollResolver.Choice.GREED") && gui.contains("RollResolver.Choice.PASS") && fix.contains("ExcelDropsChestGui.choiceFor(event)") && fix.contains("drops.cast(chest.chestId, item.itemKey"));
    check("leg5-resolve-allcast-or-timer", module.contains("chest.allCast(itemKey)") && fix.contains("drops.resolveItem(chest.chestId, item.itemKey)") && fix.contains("rollMillis"));
    check("leg5-open-on-command", fix.contains("case \"chest\"") && fix.contains("openChest(player, chest)"));
    check("leg5-open-on-anchor", fix.contains("onAnchorInteract") && fix.contains("RIGHT_CLICK_BLOCK") && fix.contains("Material.CHEST") && fix.contains("getBoolean(\"anchor-block\""));
    // RECONCILED (FO-DROP-1796884584357): the v83 checks below asserted the
    // superseded v83-only design (exceldrops-chests.yml + in-memory
    // pouchStacks). The canonical tree persists ONLY through the leg-3
    // ExcelDropsStateStore (exceldrops-state.yml, BUILD.md schema); real
    // ItemStack delivery is leg 7's glue, so delivery checks assert the
    // canonical claim path (claimPouch backed by persisted store deliveries).
    String store = read(src.resolve("ExcelDropsStateStore.java"));
    check("delivery-real-itemstack", fix.contains("stackFor(chest.chestId, key)") && fix.contains("ExcelDropsDelivery.giveToPlayer") && fix.contains("deliverWon(chest)") && fix.contains("ItemStack.deserializeBytes"));
    check("persistence-file", fix.contains("exceldrops-state.yml") && fix.contains("ExcelDropsStateStore") && store.contains("fromMap") || fix.contains("exceldrops-state.yml") && fix.contains("attachStore"));
    check("persistence-atomic", store.contains("StandardCopyOption.REPLACE_EXISTING") && store.contains("ATOMIC_MOVE"));
    check("claim-delivers-stacks", fix.contains("claimPouch") && module.contains("store") && fix.contains("deliveries"));
    check("tracked-bosses-read", fix.contains("getStringList(\"tracked-bosses\")") && fix.contains("isTrackedBoss"));
    // Functional: module flow the listener drives (keys as glue builds them)
    ExcelDropsModule m = new ExcelDropsModule();
    ChestState chest = m.onTrackedBossDeath("instanced:TestBoss", List.of("p1","p2"), List.of("0-DIAMOND_SWORD","1-SHIELD"), System.currentTimeMillis());
    check("functional-chest-created", chest != null && m.activeChests()==1);
    ExcelDropsModule pm = new ExcelDropsModule(); pm.setMode(ExcelDropsModule.LootMode.PERSONAL);
    check("functional-personal-fallthrough", pm.onTrackedBossDeath("i", List.of("p1"), List.of("0-X"), 0L)==null);
    m.cast(chest.chestId, "0-DIAMOND_SWORD", "p1", RollResolver.Choice.NEED);
    RollResolver.Result r = m.cast(chest.chestId, "0-DIAMOND_SWORD", "p2", RollResolver.Choice.PASS);
    check("functional-cast-resolves-deliverable", r != null && "p1".equals(r.winnerId) && "p1".equals(m.wonItems(chest.chestId).get("0-DIAMOND_SWORD")));
    check("leg5-functional-statusline", ExcelDropsChestGui.statusLine(chest.items.get(1), 2).equals("Status: UNROLLED")
        && ExcelDropsChestGui.statusLine(chest.items.get(0), 2).startsWith("Status: WON"));
    check("leg5-functional-gui-size", ExcelDropsChestGui.GUI_SIZE == 27);
    Map<String,Object> map = chest.toMap();
    ChestState restored = ChestState.fromMap(map);
    check("functional-persistence-roundtrip", restored.chestId.equals(chest.chestId) && restored.items.size()==chest.items.size() && restored.eligible.equals(chest.eligible));
    // v85 (Option A): EM-pipeline generation path wired next to capture
    String generator = read(src.resolve("ExcelDropsLootGenerator.java"));
    String planner = read(src.resolve("LootGenerationPlanner.java"));
    check("v85-listener-generation-branch", listener.contains("isDropsVanillaLoot") && listener.contains("generateChestLoot") && listener.contains("logGenerationTrigger"));
    check("v85-fixmodule-generation-entry", fix.contains("generateChestLoot") && fix.contains("ExcelDropsLootGenerator"));
    check("v85-generator-class-loot", generator.contains("ClassLootCoverage.generate") && generator.contains("ClassLootCoverage.enabled"));
    check("v85-generator-table-pick", generator.contains("getCustomLootTable") && generator.contains("generateItemStack") && generator.contains("pickWeighted") && generator.contains("isClassLoot"));
    check("v85-planner-party-scaling", planner.contains("guaranteedCount") && LootGenerationPlanner.guaranteedCount(1)==1 && LootGenerationPlanner.guaranteedCount(4)==2 && LootGenerationPlanner.guaranteedCount(7)==3);
    // v86: automatic coverage — no hand-kept boss list
    String spawn = read(src.resolve("ExcelDropsSpawnListener.java"));
    String auto = read(src.resolve("AutoCoverage.java"));
    check("v86-spawn-listener-registered", fix.contains("new ExcelDropsSpawnListener(this") && fix.contains("runCensus"));
    check("v86-census-covered-gate", fix.contains("isCoveredBoss") && listener.contains("isCoveredBoss"));
    check("v86-config-auto-coverage", fix.contains("getBoolean(\"auto-coverage\"") && fix.contains("opt-out-bosses"));
    check("v86-spawn-suppression", spawn.contains("setUniqueLootList") && spawn.contains("setEliteLoot(false)") && spawn.contains("snapshot("));
    check("v86-restore-on-disable", spawn.contains("restoreSnapshots") && fix.contains("restoreSnapshots"));
    check("v86-death-guard", listener.contains("tryFireDeath") && auto.contains("tryFire"));
    check("v86-hash-watch", spawn.contains("hashWatch") && auto.contains("hashScan"));
    // Functional AutoCoverage classification precedence
    AutoCoverage.BossView plain = new AutoCoverage.BossView("new_pack_boss.yml"); plain.hasLoot = true;
    check("v86-future-pack-covered", AutoCoverage.classify(plain) == AutoCoverage.Category.COVERED);
    AutoCoverage.BossView opt = new AutoCoverage.BossView("x.yml"); opt.hasLoot = true; opt.optOut = true;
    check("v86-optout-wins", AutoCoverage.classify(opt) == AutoCoverage.Category.EXCLUDED_OPTOUT);
    AutoCoverage.BossView lua = new AutoCoverage.BossView("x.yml"); lua.hasLoot = true; lua.hasLuaPower = true;
    check("v86-lua-review", AutoCoverage.classify(lua) == AutoCoverage.Category.REVIEW_LUA);
    AutoCoverage.BossView summ = new AutoCoverage.BossView("x.yml"); summ.hasLoot = true; summ.referencedByPower = true;
    check("v86-summoned-excluded", AutoCoverage.classify(summ) == AutoCoverage.Category.EXCLUDED_SUMMONED);
    AutoCoverage.BossView qi = new AutoCoverage.BossView("x.yml"); qi.hasLoot = true; qi.questTarget = true; qi.lootHasQuestItem = true;
    check("v86-quest-item-excluded", AutoCoverage.classify(qi) == AutoCoverage.Category.EXCLUDED_QUEST_ITEM);
    AutoCoverage.BossView empty = new AutoCoverage.BossView("x.yml");
    check("v86-empty-skipped", AutoCoverage.classify(empty) == AutoCoverage.Category.SKIPPED_EMPTY);
    AutoCoverage ac = new AutoCoverage();
    java.util.UUID u = java.util.UUID.randomUUID();
    check("v86-death-guard-once", ac.tryFire(u) && !ac.tryFire(u));
    java.util.UUID u2 = java.util.UUID.randomUUID(); ac.markRemoved(u2);
    check("v86-death-guard-removed", !ac.tryFire(u2));
    check("v86-snapshot-first-wins", ac.snapshot("B.yml", List.of("a")) && !ac.snapshot("b.yml", List.of("z")) && ac.snapshotFor("b").equals(List.of("a")));
    System.out.println("RESULT pass="+pass+" fail="+fail);
    if(fail>0) System.exit(1);
  }
}
