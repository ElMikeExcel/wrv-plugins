package com.winkreyes.excelatlas;

import com.winkreyes.excelatlas.core.ZoomLevel;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.map.MapView;

/**
 * /atlas — give / zoom / markers / settings. The command surface is
 * the Bedrock fallback for anything the menu covers: every setting
 * here is reachable by typing, on either platform.
 */
public final class AtlasCommands implements CommandExecutor {

    private final ExcelAtlas plugin;

    public AtlasCommands(ExcelAtlas plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "give" -> {
                if (!sender.hasPermission("excelatlas.admin")) {
                    sender.sendMessage("§cYou need excelatlas.admin to give an Atlas.");
                    return true;
                }
                Player target;
                if (args.length >= 2) {
                    target = plugin.getServer().getPlayer(args[1]);
                    if (target == null) {
                        sender.sendMessage("§cNo online player named " + args[1] + ".");
                        return true;
                    }
                } else if (sender instanceof Player p) {
                    target = p;
                } else {
                    sender.sendMessage("§cUsage: /atlas give <player>");
                    return true;
                }
                giveAtlas(target);
                sender.sendMessage("§aGave an Atlas to " + target.getName() + ".");
                if (!sender.equals(target)) {
                    target.sendMessage("§aYou received an Atlas — hold it to see your live map.");
                }
                return true;
            }
            case "zoom" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("§cOnly a player can change zoom.");
                    return true;
                }
                AtlasPlayerState state = plugin.stateFor(player);
                if (args.length < 2) {
                    int across = ZoomLevel.blocksAcross(ZoomLevel.phase1LadderIndex(state.zoomSlot()));
                    player.sendMessage("§eAtlas zoom " + (state.zoomSlot() + 1) + " of 3 — "
                            + across + " blocks across. Use /atlas zoom <0|1|2|in|out>.");
                    return true;
                }
                switch (args[1].toLowerCase()) {
                    case "in" -> {
                        if (state.zoomSlot() < 2) state.setZoomSlot(state.zoomSlot() + 1);
                    }
                    case "out" -> {
                        if (state.zoomSlot() > 0) state.setZoomSlot(state.zoomSlot() - 1);
                    }
                    case "0", "1", "2" -> state.setZoomSlot(Integer.parseInt(args[1]));
                    default -> {
                        player.sendMessage("§cUsage: /atlas zoom <0|1|2|in|out>");
                        return true;
                    }
                }
                int across = ZoomLevel.blocksAcross(ZoomLevel.phase1LadderIndex(state.zoomSlot()));
                player.sendMessage("§aAtlas zoom " + (state.zoomSlot() + 1) + " of 3 — "
                        + across + " blocks across.");
                return true;
            }
            case "markers" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("§cOnly a player can toggle markers.");
                    return true;
                }
                AtlasPlayerState state = plugin.stateFor(player);
                if (args.length >= 2) {
                    if (args[1].equalsIgnoreCase("on")) state.setMarkersOn(true);
                    else if (args[1].equalsIgnoreCase("off")) state.setMarkersOn(false);
                    else {
                        player.sendMessage("§cUsage: /atlas markers <on|off>");
                        return true;
                    }
                } else {
                    state.setMarkersOn(!state.markersOn());
                }
                player.sendMessage("§aFamily markers " + (state.markersOn() ? "ON" : "OFF") + ".");
                return true;
            }
            case "settings" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("§cOnly a player can open Atlas settings.");
                    return true;
                }
                AtlasSettingsMenu.open(plugin, player);
                return true;
            }
            default -> {
                sendHelp(sender);
                return true;
            }
        }
    }

    private void giveAtlas(Player target) {
        AtlasPlayerState state = plugin.stateFor(target);
        MapView view = target.getServer().createMap(target.getWorld());
        int ladderIndex = ZoomLevel.phase1LadderIndex(state.zoomSlot());
        view.setScale(MapView.Scale.valueOf(ZoomLevel.scaleName(ladderIndex)));
        view.setCenterX(target.getLocation().getBlockX());
        view.setCenterZ(target.getLocation().getBlockZ());
        view.addRenderer(new AtlasRenderer(plugin));
        view.setTrackingPosition(false);
        state.setMapView(view);
        ItemStack atlas = AtlasItem.mint(plugin, plugin.atlasRegistryId(), view.getId());
        target.getInventory().addItem(atlas);
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6Atlas — §e/atlas give [player] §7(admin) §e| zoom <0|1|2|in|out> §e| markers <on|off> §e| settings");
    }
}
