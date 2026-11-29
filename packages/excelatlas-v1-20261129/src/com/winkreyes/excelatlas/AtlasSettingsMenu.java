package com.winkreyes.excelatlas;

import com.winkreyes.excelatlas.core.ZoomLevel;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * The Atlas settings menu (DESIGN.md §12 Phase 1): one inventory menu
 * for Java and Bedrock alike — Geyser renders Java inventory GUIs as
 * Bedrock forms, so this single menu is the parity surface for both
 * platforms. Every menu carries a Back button (slot 8 closes the menu;
 * this is the top-level menu, so Back exits to the game).
 */
public final class AtlasSettingsMenu {

    public static final String TITLE = "ExcelAtlas Settings";

    private AtlasSettingsMenu() {}

    public static void open(ExcelAtlas plugin, Player player) {
        AtlasPlayerState state = plugin.stateFor(player);
        Inventory menu = Bukkit.createInventory(null, 9, TITLE);

        int ladderIndex = ZoomLevel.phase1LadderIndex(state.zoomSlot());
        int across = ZoomLevel.blocksAcross(ladderIndex);
        menu.setItem(0, named(Material.ARROW, "§eZoom out",
                List.of("§7Wider view — currently " + across + " blocks across.")));
        menu.setItem(1, named(Material.ARROW, "§eZoom in",
                List.of("§7Closer view — currently " + across + " blocks across.")));
        menu.setItem(2, named(state.markersOn() ? Material.ENDER_EYE : Material.ENDER_PEARL,
                "§eFamily markers: " + (state.markersOn() ? "§aON" : "§cOFF"),
                List.of("§7Show family members on your map.")));
        menu.setItem(4, named(Material.FILLED_MAP, "§6Atlas — " + across + " blocks",
                List.of("§7Zoom " + (state.zoomSlot() + 1) + " of 3 (128 / 512 / 2048).",
                        "§7North-up. Your arrow turns; the world doesn't.")));
        menu.setItem(8, named(Material.BARRIER, "§cBack",
                List.of("§7Close the settings menu.")));
        player.openInventory(menu);
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
