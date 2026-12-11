package excelemfixes.rewardsinbox;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
/** v87 caller-integration test (the ExcelDropsWiringTest pattern): proves
 *  the Rewards Inbox is wired — module registered, every surface reads the
 *  registry, screens go through the shared renderer only, the old claim
 *  commands open the inbox — and that the claim paths the inbox WRAPS are
 *  byte-identical to v86 (display merge only). Run with the source root as
 *  arg[0] and the tree root as arg[1]. */
public final class RewardsInboxWiringTest {
  static int pass=0, fail=0;
  static void check(String n, boolean c){ if(c){pass++; System.out.println("PASS "+n);} else {fail++; System.out.println("FAIL "+n);} }
  static String read(Path p) throws Exception { return Files.readString(p); }
  static String sha(Path p) throws Exception { StringBuilder s = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p))) s.append(String.format("%02x", b)); return s.toString(); }
  public static void main(String[] a) throws Exception {
    Path src = Paths.get(a[0]).resolve("src/excelemfixes");
    Path tree = Paths.get(a[1]);
    Path inbox = src.resolve("rewardsinbox");
    String module = read(inbox.resolve("RewardsInboxModule.java"));
    String providers = read(inbox.resolve("RewardProviders.java"));
    String expansion = read(inbox.resolve("RewardsInboxExpansion.java"));
    String registry = read(src.resolve("ModuleRegistry.java"));
    String fix = read(src.resolve("exceldrops/ExcelDropsFixModule.java"));
    String core = read(src.resolve("ExcelEMFixes.java"));

    // ---- module + registry wiring
    check("module-registered", registry.contains("new RewardsInboxModule()"));
    check("module-id", module.contains("MODULE_ID = \"rewards-inbox\""));
    check("command-rewards", module.contains("ctx.registerCommand(\"rewards\""));
    check("providers-listed", providers.contains("new ExcelDropsPouchProvider(ctx)") && providers.contains("new RewardsChestProvider(ctx)") && providers.contains("new QuestWeaponPickProvider(ctx)"));
    check("registry-built-from-provider-list", module.contains("RewardProviders.all(providerContext())") && module.contains("new RewardRegistry(all, enabled"));
    check("provider-toggles", module.contains("\"providers.\" + p.id() + \".enabled\", true"));
    check("inbox-reads-registry", module.contains("registry.allWaiting(player.getUniqueId())"));
    check("reminder-reads-registry", module.contains("LoginReminder.fire(loginReminder, registry"));
    check("menu-count-reads-registry", expansion.contains("module.registry().totalWaiting(player.getUniqueId())") && expansion.contains("\"excelrewards\""));
    check("reminder-delayed", module.contains("runTaskLater(") && module.contains("reminder-delay-seconds"));
    check("arrival-bound", module.contains("RewardArrivals.bind(this::onArrival)") && module.contains("RewardArrivals.bind(null)"));

    // ---- one shared menu definition: no screen of its own anywhere in the inbox
    boolean ownScreens = false;
    try (var files = Files.list(inbox)) {
      for (Path f : files.toList()) { String s = read(f); if (s.contains("createInventory") || s.contains("sendSimpleForm") || s.contains("GeyserForms")) ownScreens = true; }
    }
    check("shared-renderer-only", !ownScreens && module.contains("ctx.renderer().openRoot(") && module.contains("ctx.renderer().registerHandler(\"rewardsinbox\""));

    // ---- old commands open the same inbox
    check("exceldrops-claim-opens-inbox", fix.contains("if (openRewardsInbox(player)) return true;") && fix.contains("inbox.openInbox(player)"));
    check("rewardschest-wrapped-not-edited", read(inbox.resolve("RewardsChestCommand.java")).contains("cmd.setExecutor(wrap)") && read(inbox.resolve("RewardsChestCommand.java")).contains("wrap.command.setExecutor(wrap.original)"));

    // ---- display merge only: the wrapped claim paths
    check("claim-all-is-v86-claim-body", fix.contains("int delivered = deliverPendingFor(player, \"claim\");") && fix.contains("List<String> items = drops.claimPouch(player.getUniqueId().toString());"));
    check("deliverPendingFor-unchanged", fix.contains(
        "            if (ExcelDropsDelivery.giveToPlayer(player, stack)\n"
      + "                    && drops.store().removeDelivery(row.deliveryId)) {\n"
      + "                drops.store().audit(\"delivered-pending row=\" + row.deliveryId\n"
      + "                        + \" item=\" + row.itemKey + \" via=\" + via);"));
    check("login-drain-unchanged", fix.contains("int n = deliverPendingFor(player, \"login\");"));
    check("pouch-row-claim-same-rule", read(src.resolve("exceldrops/PouchRowClaim.java")).contains("if (!handOver.test(row.serializedItem)) return Result.KEPT;\n        if (!store.removeDelivery(row.deliveryId)) return Result.GONE;"));
    check("overflow-heads-up-wraps-sweep", fix.contains("drops.sweepExpired(now);\n        announceNewOverflow(rowsBefore);"));
    Map<String, String> v86 = new LinkedHashMap<>();
    v86.put("exceldrops/ExcelDropsModule.java", "5d04ba95dd48f5bacb03cc4a7219f358c049bce204e3825523847ae07a03d35c");
    v86.put("exceldrops/ExcelDropsStateStore.java", "928f1965ae12cc78b681f4b3c61caec212b642a40169f0c41a0a3d915b2f3054");
    v86.put("exceldrops/ExcelDropsDelivery.java", "774203086b5a5784be7005e723fb9a363b46405871ddeccdeab6035ab31385cf");
    v86.put("gearsets/grant/ClaimRouter.java", "f8431fa158450846102c96cd5122c12b8abdef2cbd73fc577cb4819c4b7a1a67");
    v86.put("gearsets/grant/ClaimVerification.java", "5c9d8bc0beeea2ddaab8f63536ae615a04e97dea37f3a797a6e3d5ae50a6a7d2");
    v86.put("gearsets/grant/GearSetGrantService.java", "509017cee25eb46d209157d3e31047ce329444e26b645e86ef5da76b37539aab");
    v86.put("gearsets/vault/VaultService.java", "64b3f2e682e75bf28e1bc7f9f42b3e2d428783866cb1b83ff101bff876ba7f71");
    v86.put("gearsets/farmable/FarmableGrantService.java", "2ed8d71ec696cbc819ae57c99cee82d1cbfea332acafe2bbb30a94a15c30dbb2");
    for (Map.Entry<String, String> e : v86.entrySet()) {
      String file = e.getKey().replace('\\', '/');
      check("v86-byte-identical " + file, sha(src.resolve(file)).equals(e.getValue()));
    }
    check("chest-provider-reads-only", !read(inbox.resolve("RewardsChestProvider.java")).contains("Files.write") && !read(inbox.resolve("RewardsChestFile.java")).contains("Files.write"));

    // ---- config + version 89 everywhere the version is declared
    String config = read(tree.resolve("src/config.yml"));
    check("config-section", config.contains("\n  rewards-inbox:\n    enabled: true\n") && config.contains("    login-reminder: true\n") && config.contains("    arrival-notice: true\n")
        && config.contains("      boss-loot-pouch:\n        enabled: true") && config.contains("      rewards-chest:\n        enabled: true") && config.contains("      quest-weapon-picks:\n        enabled: true"));
    check("version-plugin-yml", read(tree.resolve("plugin.yml")).startsWith("name: ExcelEMFixes\nversion: v89\n") && read(tree.resolve("src/plugin.yml")).startsWith("name: ExcelEMFixes\nversion: v89\n"));
    check("version-core-constant", core.contains("VERSION = \"v89\""));
    check("version-build-output", read(tree.resolve("build.sh")).contains("OUT=ExcelEMFixes-v89.jar"));
    // ---- v88: view choice + TapDetails soft-depend
    check("config-view-toggle", config.contains("    view-toggle: true\n"));
    String pluginYml = read(tree.resolve("plugin.yml"));
    check("plugin-yml-softdepend-tapdetails", pluginYml.contains("floodgate, TapDetails, Jobs"));
    String bridge = read(inbox.resolve("TapDetailsBridge.java"));
    check("tapdetails-bridge-reflection-only", bridge.contains("Class.forName") && !bridge.contains("import com.winkreyes.tapdetails"));
    check("view-store-file-wired", read(inbox.resolve("RewardsInboxModule.java")).contains("view-choices.txt"));
    // ---- v89: BUG-V88-ASYNC-HANDOFF — form callbacks re-dispatch to main thread
    check("v89-async-helper", module.contains("private void onMainThread(Runnable work)") && module.contains("Bukkit.isPrimaryThread()") && module.contains("Bukkit.getScheduler().runTask(ctx.plugin(), work)"));
    check("v89-listselect-redispatches", module.contains("onMainThread(() -> handleListSelect(player, entryId))"));
    check("v89-action-redispatches", module.contains("onMainThread(() -> handleAction(player, action))"));
    check("v89-handoff-redispatches", module.contains("onMainThread(() -> handOff(player, out))"));
    System.out.println("RESULT pass="+pass+" fail="+fail);
    if(fail>0) System.exit(1);
  }
}
