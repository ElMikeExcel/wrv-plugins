package excelemfixes.shareddungeonloot;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.List;
import java.util.logging.Logger;

/**
 * The shared-dungeon-loot module (module id shared-dungeon-loot):
 * the fold of the standalone ExcelSharedDungeonLoot 0.1.0
 * (D139 Unit B, D142/D143; consolidation programme D245/D246,
 * fold wave 2, Dec 4, 2026) into this pack. Behaviour is 0.1.0's,
 * ported class for class; the /sharedloot command, its status
 * shape and the excelshareddungeonloot.admin permission node are
 * exactly the standalone's.
 *
 * OWNER-USABILITY (D246): toggleable
 * (modules.shared-dungeon-loot.enabled - off means the listener
 * is never registered, the command does not exist, and the stock
 * EliteMobs vote runs untouched) and config-driven (debug from
 * the same config section only). No server-specific names,
 * paths, UUIDs or content IDs appear in code or shipped
 * defaults. SHIPPED DEFAULTS vs LIVE WRV VALUES: the standalone
 * shipped debug:false, but WRV's LIVE config runs debug=true
 * (verified at the fold gate, Dec 4, 2026 live pull), so this
 * module ships debug=true to match the live server exactly;
 * enabled=true in both.
 *
 * STATE: none. This module is config-only - it writes no data
 * files anywhere, so NO migration is needed when folding (the
 * standalone wrote none either). Removing the module (or setting
 * its toggle off) restores stock EliteMobs behaviour.
 *
 * <p>Every eligible party member in an instanced dungeon gets an identical
 * copy of the dungeon boss equipment loot instead of one item entering
 * EliteMobs' Need/Greed vote. See DESIGN.md for the bytecode-grounded
 * mechanism (EliteMobDeathEvent LOWEST snapshot + MONITOR intercept,
 * single roll, reflection seam to close the vote table) and the fail-safe
 * stand-down rules. Deleting this jar restores stock EliteMobs behaviour;
 * nothing else is written anywhere.
 */
public final class SharedDungeonLootModule implements FixModule, CommandExecutor {

    static final String VERSION = "0.1.0";

    private final VoteTableSeam seam = new VoteTableSeam();
    private ModuleContext ctx;
    private DungeonLootListener listener;
    private boolean enabledInConfig = true;
    private boolean debug = false;
    private boolean eliteMobsPresent = false;

    private int snapshots;
    private int intercepts;
    private int suppressed;
    private int deliveredPlayers;
    private int deliveredClones;
    private int overflowDrops;
    private int seamFailures;
    private final Map<String, Integer> standDowns = new HashMap<>();

    @Override
    public String id() {
        return "shared-dungeon-loot";
    }

    @Override
    public String displayName() {
        return "Shared Dungeon Loot";
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        org.bukkit.configuration.ConfigurationSection cfg =
                ctx.plugin().getConfig().getConfigurationSection("modules.shared-dungeon-loot");
        enabledInConfig = cfg == null || cfg.getBoolean("enabled", true);
        debug = cfg == null || cfg.getBoolean("debug", true);

        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        eliteMobsPresent = em != null && em.isEnabled();
        if (!eliteMobsPresent) {
            ctx.logger().warning("EliteMobs not present/enabled: standing by, stock behaviour "
                    + "unchanged. The listener is not registered until EliteMobs is up.");
        } else {
            ctx.logger().info("EliteMobs link: UP - " + em.getDescription().getVersion());
            boolean seamOk = seam.resolve();
            ctx.logger().info("Vote-suppression seam: " + seam.detail());
            if (!seamOk) {
                ctx.logger().warning("Vote-suppression seam FAILED to resolve: intercepts will "
                        + "stand down and the stock vote will proceed. No loot is at risk.");
            }
            listener = new DungeonLootListener(this);
            Bukkit.getPluginManager().registerEvents(listener, ctx.plugin());
        }
        ctx.registerCommand("sharedloot", List.of(), "/sharedloot status", this);
        ctx.logger().info("Shared Dungeon Loot module enabled (fold of ExcelSharedDungeonLoot v"
                + VERSION + ", enabled=" + enabledInConfig + ", debug=" + debug + ").");
    }

    /** The pack plugin (scheduler / registration handle for the listener). */
    JavaPlugin plugin() {
        return ctx.plugin();
    }

    /** The pack logger. */
    Logger logger() {
        return ctx.logger();
    }

    @Override
    public void onDisable() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        if (ctx != null) {
            ctx.logger().info("Shared Dungeon Loot module disabled: snapshots=" + snapshots
                    + " intercepts=" + intercepts + " suppressed=" + suppressed
                    + " deliveredPlayers=" + deliveredPlayers + " deliveredClones=" + deliveredClones
                    + " overflowDrops=" + overflowDrops + " seamFailures=" + seamFailures
                    + " standDowns=" + standDowns + ".");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !args[0].equalsIgnoreCase("status")) {
            sender.sendMessage("Usage: /sharedloot status");
            return true;
        }
        if (!sender.hasPermission("excelshareddungeonloot.admin")) {
            sender.sendMessage("You do not have permission to view shared-loot status.");
            return true;
        }
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        String emLine = (em != null && em.isEnabled())
                ? "EliteMobs link: UP - EliteMobs " + em.getDescription().getVersion()
                : "EliteMobs link: DOWN - plugin not present/enabled";
        sender.sendMessage("Shared Dungeon Loot module status: v" + VERSION + " (fold of ExcelSharedDungeonLoot)"
                + " (enabled=" + enabledInConfig + ", debug=" + debug + ")");
        sender.sendMessage(emLine);
        sender.sendMessage("Vote-suppression seam: "
                + (seam.isResolved() ? "OK" : "UNAVAILABLE") + " - " + seam.detail());
        sender.sendMessage("Counters: snapshots=" + snapshots + " intercepts=" + intercepts
                + " suppressed=" + suppressed + " deliveredPlayers=" + deliveredPlayers
                + " deliveredClones=" + deliveredClones + " overflowDrops=" + overflowDrops
                + " seamFailures=" + seamFailures + " standDowns=" + standDowns);
        return true;
    }

    VoteTableSeam seam() {
        return seam;
    }

    boolean isEnabledInConfig() {
        return enabledInConfig;
    }

    void debug(String message) {
        if (debug) {
            ctx.logger().info("[debug] " + message);
        }
    }

    void recordSnapshot() {
        snapshots++;
    }

    void recordIntercept() {
        intercepts++;
    }

    void recordSuppressed() {
        suppressed++;
    }

    void recordDelivered(int players, int clones, int overflow) {
        deliveredPlayers += players;
        deliveredClones += clones;
        overflowDrops += overflow;
    }

    void recordSeamFailure() {
        seamFailures++;
    }

    void recordStandDown(String reason) {
        standDowns.merge(reason, 1, Integer::sum);
    }
}
