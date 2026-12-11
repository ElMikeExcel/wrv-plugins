package com.excelmc.iriswitness;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.logging.Level;

/**
 * IrisWitness — MIRROR-ONLY server-side witness for IrisBody capability probes
 * (task FO-DROP-1796998384872, G7 of P-DENFRY-CAPABILITY-AUDIT-20261208).
 *
 * Logs one line per observed event to plugins/IrisWitness/witness.log:
 *   tick=<server tick> event=<NAME> player=<name> <key=value details>
 * The probe runner (run_probe.py) judges a probe ONLY from these lines,
 * between MARK START / MARK END lines for that probe run — never from the
 * client's own account of itself (Duet design rule).
 *
 * Commands (console/RCON or op — harness only, never a probe step):
 *   /witness mark <label...>            -> MARK <label>
 *   /witness snap <KIND> <player>       -> server-side read-back snapshot:
 *        STATE_SNAPSHOT | INVENTORY_SNAPSHOT | ENTITIES_SNAPSHOT |
 *        CROSSHAIR_BLOCK | FRAME_REQUEST | TRACK_TICK | USE_HOLD |
 *        ALL_KEYS_UP | DIALOG_BUTTON
 *      Snapshots READ server state; they never move, give, teleport or
 *      otherwise perform any part of a probe step.
 */
public final class IrisWitness extends JavaPlugin {
    private File logFile;
    private BufferedWriter writer;

    @Override
    public void onEnable() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().warning("could not create data folder");
        }
        logFile = new File(getDataFolder(), "witness.log");
        try {
            writer = new BufferedWriter(new FileWriter(logFile, true));
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "cannot open witness.log", e);
            return;
        }
        getServer().getPluginManager().registerEvents(new WitnessListener(this), this);
        log("WITNESS_START", "-", "plugin=IrisWitness version=" + getDescription().getVersion());
        getLogger().info("IrisWitness enabled, logging to " + logFile.getPath());
    }

    @Override
    public void onDisable() {
        try {
            log("WITNESS_STOP", "-", "");
            if (writer != null) writer.close();
        } catch (IOException ignored) { }
    }

    public synchronized void log(String event, String player, String details) {
        if (writer == null) return;
        try {
            writer.write("tick=" + Bukkit.getCurrentTick()
                    + " event=" + event
                    + " player=" + player
                    + (details == null || details.isEmpty() ? "" : " " + details)
                    + "\n");
            writer.flush();
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "witness write failed", e);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("witness")) return false;
        if (args.length >= 2 && args[0].equalsIgnoreCase("mark")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < args.length; i++) { if (i > 1) sb.append(' '); sb.append(args[i]); }
            log("MARK", "-", sb.toString());
            return true;
        }
        if (args.length >= 3 && args[0].equalsIgnoreCase("snap")) {
            Player p = Bukkit.getPlayerExact(args[2]);
            if (p == null) { sender.sendMessage("no such player online: " + args[2]); return true; }
            String kind = args[1].toUpperCase();
            switch (kind) {
                case "STATE_SNAPSHOT":
                    log(kind, p.getName(), "health=" + p.getHealth() + " food=" + p.getFoodLevel()
                            + " saturation=" + p.getSaturation() + " xp_level=" + p.getLevel()
                            + " world=" + p.getWorld().getName() + " gamemode=" + p.getGameMode()
                            + " pos=" + fmt(p.getLocation().getX()) + "," + fmt(p.getLocation().getY()) + "," + fmt(p.getLocation().getZ()));
                    return true;
                case "INVENTORY_SNAPSHOT": {
                    StringBuilder sb = new StringBuilder("held_slot=" + p.getInventory().getHeldItemSlot());
                    for (int i = 0; i < p.getInventory().getSize(); i++) {
                        ItemStack it = p.getInventory().getItem(i);
                        if (it != null) sb.append(" slot").append(i).append('=').append(it.getType()).append('x').append(it.getAmount());
                    }
                    log(kind, p.getName(), sb.toString());
                    return true;
                }
                case "ENTITIES_SNAPSHOT": {
                    StringBuilder sb = new StringBuilder();
                    for (Entity e : p.getNearbyEntities(32, 32, 32)) {
                        sb.append(' ').append(e.getType()).append('@')
                          .append(fmt(e.getLocation().distance(p.getLocation())));
                    }
                    log(kind, p.getName(), "nearby=" + (sb.length() == 0 ? "none" : sb.toString().trim()));
                    return true;
                }
                case "CROSSHAIR_BLOCK": {
                    RayTraceResult r = p.rayTraceBlocks(6.0);
                    log(kind, p.getName(), r != null && r.getHitBlock() != null
                            ? "block=" + r.getHitBlock().getType() + " face=" + r.getHitBlockFace()
                            : "block=none");
                    return true;
                }
                case "ALL_KEYS_UP":
                    // Server-side read-back: velocity ~0 and no sneak/sprint state.
                    log(kind, p.getName(), "velocity=" + fmt(p.getVelocity().length())
                            + " sneaking=" + p.isSneaking() + " sprinting=" + p.isSprinting());
                    return true;
                case "FRAME_REQUEST":
                case "TRACK_TICK":
                case "USE_HOLD":
                case "DIALOG_BUTTON":
                    // Marker kinds: the session runner issues these at the moment it
                    // performs the matching client-side action; the witness stamps the
                    // server tick so ordering against real events is provable.
                    log(kind, p.getName(), "server_tick_stamp=1");
                    return true;
                default:
                    sender.sendMessage("unknown snap kind: " + kind);
                    return true;
            }
        }
        sender.sendMessage("usage: /witness mark <label> | /witness snap <KIND> <player>");
        return true;
    }

    static String fmt(double d) { return String.format(java.util.Locale.US, "%.2f", d); }
}
