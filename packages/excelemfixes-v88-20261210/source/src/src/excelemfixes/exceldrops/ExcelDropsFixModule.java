package excelemfixes.exceldrops;

import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * The excel-drops module (module id excel-drops): WoW-faithful group
 * loot chest for instanced dungeons — the integrating build of the
 * ExcelDrops design/build (EXCELDROPS-A-20261209, DESIGN-SPEC S1-S9).
 *
 * All loot logic lives in the pure-Java core (RollResolver +
 * ChestState, proven 12/12 by ExcelDropsHarness); ExcelDropsModule
 * is the state surface (chests, pending pouches, loot mode). This
 * class is only the pack wiring: it owns the /exceldrops command
 * declared in plugin.yml (chest | claim | mode | inspect), applies
 * the modules.excel-drops config section, and runs the expiry sweep
 * that moves unresolved chest overflow into claimable pouches (S4),
 * so no drop has a loss path (S9).
 *
 * Permissions (plugin.yml, spec S8):
 *   excelemfixes.exceldrops.use    (default true)  chest + claim
 *   excelemfixes.exceldrops.leader (default false) mode changes
 *   excelemfixes.exceldrops.admin  (default op)    inspect + mode
 */
public final class ExcelDropsFixModule implements FixModule, CommandExecutor, TabCompleter, Listener {

    public static final String PERM_USE = "excelemfixes.exceldrops.use";
    public static final String PERM_LEADER = "excelemfixes.exceldrops.leader";
    public static final String PERM_ADMIN = "excelemfixes.exceldrops.admin";

    private ModuleContext ctx;
    private ExcelDropsModule drops;
    // v85 (Option A): loot generator for EM-pipeline bosses. Created
    // lazily inside generateChestLoot -- that method is only called
    // from the boss listener, which is registered only when EliteMobs
    // is present, so the EM-typed generator class never loads on a
    // server without EliteMobs.
    private ExcelDropsLootGenerator lootGenerator;
    // v86: automatic coverage (AutoCoverage census + spawn listener).
    private final AutoCoverage autoCoverage = new AutoCoverage();
    private volatile AutoCoverage.Census census;
    private volatile boolean autoCoverageEnabled = true;
    private final java.util.Set<String> optOutBosses = new java.util.HashSet<>();
    private ExcelDropsSpawnListener spawnListener;
    private int sweepTask = -1;
    // LEG 5: roll timer (roll-seconds) + the real ItemStacks held for
    // each live chest, keyed chestId -> (itemKey -> stack). The GUI
    // renders from these stacks. LEG 7 (fold-in 2026-12-10): each stack
    // is also serialized into its ChestItem at chest creation
    // (setSerializedItem), so delivery survives restarts through the
    // leg-3 store; resolved WON items are handed over for real by
    // deliverWon / deliverPendingFor below.
    private long rollMillis = 60_000L;
    // LEG 7: chestId|itemKey already delivered or pended this session.
    private final Set<String> deliveryHandled = new HashSet<>();
    private final Map<String, Map<String, ItemStack>> chestStacks = new LinkedHashMap<>();

    @Override public String id() { return "excel-drops"; }
    @Override public String displayName() { return "ExcelDrops Group Chest"; }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        Logger log = ctx.logger();
        drops = new ExcelDropsModule();
        applyConfig();
        // Leg 3: persistence store -- exceldrops-state.yml in the data
        // folder, loaded on enable, written atomically on every mutation.
        java.io.File stateFile = new java.io.File(ctx.plugin().getDataFolder(), "exceldrops-state.yml");
        drops.attachStore(new ExcelDropsStateStore(stateFile, log));
        log.info("[ExcelDrops] state loaded from " + stateFile.getName()
                + " (active chests=" + drops.activeChests() + ")");
        PluginCommand cmd = ctx.plugin().getCommand("exceldrops");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        } else {
            // Fallback if plugin.yml declaration is ever removed:
            // house dynamic registration.
            ctx.registerCommand("exceldrops", List.of(), "/exceldrops [chest|claim|mode|inspect]", this);
            log.warning("[ExcelDrops] plugin.yml command missing; registered dynamically.");
        }
        // LEG 4 + LEG 5 wiring: this module is the GUI click/anchor
        // listener; the boss-death listener registers only when
        // EliteMobs is present and enabled.
        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (em != null && em.isEnabled()) {
            Bukkit.getPluginManager().registerEvents(new ExcelDropsBossListener(this), ctx.plugin());
            if (autoCoverageEnabled) {
                spawnListener = new ExcelDropsSpawnListener(this, log);
                Bukkit.getPluginManager().registerEvents(spawnListener, ctx.plugin());
                // Census after EM registry is live; delayed 1 tick-equivalent via scheduler run.
                ctx.plugin().getServer().getScheduler().runTaskLater(ctx.plugin(), () -> { try { spawnListener.runCensus(); } catch (Throwable ignored) { } }, 20L);
            }
            log.info("[ExcelDrops] EliteMobs hooked (boss-death -> chest).");
        }
        // Sweep: roll timer resolves stale items, then expiry moves
        // unresolved chests into pending pouches.
        sweepTask = ctx.plugin().getServer().getScheduler()
                .scheduleSyncRepeatingTask(ctx.plugin(), this::sweep,
                        20L * 30, 20L * 30);
        log.info("[ExcelDrops] enabled (mode=" + drops.mode()
                + ", active chests=" + drops.activeChests() + ")");
    }

    @Override
    public void onDisable() {
        if (sweepTask != -1 && ctx != null) {
            ctx.plugin().getServer().getScheduler().cancelTask(sweepTask);
            sweepTask = -1;
        }
        if (spawnListener != null) { try { spawnListener.restoreSnapshots(); } catch (Throwable ignored) { } spawnListener = null; }
        if (drops != null) {
            // S9 + leg 3: on disable every unresolved chest expires into
            // persisted pending deliveries — no item-loss path.
            drops.expireIntoPendingOnDisable(System.currentTimeMillis());
        }
        PluginCommand cmd = ctx != null ? ctx.plugin().getCommand("exceldrops") : null;
        if (cmd != null && cmd.getExecutor() == this) cmd.setExecutor(ctx.plugin());
    }

    @Override
    public void reload() { applyConfig(); }

    private void applyConfig() {
        ConfigurationSection cfg = ctx.moduleConfig();
        if (cfg == null || drops == null) return;
        String modeName = cfg.getString("loot-mode", "group-loot");
        try {
            drops.setMode(ExcelDropsModule.LootMode.valueOf(
                    modeName.trim().toUpperCase(Locale.ROOT).replace('-', '_')));
        } catch (IllegalArgumentException e) {
            ctx.logger().warning("[ExcelDrops] unknown loot-mode '" + modeName
                    + "' in config; keeping " + drops.mode());
        }
        long ttlSeconds = cfg.getLong("chest-seconds", 300L);
        if (ttlSeconds > 0) drops.setChestTtlMillis(ttlSeconds * 1000L);
        // Leg 2: the rest of exceldrops.yml — previously shipped but
        // never read. All five keys now load into the module surface.
        drops.setEnabled(cfg.getBoolean("enabled", true));
        drops.setRollSeconds(cfg.getLong("roll-seconds", 60L));
        rollMillis = drops.rollSeconds() * 1000L;
        drops.setAnnounceRolls(cfg.getBoolean("announce-rolls", true));
        drops.setAnchorBlock(cfg.getBoolean("anchor-block", true));
        List<String> tracked = cfg.getStringList("tracked-bosses");
        drops.setTrackedBosses(tracked);
        // v86: automatic coverage replaces the hand-kept list as the
        // primary source; tracked-bosses remains a legacy fallback.
        autoCoverageEnabled = cfg.getBoolean("auto-coverage", true);
        optOutBosses.clear();
        for (String o : cfg.getStringList("opt-out-bosses")) optOutBosses.add(AutoCoverage.normalize(o));
        ctx.logger().info("[ExcelDrops] config loaded: enabled=" + drops.isEnabled()
                + ", roll-seconds=" + drops.rollSeconds()
                + ", announce-rolls=" + drops.announceRolls()
                + ", anchor-block=" + drops.anchorBlock()
                + ", tracked-bosses=" + drops.trackedBosses().size()
                + ", auto-coverage=" + autoCoverageEnabled + ", opt-out=" + optOutBosses.size());
    }

    // ---------------------------------------------------------------
    // /exceldrops chest | claim | mode <mode> | inspect <player>
    // ---------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("ExcelDrops: /exceldrops chest | claim | mode <mode> | inspect <player>");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "chest" -> {
                if (!sender.hasPermission(PERM_USE)) return deny(sender);
                if (sender instanceof Player player) {
                    ChestState chest = chestFor(player);
                    if (chest != null) { openChest(player, chest); return true; }
                }
                sender.sendMessage("ExcelDrops: " + drops.activeChests()
                        + " active chest(s), loot mode " + drops.mode() + ".");
            }
            case "claim" -> {
                if (!sender.hasPermission(PERM_USE)) return deny(sender);
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("ExcelDrops: /exceldrops claim is for players.");
                    return true;
                }
                // v87: the pouch is shown in the Rewards Inbox, so the
                // claim command opens the inbox (its claim path is the
                // pouch provider's, which is claimAllPending below).
                // With the inbox module off the command claims
                // directly, exactly as v86 did.
                if (openRewardsInbox(player)) return true;
                PouchClaim claim = claimAllPending(player);
                if (claim.stillPending()) {
                    sender.sendMessage("ExcelDrops: delivered " + claim.delivered()
                            + " pending item(s); the rest could not be handed over and stay pending.");
                    return true;
                }
                List<String> items = claim.legacyKeys();
                if (claim.delivered() > 0) {
                    sender.sendMessage("ExcelDrops: delivered " + claim.delivered() + " pending item(s).");
                } else if (items.isEmpty()) {
                    sender.sendMessage("ExcelDrops: your pouch is empty.");
                } else {
                    sender.sendMessage("ExcelDrops: claimed from your pouch: "
                            + String.join(", ", items));
                }
            }
            case "mode" -> {
                if (!sender.hasPermission(PERM_LEADER) && !sender.hasPermission(PERM_ADMIN)) return deny(sender);
                if (args.length < 2) {
                    sender.sendMessage("ExcelDrops: current loot mode is " + drops.mode()
                            + ". Usage: /exceldrops mode <group-loot|round-robin|master-loot|personal>");
                    return true;
                }
                try {
                    ExcelDropsModule.LootMode m = ExcelDropsModule.LootMode.valueOf(
                            args[1].trim().toUpperCase(Locale.ROOT).replace('-', '_'));
                    drops.setMode(m);
                    sender.sendMessage("ExcelDrops: loot mode set to " + m + ".");
                } catch (IllegalArgumentException e) {
                    sender.sendMessage("ExcelDrops: unknown mode '" + args[1]
                            + "' (group-loot | round-robin | master-loot | personal).");
                }
            }
            case "inspect" -> {
                if (!sender.hasPermission(PERM_ADMIN)) return deny(sender);
                String who = args.length >= 2 ? args[1] : sender.getName();
                sender.sendMessage("ExcelDrops: inspect " + who + " — active chests: "
                        + drops.activeChests() + ", loot mode " + drops.mode() + ".");
            }
            default -> sender.sendMessage(
                    "ExcelDrops: /exceldrops chest | claim | mode <mode> | inspect <player>");
        }
        return true;
    }

    // ---------------------------------------------------------------
    // LEG 4 caller glue + LEG 5 Java chest GUI (BUILD.md legs 4-5)
    // ---------------------------------------------------------------

    // ---- v86 automatic coverage accessors (used by the spawn/death glue) ----
    public AutoCoverage autoCoverage() { return autoCoverage; }
    public void setCensus(AutoCoverage.Census c) { this.census = c; }
    public AutoCoverage.Census census() { return census; }
    public boolean isCoveredBoss(String fileId) {
        if (!autoCoverageEnabled || census == null || fileId == null) return false;
        AutoCoverage.Category c = census.byFile.get(AutoCoverage.normalize(fileId));
        return AutoCoverage.isCovered(c);
    }
    public boolean isOptOutBoss(String fileId) {
        return fileId != null && optOutBosses.contains(AutoCoverage.normalize(fileId));
    }
    public java.io.File eliteMobsDataFolder() {
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        return em != null ? em.getDataFolder() : new java.io.File("plugins/EliteMobs");
    }
    /** v86 death guard: true exactly once per entity, never after removal. */
    public boolean tryFireDeath(java.util.UUID entityId) { return autoCoverage.tryFire(entityId); }

    /** Tracked-boss match for the boss listener: exact id via the
     *  module, plus a case-insensitive name containment fallback
     *  (EliteMobs death events carry display names, not file ids). */
    public boolean isTrackedBoss(String bossName) {
        if (bossName == null || drops == null) return false;
        if (drops.isTrackedBoss(bossName)) return true;
        String n = bossName.toLowerCase(Locale.ROOT);
        for (String t : drops.trackedBosses()) {
            String id = t.toLowerCase(Locale.ROOT);
            if (!id.isEmpty() && (n.contains(id) || id.contains(n))) return true;
        }
        return false;
    }

    /** v84: exact tracked-boss match on the boss's EliteMobs config
     *  filename (EliteEntity.getFileName), normalized on both sides
     *  (case-insensitive, ".yml" suffix stripped). The tracked-bosses
     *  list holds config filenames, NOT display names — the v83
     *  name-only match could never hit for a boss like Terragog
     *  (file catacombs_tier_10_miniboss). */
    public boolean isTrackedFileId(String fileId) {
        if (fileId == null || drops == null) return false;
        String n = normalizeFileId(fileId);
        if (n.isEmpty()) return false;
        for (String t : drops.trackedBosses()) {
            if (normalizeFileId(t).equals(n)) return true;
        }
        return false;
    }

    private static String normalizeFileId(String id) {
        String s = id.trim().toLowerCase(Locale.ROOT);
        if (s.endsWith(".yml")) s = s.substring(0, s.length() - 4);
        return s;
    }

    /** v84 trigger diagnostics: the boss listener reports every
     *  tracked/instanced boss death it sees (identity + drop count).
     *  An empty drop list on a tracked boss is a loud warning, never
     *  a silent skip — that silence hid the v83 chest failure through
     *  a full mirror E2E run. */
    public void logDeathTrigger(String fileId, String bossName, boolean instanced, int dropCount) {
        ctx.logger().info("[ExcelDrops] boss death: file=" + fileId + " name=" + bossName
                + " instanced=" + instanced + " drops=" + dropCount);
        if (dropCount <= 0) {
            ctx.logger().warning("[ExcelDrops] tracked boss "
                    + (fileId == null || fileId.isEmpty() ? bossName : fileId)
                    + " died with an EMPTY drop list - no chest created (EliteMobs "
                    + "delivered its loot outside the death event's drop list).");
        }
    }

    /** v85 trigger diagnostics, generation path: every EM-pipeline
     *  tracked/instanced death the listener routes to generation is
     *  logged with the generated count; zero generated is a loud
     *  warning (the v83 lesson: a silent no-chest path hides for a
     *  whole test run). */
    public void logGenerationTrigger(String fileId, String bossName, boolean instanced, int generatedCount) {
        ctx.logger().info("[ExcelDrops] boss death (generate): file=" + fileId + " name=" + bossName
                + " instanced=" + instanced + " generated=" + generatedCount);
        if (generatedCount <= 0) {
            ctx.logger().warning("[ExcelDrops] tracked boss "
                    + (fileId == null || fileId.isEmpty() ? bossName : fileId)
                    + " produced NO generated loot - no chest created (empty loot "
                    + "table or no class candidates for the damagers).");
        }
    }

    /**
     * v85 (Option A): generate a chest's items from an EM-pipeline
     * boss's own loot table (ExcelDropsLootGenerator). Called by the
     * boss listener for tracked/instanced bosses whose config runs
     * loot through EM's per-player pipeline (dropsVanillaLoot=false),
     * where the death event's drop list is empty by design. Any
     * failure degrades to an empty list + a log line, never a throw
     * into the death handler.
     */
    public List<ItemStack> generateChestLoot(EliteEntity elite, CustomBossesConfigFields fields,
                                             List<Player> eligiblePlayers) {
        try {
            if (lootGenerator == null) lootGenerator = new ExcelDropsLootGenerator();
            return lootGenerator.generate(elite, fields, eligiblePlayers, ctx.logger());
        } catch (Throwable t) {
            ctx.logger().warning("[ExcelDrops] loot generation failed for "
                    + (fields == null ? "?" : fields.getFilename()) + ": " + t.getMessage());
            return List.of();
        }
    }

    /**
     * THE leg-4 caller: a tracked/instanced boss death becomes a
     * group chest holding the real ItemStacks. Returns the chest, or
     * null in PERSONAL mode / no drops (caller leaves ground drops).
     */
    public ChestState handleTrackedBossDeath(String instanceId, List<UUID> eligibleIds,
                                             List<ItemStack> dropStacks, Location deathLocation) {
        if (drops == null || dropStacks == null || dropStacks.isEmpty()) return null;
        List<String> eligible = new ArrayList<>();
        for (UUID u : eligibleIds) eligible.add(u.toString());
        List<String> keys = new ArrayList<>();
        Map<String, ItemStack> byKey = new LinkedHashMap<>();
        for (int i = 0; i < dropStacks.size(); i++) {
            ItemStack st = dropStacks.get(i);
            String key = i + "-" + st.getType().name();
            keys.add(key);
            byKey.put(key, st.clone());
        }
        ChestState chest = drops.onTrackedBossDeath(instanceId, eligible, keys,
                System.currentTimeMillis());
        if (chest == null) return null;
        chestStacks.put(chest.chestId, byKey);
        // LEG 7: persist each real stack (Base64 Bukkit serialization)
        // onto its chest item, so winners can be paid after a restart
        // and offline winners get a real pending-delivery row.
        for (Map.Entry<String, ItemStack> e : byKey.entrySet()) {
            drops.setSerializedItem(chest.chestId, e.getKey(),
                    Base64.getEncoder().encodeToString(e.getValue().serializeAsBytes()));
        }
        if (drops.announceRolls()) {
            for (String pid : eligible) {
                Player p = Bukkit.getPlayer(UUID.fromString(pid));
                if (p != null) {
                    p.sendMessage("ExcelDrops: a group loot chest opened (" + keys.size()
                            + " item(s)). /exceldrops chest to open it.");
                    openChest(p, chest);
                }
            }
        }
        ctx.logger().info("[ExcelDrops] chest " + chest.chestId + " created for "
                + instanceId + " (" + keys.size() + " items, " + eligible.size() + " eligible)");
        return chest;
    }

    /** The player's first eligible active chest, or null. */
    private ChestState chestFor(Player player) {
        if (drops == null) return null;
        String pid = player.getUniqueId().toString();
        for (ChestState c : drops.allChests()) {
            if (c.eligible.contains(pid)) return c;
        }
        return null;
    }

    private ItemStack stackFor(String chestId, String itemKey) {
        Map<String, ItemStack> m = chestStacks.get(chestId);
        return m == null ? null : m.get(itemKey);
    }

    private String nameOf(String playerId) {
        try {
            Player p = Bukkit.getPlayer(UUID.fromString(playerId));
            if (p != null) return p.getName();
            return Bukkit.getOfflinePlayer(UUID.fromString(playerId)).getName() != null
                    ? Bukkit.getOfflinePlayer(UUID.fromString(playerId)).getName() : playerId;
        } catch (IllegalArgumentException e) {
            return playerId;
        }
    }

    /**
     * LEG 6 (fold-in 2026-12-10): Bedrock (Floodgate) players get
     * Cumulus forms, never the Java chest inventory. Detection is
     * Floodgate's isFloodgatePlayer only. If the form send fails,
     * fall back to the Geyser-rendered chest GUI and log it — a form
     * failure never silently eats a roll window.
     */
    public void openChest(Player player, ChestState chest) {
        if (ExcelDropsBedrockForms.isFloodgatePlayer(player.getUniqueId())) {
            if (sendBedrockForm(player, chest)) return;
            ctx.logger().warning("[ExcelDrops] bedrock form failed for "
                    + player.getName() + "; falling back to chest GUI.");
        }
        openChestGuiOnly(player, chest);
    }

    /** LEG 5: render + open the real Bukkit chest GUI for a viewer. */
    private void openChestGuiOnly(Player player, ChestState chest) {
        Inventory inv = ExcelDropsChestGui.render(player, chest,
                key -> stackFor(chest.chestId, key), this::nameOf);
        player.openInventory(inv);
    }

    /** LEG 6: form for the player's next unresolved, not-yet-cast item. */
    private boolean sendBedrockForm(Player player, ChestState chest) {
        String pid = player.getUniqueId().toString();
        for (ChestState.ChestItem item : chest.items) {
            if (item.status != ChestState.ItemStatus.UNROLLED) continue;
            if (item.casts.containsKey(pid)) continue;
            return ExcelDropsBedrockForms.sendItemForm(player, chest, item, this::nameOf,
                    buttonId -> handleFormCast(player, chest, item, buttonId),
                    ctx.logger());
        }
        return true;
    }

    /** LEG 6: a form button feeds the exact same cast path as a GUI click. */
    private void handleFormCast(Player player, ChestState chest, ChestState.ChestItem item,
                                int buttonId) {
        if (drops == null || drops.chest(chest.chestId) == null) return;
        RollResolver.Choice choice = ExcelDropsBedrockForms.choiceForButton(buttonId);
        if (choice == null) return; // closed/invalid = no cast (not a Pass)
        RollResolver.Result r = drops.cast(chest.chestId, item.itemKey,
                player.getUniqueId().toString(), choice);
        if (r != null) {
            deliverWon(chest);
        } else {
            player.sendMessage("ExcelDrops: you cast " + choice + " on "
                    + ExcelDropsBedrockForms.displayName(item.itemKey) + ".");
        }
        if (!chest.isSettled() && !sendBedrockForm(player, chest)) {
            ctx.logger().warning("[ExcelDrops] bedrock form chain failed for "
                    + player.getName() + "; falling back to chest GUI.");
            openChestGuiOnly(player, chest);
        }
    }

    // ---------------------------------------------------------------
    // LEG 7: roll resolution -> REAL item delivery (fold-in 2026-12-10)
    // ---------------------------------------------------------------

    /** The real stack for a chest item: live map first, else the
     *  persisted Base64 serialization (post-restart chests). */
    private ItemStack realStack(ChestState chest, ChestState.ChestItem item) {
        ItemStack live = stackFor(chest.chestId, item.itemKey);
        if (live != null) return live;
        if (item.serializedItem == null) return null;
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(item.serializedItem));
        } catch (Exception e) {
            ctx.logger().warning("[ExcelDrops] could not deserialize pending stack for "
                    + item.itemKey + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Deliver every WON item of a chest that has not been handled yet:
     * online winner -> ExcelDropsDelivery.giveToPlayer (inventory,
     * overflow at feet) and the item is marked DELIVERED; offline
     * winner -> a persisted pending-deliveries row
     * (ExcelDropsStateStore.DeliveryReason.OFFLINE_WINNER) carrying the
     * serialized stack, consumed later by claim / login delivery.
     */
    private void deliverWon(ChestState chest) {
        if (drops == null) return;
        for (ChestState.ChestItem item : chest.items) {
            if (item.status != ChestState.ItemStatus.WON || item.winnerId == null) continue;
            if (!deliveryHandled.add(chest.chestId + "|" + item.itemKey)) continue;
            ItemStack stack = realStack(chest, item);
            if (stack == null) {
                ctx.logger().warning("[ExcelDrops] WON item " + item.itemKey + " of chest "
                        + chest.chestId + " has no real stack to deliver.");
                continue;
            }
            Player winner = null;
            try { winner = Bukkit.getPlayer(UUID.fromString(item.winnerId)); }
            catch (IllegalArgumentException ignored) { }
            if (winner != null && ExcelDropsDelivery.giveToPlayer(winner, stack)) {
                drops.markDelivered(chest.chestId, item.itemKey);
            } else if (drops.store() != null) {
                drops.store().addDelivery(item.winnerId, chest.chestId, item.itemKey,
                        item.serializedItem,
                        ExcelDropsStateStore.DeliveryReason.OFFLINE_WINNER,
                        System.currentTimeMillis());
                drops.store().audit("pending chest=" + chest.chestId + " item=" + item.itemKey
                        + " -> " + item.winnerId + " reason=OFFLINE_WINNER");
            }
        }
    }

    /**
     * Consume this player's persisted pending-delivery rows by handing
     * each row's real ItemStack over (ExcelDropsDelivery.giveToPlayer);
     * a row is removed only after its item was actually delivered
     * (no-loss). Rows without a serialized stack (legacy) are left in
     * place for the claim key-print fallback. Returns rows consumed.
     */
    private int deliverPendingFor(Player player, String via) {
        if (drops == null || drops.store() == null) return 0;
        int n = 0;
        for (ExcelDropsStateStore.PendingDelivery row
                : new ArrayList<>(drops.store().deliveriesFor(player.getUniqueId().toString()))) {
            if (row.serializedItem == null) continue;
            ItemStack stack;
            try {
                stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(row.serializedItem));
            } catch (Exception e) {
                ctx.logger().warning("[ExcelDrops] pending row " + row.deliveryId
                        + " (" + via + ") failed to deserialize: " + e.getMessage());
                continue;
            }
            if (ExcelDropsDelivery.giveToPlayer(player, stack)
                    && drops.store().removeDelivery(row.deliveryId)) {
                drops.store().audit("delivered-pending row=" + row.deliveryId
                        + " item=" + row.itemKey + " via=" + via);
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------
    // v87: the Rewards Inbox pouch provider's surface. Display merge
    // only — the claim paths below are the v86 paths, called, not
    // reworked: claimAllPending is the /exceldrops claim body moved
    // verbatim into a callable (deliverPendingFor, then claimPouch
    // for legacy rows exactly as before), and claimPendingRow hands
    // ONE row over by the same deliver-then-remove rule
    // (PouchRowClaim).
    // ---------------------------------------------------------------

    /** What one "claim everything" did: real items handed over,
     *  legacy key names cleared by claimPouch, and whether rows with
     *  a real stack could not be handed over (they stay pending). */
    public record PouchClaim(int delivered, List<String> legacyKeys, boolean stillPending) {
        public PouchClaim {
            legacyKeys = legacyKeys == null ? List.of() : List.copyOf(legacyKeys);
        }
    }

    /** The v86 /exceldrops claim path, unchanged: real stacks first,
     *  then claimPouch only when no real-stack row is left. */
    public PouchClaim claimAllPending(Player player) {
        if (drops == null) return new PouchClaim(0, List.of(), false);
        // LEG 7: claim delivers the REAL ItemStacks behind the
        // persisted pending-delivery rows first; key names are
        // only ever printed for legacy rows that carry no
        // serialized stack (pre-leg-7 pouches).
        int delivered = deliverPendingFor(player, "claim");
        boolean serializedPending = drops.store() != null
                && drops.store().deliveriesFor(player.getUniqueId().toString())
                        .stream().anyMatch(d -> d.serializedItem != null);
        if (serializedPending) {
            return new PouchClaim(delivered, List.of(), true);
        }
        List<String> items = drops.claimPouch(player.getUniqueId().toString());
        return new PouchClaim(delivered, items, false);
    }

    /** One pending row handed over for real (Rewards Inbox "claim one"). */
    public PouchRowClaim.Result claimPendingRow(Player player, String deliveryId) {
        if (drops == null || drops.store() == null) return PouchRowClaim.Result.GONE;
        return PouchRowClaim.claim(drops.store(), player.getUniqueId().toString(), deliveryId,
                serialized -> {
                    ItemStack stack;
                    try {
                        stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(serialized));
                    } catch (Exception e) {
                        ctx.logger().warning("[ExcelDrops] pending row " + deliveryId
                                + " (inbox) failed to deserialize: " + e.getMessage());
                        return false;
                    }
                    return ExcelDropsDelivery.giveToPlayer(player, stack);
                }, "inbox");
    }

    /** The player's waiting pouch rows (snapshot, read-only). */
    public List<ExcelDropsStateStore.PendingDelivery> waitingRows(String playerId) {
        if (drops == null || drops.store() == null) return List.of();
        return drops.store().deliveriesFor(playerId);
    }

    /** Opens the Rewards Inbox when that module is on and owns the
     *  claim command; false means the caller claims directly. */
    private boolean openRewardsInbox(Player player) {
        if (!(ctx.plugin() instanceof excelemfixes.ExcelEMFixes pack)) return false;
        if (pack.module("rewards-inbox") instanceof excelemfixes.rewardsinbox.RewardsInboxModule inbox
                && inbox.redirectsPouchClaim()) {
            inbox.openInbox(player);
            return true;
        }
        return false;
    }

    /** v87: tell an online holder the moment an overflow item lands
     *  in their pouch (one line, through the Rewards Inbox). */
    private void announceNewOverflow(Set<String> rowsBefore) {
        if (drops == null || drops.store() == null) return;
        for (ExcelDropsStateStore.PendingDelivery d : drops.store().deliveries()) {
            if (rowsBefore.contains(d.deliveryId)) continue;
            if (d.reason != ExcelDropsStateStore.DeliveryReason.OVERFLOW) continue;
            try {
                UUID holder = UUID.fromString(d.playerId);
                String name = excelemfixes.shared.ItemNames.ofSerialized(d.serializedItem);
                if (name == null) {
                    name = excelemfixes.shared.ItemNames.prettyMaterial(
                            excelemfixes.shared.ItemNames.materialOfKey(d.itemKey));
                }
                excelemfixes.rewardsinbox.RewardArrivals.announce(
                        excelemfixes.rewardsinbox.ExcelDropsPouchProvider.ID, holder, name);
            } catch (IllegalArgumentException ignored) { }
        }
    }

    /** LEG 7: login delivery — pending rows drain on join. */
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (drops == null || drops.store() == null) return;
        if (drops.store().deliveriesFor(player.getUniqueId().toString()).isEmpty()) return;
        int n = deliverPendingFor(player, "login");
        if (n > 0) player.sendMessage("ExcelDrops: delivered " + n + " pending item(s).");
    }

    /** LEG 5: a GUI click is a Need/Greed/Pass cast. */
    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ExcelDropsChestHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ChestState chest = drops == null ? null : drops.chest(holder.chestId);
        if (chest == null) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= chest.items.size()) return;
        ChestState.ChestItem item = chest.items.get(slot);
        if (item == null || item.status != ChestState.ItemStatus.UNROLLED) return;
        RollResolver.Choice choice = ExcelDropsChestGui.choiceFor(event);
        RollResolver.Result r = drops.cast(chest.chestId, item.itemKey,
                player.getUniqueId().toString(), choice);
        if (r != null) deliverWon(chest);
        // Module.cast resolves on allCast; re-render so lore/status is fresh.
        openChest(player, chest);
    }

    /** LEG 5: right-clicking a chest anchor block opens the GUI. */
    @EventHandler
    public void onAnchorInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;
        Material type = event.getClickedBlock().getType();
        if (type != Material.CHEST && type != Material.TRAPPED_CHEST) return;
        if (drops == null || !drops.anchorBlock()) return;
        ChestState chest = chestFor(event.getPlayer());
        if (chest == null) return;
        event.setCancelled(true);
        openChest(event.getPlayer(), chest);
    }

    /** Roll timer + expiry: items still UNROLLED once the chest is
     *  older than rollMillis resolve via drops.resolveItem (non-casters
     *  count as Pass in the core); then the module expiry sweep runs. */
    private void sweep() {
        if (drops == null) return;
        long now = System.currentTimeMillis();
        for (ChestState chest : drops.allChests()) {
            if (now - chest.createdAtMillis >= rollMillis) {
                for (ChestState.ChestItem item : chest.items) {
                    if (item.status == ChestState.ItemStatus.UNROLLED) {
                        RollResolver.Result r = drops.resolveItem(chest.chestId, item.itemKey);
                        if (r != null) deliverWon(chest);
                    }
                }
                deliverWon(chest); // WON-but-undelivered (e.g. restored) items
            }
        }
        Set<String> rowsBefore = new HashSet<>();
        if (drops.store() != null) {
            for (ExcelDropsStateStore.PendingDelivery d : drops.store().deliveries()) rowsBefore.add(d.deliveryId);
        }
        drops.sweepExpired(now);
        announceNewOverflow(rowsBefore);
        chestStacks.keySet().retainAll(
                drops.allChests().stream().map(c -> c.chestId).collect(java.util.stream.Collectors.toSet()));
    }

    private boolean deny(CommandSender sender) {
        sender.sendMessage("ExcelDrops: you do not have permission for that.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("chest", "claim", "mode", "inspect")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("mode")) {
            for (String s : List.of("group-loot", "round-robin", "master-loot", "personal")) {
                if (s.startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(s);
            }
        }
        return out;
    }
}
