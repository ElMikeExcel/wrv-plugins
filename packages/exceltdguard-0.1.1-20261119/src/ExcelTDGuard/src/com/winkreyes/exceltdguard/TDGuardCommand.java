package com.winkreyes.exceltdguard;

import com.winkreyes.exceltdguard.core.Snapshot;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The one admin command (SCOPE.md section 4):
 * /exceltdguard status|reload|clear <player>
 */
final class TDGuardCommand implements CommandExecutor, TabCompleter {

    private final ExcelTDGuard plugin;

    TDGuardCommand(ExcelTDGuard plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(ExcelTDGuard.PERM_ADMIN)) {
            sender.sendMessage("ExcelTDGuard: you need " + ExcelTDGuard.PERM_ADMIN + ".");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("ExcelTDGuard: usage /exceltdguard <status|reload|clear <player>>");
            return true;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "status" -> {
                var s = plugin.settings();
                sender.sendMessage("ExcelTDGuard: TD names " + s.tdNames()
                        + ", name prefixes " + s.tdNamePrefixes()
                        + ", keys " + s.tdKeys() + ", key prefixes " + s.tdKeyPrefixes()
                        + "; sweep " + s.sweepPeriodTicks() + " ticks"
                        + "; snapshots held: " + plugin.store().size());
                for (Map.Entry<UUID, Snapshot> e : plugin.store().view().entrySet()) {
                    Player p = Bukkit.getPlayer(e.getKey());
                    String who = p != null ? p.getName() : e.getKey().toString();
                    Snapshot snap = e.getValue();
                    sender.sendMessage("  " + who + ": food=" + snap.food()
                            + " allowFlight=" + snap.allowFlight()
                            + " flySpeed=" + snap.flySpeed()
                            + " entry=" + snap.entryWorld()
                            + (snap.midSessionCapture() ? " (mid-session capture)" : "")
                            + (snap.flightStripPending() ? " (flight strip pending)" : ""));
                }
            }
            case "reload" -> sender.sendMessage(plugin.reloadAll()
                    ? "ExcelTDGuard: config reloaded."
                    : "ExcelTDGuard: reload FAILED - previous settings kept (see log).");
            case "clear" -> {
                if (args.length < 2) {
                    sender.sendMessage("ExcelTDGuard: usage /exceltdguard clear <player>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                UUID id = target != null ? target.getUniqueId() : null;
                if (id == null) {
                    // Offline clear by exact UUID string is also accepted.
                    try { id = UUID.fromString(args[1]); } catch (IllegalArgumentException ignored) { }
                }
                if (id == null) {
                    sender.sendMessage("ExcelTDGuard: no online player named '" + args[1] + "'.");
                } else {
                    boolean cleared = plugin.store().clear(id);
                    sender.sendMessage(cleared
                            ? "ExcelTDGuard: snapshot cleared for " + args[1] + "."
                            : "ExcelTDGuard: no snapshot held for " + args[1] + ".");
                }
            }
            default -> sender.sendMessage(
                    "ExcelTDGuard: usage /exceltdguard <status|reload|clear <player>>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("status", "reload", "clear")) {
                if (s.startsWith(args[0].toLowerCase(java.util.Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("clear")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(java.util.Locale.ROOT)
                        .startsWith(args[1].toLowerCase(java.util.Locale.ROOT))) out.add(p.getName());
            }
        }
        return out;
    }
}
