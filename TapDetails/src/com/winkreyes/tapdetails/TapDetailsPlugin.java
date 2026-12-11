package com.winkreyes.tapdetails;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * TapDetails v2 — standalone two-tap details plugin for Bedrock players:
 * form menus (v1) plus chest GUIs (v2, first tap inspects, second tap takes).
 * Library-plugin: other plugins call TapDetailsAPI. Holds no items and no
 * player data beyond the currently open screen. The /tapdemo command is a
 * built-in demo host so a server owner can see the flow with no other plugin.
 */
public final class TapDetailsPlugin extends JavaPlugin {

    private static TapDetailsPlugin instance;

    static TapDetailsPlugin instance() { return instance; }

    String selectWord() { return getConfig().getString("words.select", "Select"); }
    String backWord() { return getConfig().getString("words.back", "Back"); }

    @Override public void onEnable() {
        instance = this;
        saveDefaultConfig();
        if (getConfig().getBoolean("chest.enabled", true)) {
            getServer().getPluginManager().registerEvents(new ChestTapListener(this), this);
            getLogger().info("TapDetails chest-GUI surface enabled (Bedrock first tap inspects, second tap takes).");
        }
        getLogger().info("TapDetails enabled — two-tap detail screens for Bedrock form menus.");
    }

    @Override public void onDisable() {
        instance = null;
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("tapdemo")) return false;
        if (!(sender instanceof Player player)) {
            getLogger().info("TapDetails demo is for in-game players.");
            return true;
        }
        List<TapEntry> demo = List.of(
            new TapEntry("apple", "Apple", "A plain apple.\nRestores a little hunger.\nThis is detail text only — nothing is selected yet."),
            new TapEntry("sword", "Iron Sword", "Damage: 6\nDurability: 250\nTap Select to choose this entry."),
            new TapEntry("book", "Guide Book", "A short book entry.\nFirst tap shows details; second tap (Select) confirms.")
        );
        boolean sent = TapDetailsAPI.show(player, "TapDetails Demo", demo,
            id -> player.sendMessage("You selected: " + id),
            () -> player.sendMessage("Menu closed — nothing selected."));
        if (!sent) player.sendMessage("TapDetails forms are for Bedrock players; nothing to show on Java.");
        return true;
    }
}
