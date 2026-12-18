package com.winkreyes.excelshareddungeonloot;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * ExcelSharedDungeonLoot 0.1.0 (D139 Unit B, D142/D143).
 *
 * <p>Every eligible party member in an instanced dungeon gets an identical
 * copy of the dungeon boss equipment loot instead of one item entering
 * EliteMobs' Need/Greed vote. See DESIGN.md for the bytecode-grounded
 * mechanism (EliteMobDeathEvent LOWEST snapshot + MONITOR intercept,
 * single roll, reflection seam to close the vote table) and the fail-safe
 * stand-down rules. Deleting this jar restores stock EliteMobs behaviour;
 * nothing else is written anywhere.
 */
public final class ExcelSharedDungeonLoot extends JavaPlugin implements CommandExecutor {

    static final String VERSION = "0.1.0";

    private final VoteTableSeam seam = new VoteTableSeam();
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
    public void onEnable() {
        saveDefaultConfig();
        enabledInConfig = getConfig().getBoolean("enabled", true);
        debug = getConfig().getBoolean("debug", false);

        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        eliteMobsPresent = em != null && em.isEnabled();
        if (!eliteMobsPresent) {
            getLogger().warning("EliteMobs not present/enabled: standing by, stock behaviour "
                    + "unchanged. The listener is not registered until EliteMobs is up.");
        } else {
            getLogger().info("EliteMobs link: UP - " + em.getDescription().getVersion());
            boolean seamOk = seam.resolve();
            getLogger().info("Vote-suppression seam: " + seam.detail());
            if (!seamOk) {
                getLogger().warning("Vote-suppression seam FAILED to resolve: intercepts will "
                        + "stand down and the stock vote will proceed. No loot is at risk.");
            }
            Bukkit.getPluginManager().registerEvents(new DungeonLootListener(this), this);
        }
        if (getCommand("sharedloot") != null) {
            getCommand("sharedloot").setExecutor(this);
        }
        getLogger().info("ExcelSharedDungeonLoot v" + VERSION + " enabled (enabled="
                + enabledInConfig + ", debug=" + debug + ").");
    }

    @Override
    public void onDisable() {
        getLogger().info("ExcelSharedDungeonLoot v" + VERSION + " disabled: snapshots=" + snapshots
                + " intercepts=" + intercepts + " suppressed=" + suppressed
                + " deliveredPlayers=" + deliveredPlayers + " deliveredClones=" + deliveredClones
                + " overflowDrops=" + overflowDrops + " seamFailures=" + seamFailures
                + " standDowns=" + standDowns + ".");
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
        sender.sendMessage("ExcelSharedDungeonLoot status: v" + VERSION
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
            getLogger().info("[debug] " + message);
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
