package excelemfixes.exceldrops;
import java.util.*;
/** Standalone harness: scripted RNG, proves spec S3/S4 cases. Run: javac -d out $(find src -name '*.java') && java -cp out excelemfixes.exceldrops.ExcelDropsHarness */
public final class ExcelDropsHarness {
  static final class Scripted extends Random { private final int[] v; private int i=0; Scripted(int...v){this.v=v;} @Override public int nextInt(int b){ return v[i++%v.length]-1; } }
  static int pass=0, fail=0;
  static void check(String n, boolean c){ if(c){pass++; System.out.println("PASS "+n);} else {fail++; System.out.println("FAIL "+n);} }
  public static void main(String[] a){
    // Need beats Greed regardless of roll values: Need rolls 5, Greed rolls 99
    RollResolver r1=new RollResolver(new Scripted(5,99));
    RollResolver.Result res=r1.resolve(List.of(new RollResolver.Cast("need",RollResolver.Choice.NEED), new RollResolver.Cast("greed",RollResolver.Choice.GREED)));
    check("need-beats-greed", "need".equals(res.winnerId) && "NEED".equals(res.tier));
    // Greed wins when no Need
    RollResolver r2=new RollResolver(new Scripted(40,70));
    res=r2.resolve(List.of(new RollResolver.Cast("g1",RollResolver.Choice.GREED), new RollResolver.Cast("g2",RollResolver.Choice.GREED), new RollResolver.Cast("p",RollResolver.Choice.PASS)));
    check("greed-highest-wins", "g2".equals(res.winnerId) && res.winningRoll==70);
    // All pass -> overflow (no winner)
    res=new RollResolver(new Scripted(1)).resolve(List.of(new RollResolver.Cast("a",RollResolver.Choice.PASS), new RollResolver.Cast("b",RollResolver.Choice.PASS)));
    check("all-pass-no-winner", res.winnerId==null && "NONE".equals(res.tier));
    // Tie re-roll: both Need roll 50, re-roll 10 vs 80
    RollResolver r4=new RollResolver(new Scripted(50,50,10,80));
    res=r4.resolve(List.of(new RollResolver.Cast("t1",RollResolver.Choice.NEED), new RollResolver.Cast("t2",RollResolver.Choice.NEED)));
    check("tie-reroll", "t2".equals(res.winnerId) && res.winningRoll==80);
    // Solo auto-win, no roll consumed
    res=new RollResolver(new Scripted(1)).resolve(List.of(new RollResolver.Cast("solo",RollResolver.Choice.NEED)));
    check("solo-auto-win", "solo".equals(res.winnerId));
    // ChestState: duplicate cast rejected, ineligible rejected, all-pass resolve -> OVERFLOW, expiry -> overflow, drain
    ChestState cs=new ChestState("c1","inst1",List.of("a","b"),List.of("sword","shield"),1000L,300000L);
    check("cast-legal", cs.cast("sword","a",RollResolver.Choice.NEED));
    check("cast-duplicate-rejected", !cs.cast("sword","a",RollResolver.Choice.GREED));
    check("cast-ineligible-rejected", !cs.cast("sword","zz",RollResolver.Choice.NEED));
    cs.cast("sword","b",RollResolver.Choice.PASS);
    check("all-cast", cs.allCast("sword"));
    res=cs.resolve("sword", new RollResolver(new Scripted(42)));
    check("chest-solo-need-among-casts-wins", "a".equals(res.winnerId) && cs.item("sword").status==ChestState.ItemStatus.WON);
    cs.expire();
    check("expiry-to-overflow", cs.item("shield").status==ChestState.ItemStatus.OVERFLOW && cs.drainOverflow().equals(List.of("shield")));
    check("serialization-has-id", "c1".equals(cs.toMap().get("chestId")));
    // Leg 2: tracked-bosses config surface on the module
    ExcelDropsModule m=new ExcelDropsModule();
    check("leg2-defaults", m.isEnabled() && m.rollSeconds()==60L && m.announceRolls() && m.anchorBlock() && m.trackedBosses().isEmpty());
    m.setTrackedBosses(List.of("catacombs_tier_15_boss"," GK_boss_boomfizzle ","", "catacombs_tier_15_boss"));
    check("leg2-tracked-set-trims-dedupes", m.trackedBosses().size()==2 && m.isTrackedBoss("GK_boss_boomfizzle") && m.isTrackedBoss("catacombs_tier_15_boss") && !m.isTrackedBoss("unknown_boss") && !m.isTrackedBoss(null));
    m.setEnabled(false);
    check("leg2-disabled-no-chest", m.onTrackedBossDeath("i",List.of("a"),List.of("sword"),0L)==null);
    m.setEnabled(true); m.setRollSeconds(45L); m.setRollSeconds(0L);
    check("leg2-roll-seconds-set-guarded", m.rollSeconds()==45L);
    check("leg2-enabled-creates-chest", m.onTrackedBossDeath("i",List.of("a"),List.of("sword"),0L)!=null);

    // Leg 3: persistence store (BUILD.md exceldrops-state.yml schema)
    try {
      java.io.File dir = java.nio.file.Files.createTempDirectory("exceldrops-leg3").toFile();
      java.io.File stateFile = new java.io.File(dir, "exceldrops-state.yml");
      ExcelDropsStateStore store = new ExcelDropsStateStore(stateFile, null);
      ChestState pc = new ChestState("chest-p1","instP",List.of("pa","pb"),List.of("sword","shield"),2000L,300000L);
      pc.bossId = "catacombs_tier_15_boss";
      pc.cast("sword","pa",RollResolver.Choice.NEED); pc.cast("sword","pb",RollResolver.Choice.GREED);
      RollResolver.Result pr = pc.resolve("sword", new RollResolver(new Scripted(77,3)), 2500L);
      check("leg3-resolve-records-rolls", "pa".equals(pr.winnerId) && pc.item("sword").rolls.get("pa").equals(List.of(77)) && "NEED".equals(pc.item("sword").tier) && pc.item("sword").winningRoll==77 && pc.item("sword").resolvedAtMillis==2500L);
      store.putChest(pc);
      ExcelDropsStateStore.PendingDelivery pd = store.addDelivery("pb","chest-p1","gem",null,ExcelDropsStateStore.DeliveryReason.OFFLINE_WINNER,2600L);
      check("leg3-state-file-written", stateFile.isFile());
      check("leg3-atomic-no-tmp-left", !new java.io.File(dir,"exceldrops-state.yml.tmp").exists());
      String yml = java.nio.file.Files.readString(stateFile.toPath());
      check("leg3-schema-keys", yml.contains("rolls:") && yml.contains("pending-deliveries:") && yml.contains("bossId: catacombs_tier_15_boss") && yml.contains("serializedItem:") && yml.contains("winningRoll: 77") && yml.contains("reason: OFFLINE_WINNER"));
      ExcelDropsStateStore store2 = new ExcelDropsStateStore(stateFile, null);
      int loaded = store2.load();
      ChestState back = store2.chests().get("chest-p1");
      check("leg3-roundtrip", loaded==2 && back!=null && "catacombs_tier_15_boss".equals(back.bossId) && back.item("sword").status==ChestState.ItemStatus.WON && "pa".equals(back.item("sword").winnerId) && back.item("sword").casts.get("pb")==RollResolver.Choice.GREED && store2.deliveries().size()==1 && store2.deliveriesFor("pb").size()==1);
      check("leg3-delivered-prunes-chest", back.markDelivered("sword") && store2.expireAllIntoPending(3000L)==1 && store2.chests().isEmpty() && store2.deliveries().size()==2 && store2.deliveries().stream().anyMatch(d->d.reason==ExcelDropsStateStore.DeliveryReason.SHUTDOWN && "shield".equals(d.itemKey)));
      check("leg3-remove-delivery-only-path", store2.removeDelivery(pd.deliveryId) && store2.deliveries().size()==1 && !store2.removeDelivery(pd.deliveryId));
      store2.audit("test-claim player=pb");
      check("leg3-audit-log", java.nio.file.Files.readString(new java.io.File(dir,"exceldrops-audit.log").toPath()).contains("test-claim"));
      // Module-level: attachStore persists across a simulated restart
      java.io.File mf = new java.io.File(dir, "exceldrops-state.yml");
      ExcelDropsModule mm = new ExcelDropsModule();
      mm.attachStore(new ExcelDropsStateStore(mf, null));
      ChestState made = mm.onTrackedBossDeath("inst9", List.of("pz"), List.of("axe"), 5000L);
      ExcelDropsModule mm2 = new ExcelDropsModule();
      mm2.attachStore(new ExcelDropsStateStore(mf, null));
      check("leg3-module-restart-reloads-chest", made!=null && mm2.activeChests()>=1 && mm2.chest(made.chestId)!=null);
      check("leg3-module-disable-expires-to-pending", mm2.expireIntoPendingOnDisable(6000L)>=1 && mm2.store().deliveries().stream().anyMatch(d->"axe".equals(d.itemKey) && d.reason==ExcelDropsStateStore.DeliveryReason.SHUTDOWN));
    } catch (Exception e) { e.printStackTrace(); check("leg3-no-exception", false); }
    // Regression (2026-12-10, v84 mirror E2E): OVERFLOW pending rows must
    // carry the item's serialized stack. sweepExpired used to look the
    // item up AFTER drainOverflow() removed it from the chest, so every
    // OVERFLOW row was written with serializedItem=null and a claim
    // delivered nothing (silent item loss).
    try {
      java.io.File dir2 = java.nio.file.Files.createTempDirectory("exceldrops-overflow").toFile();
      ExcelDropsModule om = new ExcelDropsModule();
      om.attachStore(new ExcelDropsStateStore(new java.io.File(dir2, "exceldrops-state.yml"), null));
      om.setChestTtlMillis(1000L);
      ChestState oc = om.onTrackedBossDeath("instOv", List.of("p1","p2"), List.of("gem","ore"), 10000L);
      om.setSerializedItem(oc.chestId, "gem", "U0VSSUFMLUdFTQ==");
      om.setSerializedItem(oc.chestId, "ore", "U0VSSUFMLU9SRQ==");
      om.sweepExpired(12000L);
      java.util.List<ExcelDropsStateStore.PendingDelivery> orows = om.store().deliveries();
      check("overflow-rows-written", orows.size()==2 && orows.stream().allMatch(d->d.reason==ExcelDropsStateStore.DeliveryReason.OVERFLOW));
      check("overflow-rows-carry-serialized-stack", orows.stream().anyMatch(d->"gem".equals(d.itemKey) && "U0VSSUFMLUdFTQ==".equals(d.serializedItem)) && orows.stream().anyMatch(d->"ore".equals(d.itemKey) && "U0VSSUFMLU9SRQ==".equals(d.serializedItem)));
    } catch (Exception e) { e.printStackTrace(); check("overflow-no-exception", false); }
    // v85 (Option A, 2026-12-10): loot GENERATION for EM-pipeline bosses
    // (dropsVanillaLoot=false). The death event's drop list is empty by
    // design for these bosses, so the chest generates a guaranteed
    // party-scaled number of items from the boss's own loot table
    // (LootGenerationPlanner picks, weighted by EM chance; the Bukkit
    // glue materializes the picks). A kill must produce a chest with
    // exactly the guaranteed count -- a kill can no longer pay zero.
    check("gen-count-party-1", LootGenerationPlanner.guaranteedCount(1)==1);
    check("gen-count-party-2", LootGenerationPlanner.guaranteedCount(2)==1);
    check("gen-count-party-3", LootGenerationPlanner.guaranteedCount(3)==2);
    check("gen-count-party-5", LootGenerationPlanner.guaranteedCount(5)==2);
    check("gen-count-party-6", LootGenerationPlanner.guaranteedCount(6)==3);
    check("gen-count-party-9", LootGenerationPlanner.guaranteedCount(9)==3);
    check("gen-count-party-0", LootGenerationPlanner.guaranteedCount(0)==0);
    {
      // Fake EM-pipeline boss table (Binder-like chance spread).
      List<LootGenerationPlanner.EntryView> table = List.of(
          new LootGenerationPlanner.EntryView(0.02),
          new LootGenerationPlanner.EntryView(0.02),
          new LootGenerationPlanner.EntryView(0.25),
          new LootGenerationPlanner.EntryView(0.5),
          new LootGenerationPlanner.EntryView(1.0));
      java.util.Random prng = new java.util.Random(20261210L);
      for (int party : new int[]{1, 2, 4, 7}) {
        List<String> partyIds = new ArrayList<>();
        for (int i = 0; i < party; i++) partyIds.add("gp" + i);
        Set<Integer> usedIdx = new HashSet<>();
        List<String> genKeys = new ArrayList<>();
        int want = LootGenerationPlanner.guaranteedCount(party);
        for (int slot = 0; slot < want; slot++) {
          int idx = LootGenerationPlanner.pickWeighted(table, usedIdx, prng);
          if (idx >= 0) { usedIdx.add(idx); genKeys.add(slot + "-GEN" + idx); }
        }
        ExcelDropsModule gm = new ExcelDropsModule();
        ChestState gc = gm.onTrackedBossDeath("tracked:em_pipeline_boss", partyIds, genKeys, 7000L);
        check("gen-chest-party-" + party, gc != null && gc.items.size() == want && usedIdx.size() == want);
      }
      // Weighted pick never repeats an entry while unused ones remain;
      // an empty pool yields no pick.
      Set<Integer> u2 = new HashSet<>();
      List<LootGenerationPlanner.EntryView> two = List.of(
          new LootGenerationPlanner.EntryView(1.0), new LootGenerationPlanner.EntryView(1.0));
      int p1 = LootGenerationPlanner.pickWeighted(two, u2, prng); u2.add(p1);
      int p2 = LootGenerationPlanner.pickWeighted(two, u2, prng);
      check("gen-pick-no-repeat", p1 >= 0 && p2 >= 0 && p1 != p2);
      check("gen-pick-empty-pool", LootGenerationPlanner.pickWeighted(List.of(), new HashSet<>(), prng) == -1);
    }
    System.out.println("RESULT pass="+pass+" fail="+fail);
    if(fail>0) System.exit(1);
  }
}
