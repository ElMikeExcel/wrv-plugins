package excelemfixes.gearsets;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import excelemfixes.gearsets.GearSetDef.ProcKind;
import excelemfixes.gearsets.grant.SweepOutcome;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Module: gear sets (BRIEF gear-sets §6.4, design settled Nov 30,
 * 2026). Quest-line armour sets gain a set bonus when all 4
 * pieces are worn: a damage dealt / damage taken modifier
 * (type 1) and an on-hit proc (type 2) - the two PROVEN bonus
 * types from §6.2. Set definitions are config data; adding a
 * set for a new expansion is a config block, not code.
 *
 * WHAT THIS MODULE DOES NOT DO: it never touches ability
 * pacing, resource costs, or resource pools. EliteMobs 10.9.17
 * ACS has no per-ability cooldown mechanic and no supported
 * write path to its class-resource pool (cooldown spike,
 * Nov 30, 2026, DISPROVEN; grant-path re-verification,
 * Dec 1, 2026, Leg 1: ClassResourceController.grant exists but
 * its only instance is a private field of AdvancedCombatModule
 * with no accessor, no service, and no addon-API channel).
 * Set lore therefore never promises that mechanic.
 *
 * Equip detection mirrors EM's own ItemSetRefresher shape:
 * recompute on inventory close, join, and a slow periodic
 * refresh; cache the active set per player.
 *
 * The grant service (§6.3, milestone rework Dec 1, 2026)
 * lives in the grant subpackage: pieces are earned
 * progressively at quest-line milestones (spacing = line
 * length / piece count, read from EliteMobs' own lockout
 * permissions), and a completion-record sweep backfills every
 * earned piece still owed - the old completion grant survives
 * as the end-state catch-up. Routing is through
 * ExcelBossTrial's /bossrewards claims (never a direct give),
 * exactly once per player + set + piece (persisted ledger).
 */
public final class GearSetsModule implements FixModule, Listener, org.bukkit.command.CommandExecutor {

    private ModuleContext ctx;
    private boolean active;
    private BukkitTask refreshTask;
    private BukkitTask packTask;
    private List<GearSetDef> sets = GearSetDefaults.all();
    // Auto-register state (v46): the last pack verdict per bound set,
    // the raw (pre-gate) definitions, and the loaded quest-file scan.
    private final Map<String, PackState.Verdict> packVerdicts = new LinkedHashMap<>();
    private List<GearSetDef> shippedSets = GearSetDefaults.all();
    private Set<String> presentQuestFiles;
    private boolean autoRegister = true;
    private int packRecheckSeconds = 60;
    private final Map<UUID, GearSetDef> activeSetByPlayer = new HashMap<>();
    private final Map<UUID, Long> lastProcTickByPlayer = new HashMap<>();
    private final Map<UUID, Mark> markByTarget = new HashMap<>();
    private boolean debug;
    private excelemfixes.gearsets.grant.GearSetGrantService grantService;
    private boolean grantSweepOnJoin = true;

    private record Mark(UUID marker, long expiresTick, double fraction) {}

    @Override public String id() { return "gear-sets"; }
    @Override public String displayName() { return "Gear Sets"; }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        loadSettings();
        active = true;
        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        refreshTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(),
                () -> Bukkit.getOnlinePlayers().forEach(this::refreshPlayer), 100L, 100L);
        Bukkit.getOnlinePlayers().forEach(this::refreshPlayer);
        startGrantService();
        ctx.logger().info("Gear Sets ready - " + sets.stream().filter(GearSetDef::enabled).count()
                + " quest-line sets active (bonus at 4 of 4 worn).");
        if (autoRegister && packRecheckSeconds > 0) {
            long period = packRecheckSeconds * 20L;
            packTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(), this::recheckPacks, period, period);
        }
    }

    @Override
    public void onDisable() {
        active = false;
        if (packTask != null) { packTask.cancel(); packTask = null; }
        if (refreshTask != null) { refreshTask.cancel(); refreshTask = null; }
        HandlerList.unregisterAll(this);
        activeSetByPlayer.clear();
        lastProcTickByPlayer.clear();
        markByTarget.clear();
    }

    @Override public void reload() { loadSettings(); Bukkit.getOnlinePlayers().forEach(this::refreshPlayer); }

    private void loadSettings() {
        ConfigurationSection cfg = ctx.moduleConfig();
        if (cfg == null) { shippedSets = sets; applyAutoRegister(); return; }
        debug = cfg.getBoolean("debug", false);
        ConfigurationSection auto = cfg.getConfigurationSection("auto-register");
        autoRegister = auto == null || auto.getBoolean("enabled", true);
        packRecheckSeconds = auto != null ? auto.getInt("recheck-seconds", 60) : 60;
        ConfigurationSection setsSection = cfg.getConfigurationSection("sets");
        if (setsSection == null) { shippedSets = sets; applyAutoRegister(); return; }
        Map<String, GearSetDef> byId = new HashMap<>();
        for (GearSetDef def : GearSetDefaults.all()) byId.put(def.id(), def);
        for (String key : setsSection.getKeys(false)) {
            ConfigurationSection s = setsSection.getConfigurationSection(key);
            if (s == null) continue;
            GearSetDef base = byId.get(key);
            List<String> pieces = s.getStringList("pieces");
            byId.put(key, new GearSetDef(
                    key,
                    s.getString("display-name", base != null ? base.displayName() : key),
                    s.getBoolean("enabled", base != null && base.enabled()),
                    pieces.isEmpty() && base != null ? base.pieceNames() : pieces,
                    s.getDouble("damage-dealt-fraction", base != null ? base.damageDealtFraction() : 0.0),
                    s.getDouble("damage-taken-reduction-fraction", base != null ? base.damageTakenReductionFraction() : 0.0),
                    parseProc(s.getString("proc", base != null ? base.proc().name() : "NONE")),
                    s.getDouble("proc-amount", base != null ? base.procAmount() : 0.0),
                    s.getInt("proc-duration-ticks", base != null ? base.procDurationTicks() : 0),
                    s.getInt("proc-cooldown-ticks", base != null ? base.procCooldownTicks() : 200),
                    s.getString("theme-line", base != null ? base.themeLine() : "")));
        }
        sets = List.copyOf(byId.values());
        shippedSets = sets;
        applyAutoRegister();
    }

    // ---- auto-register (v46): pack-state gating ----

    /**
     * Recompute which shipped sets are ACTIVE from live pack state
     * (PackState / PackBindings): ExcelExpansions' release-state
     * overlay plus each pack's EliteMobs descriptor flag. A bound
     * set whose pack is not live is held inactive; it registers
     * itself when the pack goes live - no manual enable step.
     * Also refreshes the loaded-quest scan the grant service uses
     * for milestone spacing. Fails open to the shipped flags when
     * the plugins folder cannot be resolved (never on live).
     */
    private void applyAutoRegister() {
        presentQuestFiles = null;
        if (!autoRegister) { sets = shippedSets; packVerdicts.clear(); return; }
        File pluginsFolder = pluginsFolder();
        if (pluginsFolder == null) { sets = shippedSets; return; }
        Map<String, String> overlay = PackState.parseReleaseStateOverlay(
                readText(new File(new File(pluginsFolder, "ExcelExpansions"), "release-state.txt")));
        File packages = new File(new File(pluginsFolder, "EliteMobs"), "content_packages");
        List<PackBinding> bindings = PackBindings.withOverrides(PackBindings.all(), configBindings());
        Map<String, PackState.Verdict> previousVerdicts = new LinkedHashMap<>(packVerdicts);
        Map<String, Boolean> wasActive = new HashMap<>();
        for (GearSetDef def : sets) wasActive.put(def.id(), def.enabled());
        boolean firstPass = previousVerdicts.isEmpty();
        Map<String, PackState.Verdict> verdicts = new LinkedHashMap<>();
        sets = PackState.activeSets(shippedSets, bindings, overlay,
                b -> PackState.parseDescriptorEnabled(readText(new File(packages, b.descriptorFile()))),
                verdicts);
        packVerdicts.clear();
        packVerdicts.putAll(verdicts);
        presentQuestFiles = scanQuestFiles(new File(new File(pluginsFolder, "EliteMobs"), "customquests"));
        for (GearSetDef def : sets) {
            PackState.Verdict v = verdicts.get(def.id());
            if (v == null) continue;
            // Full table on the first pass; on rechecks, log only a
            // set whose verdict or active state actually changed.
            if (!firstPass && v.equals(previousVerdicts.get(def.id()))
                    && wasActive.getOrDefault(def.id(), def.enabled()) == def.enabled()) continue;
            ctx.logger().info("Gear Sets auto-register: set=" + def.id()
                    + " pack=" + PackBindings.bySetId(bindings, def.id()).packSlug()
                    + " (" + v.describe() + ") -> " + (def.enabled() ? "ACTIVE" : "inactive"));
        }
    }

    /** Periodic re-check: a pack that goes live registers its sets without a restart. */
    private void recheckPacks() {
        if (!active) return;
        long before = sets.stream().filter(GearSetDef::enabled).count();
        applyAutoRegister();
        long after = sets.stream().filter(GearSetDef::enabled).count();
        if (before != after) {
            ctx.logger().info("Gear Sets auto-register: pack state changed - "
                    + after + " quest-line sets active.");
            Bukkit.getOnlinePlayers().forEach(this::refreshPlayer);
        }
    }

    /** Optional per-set binding overrides from config (auto-register.packs.<set-id>). */
    private List<PackBinding> configBindings() {
        List<PackBinding> out = new ArrayList<>();
        ConfigurationSection cfg = ctx.moduleConfig();
        ConfigurationSection packs = cfg != null ? cfg.getConfigurationSection("auto-register.packs") : null;
        if (packs == null) return out;
        for (String setId : packs.getKeys(false)) {
            ConfigurationSection p = packs.getConfigurationSection(setId);
            if (p == null) continue;
            out.add(new PackBinding(setId, p.getString("pack-slug", ""), p.getString("row", ""),
                    p.getString("descriptor", ""), p.getString("initial-state", "unreleased")));
        }
        return out;
    }

    private File pluginsFolder() {
        File data = ctx.plugin().getDataFolder();
        return data != null ? data.getParentFile() : null;
    }

    private static String readText(File file) {
        try { return file != null && file.isFile() ? Files.readString(file.toPath()) : null; }
        catch (Throwable t) { return null; }
    }

    /** File names present under EliteMobs' customquests tree (recursive), or null if unscannable. */
    private static Set<String> scanQuestFiles(File root) {
        if (root == null || !root.isDirectory()) return null;
        Set<String> out = new HashSet<>();
        try (var walk = Files.walk(root.toPath())) {
            walk.filter(Files::isRegularFile).forEach(p -> out.add(p.getFileName().toString()));
        } catch (Throwable t) { return null; }
        return out;
    }

    /**
     * The grant lines with milestone spacing computed from the
     * LOADED quest count (PackState.loadedLine over the scan
     * above): a partially staged line registers with the spacing
     * of the line that is really there. Unscannable = authored
     * line unchanged.
     */
    private List<excelemfixes.gearsets.grant.GearSetGrantDef> grantLines() {
        List<excelemfixes.gearsets.grant.GearSetGrantDef> base =
                excelemfixes.gearsets.grant.GearSetGrantDefaults.all();
        if (!autoRegister || presentQuestFiles == null) return base;
        List<excelemfixes.gearsets.grant.GearSetGrantDef> out = new ArrayList<>();
        for (excelemfixes.gearsets.grant.GearSetGrantDef line : base) {
            List<String> loaded = PackState.loadedLine(line.lineQuestFiles(), presentQuestFiles);
            out.add(loaded.equals(line.lineQuestFiles()) ? line
                    : new excelemfixes.gearsets.grant.GearSetGrantDef(line.setId(), line.lineId(),
                            line.grantEnabled(), line.triggerMode(), line.triggerQuestFiles(),
                            line.itemFiles(), line.sweepEligible(), loaded));
        }
        return List.copyOf(out);
    }

    private static ProcKind parseProc(String raw) {
        if (raw == null) return ProcKind.NONE;
        try { return ProcKind.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException e) { return ProcKind.NONE; }
    }

    // ---- equip detection ----

    private void refreshPlayer(Player player) {
        if (!active || player == null) return;
        List<String> worn = wornNames(player);
        GearSetDef found = null;
        for (GearSetDef def : sets) {
            if (GearSetMath.fullSet(def, worn)) { found = def; break; }
        }
        GearSetDef previous = activeSetByPlayer.get(player.getUniqueId());
        if (found == null) activeSetByPlayer.remove(player.getUniqueId());
        else activeSetByPlayer.put(player.getUniqueId(), found);
        if (found != null && !found.equals(previous) && !found.themeLine().isBlank()) {
            player.sendMessage("§6[Gear Set] §f" + found.displayName() + " complete! " + found.themeLine());
        }
    }

    private static List<String> wornNames(Player player) {
        ItemStack[] armour = player.getInventory().getArmorContents();
        // Bukkit order is boots, leggings, chestplate, helmet; we need HEAD..FEET.
        List<String> names = new ArrayList<>(4);
        names.add(nameOf(armour.length > 3 ? armour[3] : null));
        names.add(nameOf(armour.length > 2 ? armour[2] : null));
        names.add(nameOf(armour.length > 1 ? armour[1] : null));
        names.add(nameOf(armour.length > 0 ? armour[0] : null));
        return names;
    }

    private static String nameOf(ItemStack item) {
        if (item == null || item.getType().isAir()) return "";
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName() ? meta.getDisplayName() : "";
    }

    @EventHandler public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) refreshPlayer(player);
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        refreshPlayer(event.getPlayer());
        if (grantService != null && grantSweepOnJoin) {
            UUID uuid = event.getPlayer().getUniqueId();
            Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
                Player online = Bukkit.getPlayer(uuid);
                if (online != null && online.isOnline()) grantService.sweepPlayer(online, "join-sweep");
            }, 60L);
        }
    }

    // ---- grant service (SS6.3) ----

    private void startGrantService() {
        ConfigurationSection cfg = ctx.moduleConfig();
        ConfigurationSection grant = cfg != null ? cfg.getConfigurationSection("grant") : null;
        if (grant != null && !grant.getBoolean("enabled", true)) {
            ctx.logger().info("Gear Sets grant service disabled by config.");
            return;
        }
        grantSweepOnJoin = grant == null || grant.getBoolean("sweep-on-join", true);
        String template = grant != null
                ? grant.getString("bossrewards-command-template",
                        excelemfixes.gearsets.grant.GrantPolicy.DEFAULT_COMMAND_TEMPLATE)
                : excelemfixes.gearsets.grant.GrantPolicy.DEFAULT_COMMAND_TEMPLATE;
        boolean notify = grant == null || grant.getBoolean("notify-player", true);
        boolean verifyLanding = grant == null || grant.getBoolean("verify-claim-landing", true);
        long verifyPollMs = grant != null ? grant.getLong("verify-poll-ms",
                excelemfixes.gearsets.grant.ClaimVerification.DEFAULT_VERIFY_POLL_MS)
                : excelemfixes.gearsets.grant.ClaimVerification.DEFAULT_VERIFY_POLL_MS;
        grantService = new excelemfixes.gearsets.grant.GearSetGrantService(
                ctx, sets, grantLines(),
                ctx.plugin().getDataFolder(), template, notify, verifyLanding, verifyPollMs);
        if (Bukkit.getPluginManager().getPlugin("EliteMobs") != null) {
            Bukkit.getPluginManager().registerEvents(
                    new excelemfixes.gearsets.grant.GearSetQuestListener(grantService), ctx.plugin());
        } else {
            ctx.logger().info("Gear Sets grant service: EliteMobs absent - completion listener idle, sweeps still run.");
        }
        ctx.registerCommand("gearsets", List.of(), "/gearsets status|sweep [player]|reconcile [player]", this);
        ctx.logger().info("Gear Sets grant service ready - ledger holds "
                + grantService.ledgerGrantCount() + " granted pieces"
                + (grantService.ledgerBroken() ? " (LEDGER BROKEN - grants disabled)" : "") + ".");
    }

    @Override
    public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command,
                             String label, String[] args) {
        if (grantService == null) { sender.sendMessage("Gear Sets grant service is off."); return true; }
        String sub = args.length > 0 ? args[0].toLowerCase(java.util.Locale.ROOT) : "status";
        if (sub.equals("sweep")) {
            if (!sender.isOp() && !(sender instanceof Player)) { sender.sendMessage("Console/op only."); return true; }
            Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1])
                    : (sender instanceof Player p ? p : null);
            if (target == null) { sender.sendMessage("Usage: /gearsets sweep [online player]"); return true; }
            SweepOutcome outcome = grantService.sweepPlayer(target, "manual-sweep");
            sender.sendMessage(outcome.replyText(target.getName()));
            return true;
        }
        if (sub.equals("reconcile")) {
            if (!sender.isOp() && !(sender instanceof Player)) { sender.sendMessage("Console/op only."); return true; }
            if (!grantService.verifyClaimLanding()) {
                sender.sendMessage("Gear Sets reconcile is off: claim-landing verification is disabled by config.");
                return true;
            }
            if (args.length > 1) {
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("Usage: /gearsets reconcile [online player] (no argument = every ledgered player)"); return true; }
                int removed = grantService.reconcilePlayer(target.getUniqueId(), target.getName());
                sender.sendMessage("Gear Sets reconcile for " + target.getName() + ": "
                        + removed + " phantom ledger entr" + (removed == 1 ? "y" : "ies") + " removed.");
            } else {
                int removed = grantService.reconcileAll();
                sender.sendMessage("Gear Sets reconcile (all ledgered players): "
                        + removed + " phantom ledger entr" + (removed == 1 ? "y" : "ies") + " removed.");
            }
            return true;
        }
        if (sender instanceof Player player) {
            sender.sendMessage("§6[Gear Sets] §fGranted pieces so far: " + grantService.statusByPlayer(player.getUniqueId()));
        } else {
            sender.sendMessage("Gear Sets grant ledger: " + grantService.ledgerGrantCount() + " piece(s) granted total.");
        }
        for (GearSetDef def : sets) {
            PackState.Verdict v = packVerdicts.get(def.id());
            if (v != null) sender.sendMessage("Gear Sets pack state: " + def.id()
                    + " (" + v.describe() + ") -> " + (def.enabled() ? "ACTIVE" : "inactive"));
        }
        return true;
    }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        activeSetByPlayer.remove(event.getPlayer().getUniqueId());
        lastProcTickByPlayer.remove(event.getPlayer().getUniqueId());
    }

    // ---- type 1: damage dealt / taken ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!active) return;
        try {
            long now = Bukkit.getCurrentTick();
            // Marked-target bonus (a type-2 DAMAGE_MARK proc paying out on later hits).
            if (event.getEntity() instanceof LivingEntity target) {
                Mark mark = markByTarget.get(target.getUniqueId());
                if (mark != null) {
                    if (now > mark.expiresTick()) markByTarget.remove(target.getUniqueId());
                    else if (event.getDamager() instanceof Player marker && marker.getUniqueId().equals(mark.marker())) {
                        event.setDamage(GearSetMath.markedDamage(event.getDamage(), mark.fraction()));
                    }
                }
            }
            if (!(event.getDamager() instanceof Player attacker)) return;
            GearSetDef def = activeSetByPlayer.get(attacker.getUniqueId());
            if (def == null) return;
            event.setDamage(GearSetMath.boostedDamage(event.getDamage(), def));
            fireProc(attacker, def, event.getEntity() instanceof LivingEntity t ? t : null, now);
        } catch (Throwable failure) { logThrottled(failure); }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageTaken(EntityDamageEvent event) {
        if (!active) return;
        try {
            if (!(event.getEntity() instanceof Player victim)) return;
            if (event instanceof EntityDamageByEntityEvent) {
                // Attacker-axis already handled above; still apply victim axis here.
            }
            GearSetDef def = activeSetByPlayer.get(victim.getUniqueId());
            if (def == null) return;
            event.setDamage(GearSetMath.reducedDamage(event.getDamage(), def));
        } catch (Throwable failure) { logThrottled(failure); }
    }

    // ---- type 2: on-hit procs ----

    private void fireProc(Player attacker, GearSetDef def, LivingEntity target, long now) {
        if (def.proc() == ProcKind.NONE) return;
        long last = lastProcTickByPlayer.getOrDefault(attacker.getUniqueId(), Long.MIN_VALUE / 2);
        if (!GearSetMath.procReady(last, now, def.procCooldownTicks())) return;
        switch (def.proc()) {
            case SPEED_BURST -> attacker.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED, Math.max(1, def.procDurationTicks()), 1, true, false, true));
            case HEAL_ECHO -> {
                var attr = attacker.getAttribute(Attribute.MAX_HEALTH);
                double max = attr != null ? attr.getValue() : 20.0;
                attacker.setHealth(Math.min(max, attacker.getHealth() + Math.max(0.0, def.procAmount())));
            }
            case DAMAGE_MARK -> {
                if (target != null) {
                    markByTarget.put(target.getUniqueId(),
                            new Mark(attacker.getUniqueId(), now + Math.max(1, def.procDurationTicks()), def.procAmount()));
                    target.setGlowing(true);
                    Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
                        Mark current = markByTarget.get(target.getUniqueId());
                        if (current != null && current.marker().equals(attacker.getUniqueId())) target.setGlowing(false);
                    }, Math.max(1, def.procDurationTicks()));
                }
            }
            case NONE -> { return; }
        }
        lastProcTickByPlayer.put(attacker.getUniqueId(), now);
        if (debug) ctx.logger().info("GEAR-SETS proc=" + def.proc() + " set=" + def.id() + " player=" + attacker.getName());
    }

    private long lastFailureLogNanos;

    private void logThrottled(Throwable failure) {
        long now = System.nanoTime();
        if (now - lastFailureLogNanos < 60_000_000_000L) return;
        lastFailureLogNanos = now;
        ctx.logger().warning("Gear Sets: failure (" + failure.getClass().getSimpleName()
                + ": " + failure.getMessage() + "); module continues.");
    }
}
