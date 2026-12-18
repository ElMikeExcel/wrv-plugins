package com.winkreyes.excelatlas;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listeners: block-change invalidation (DESIGN.md §2 — cached tiles
 * rebuild only when blocks inside them change) and the settings-menu
 * clicks (every menu carries a Back button; here Back closes the
 * menu, since the Atlas settings menu is the top level for now).
 */
public final class AtlasListener implements Listener {

    private final ExcelAtlas plugin;

    public AtlasListener(ExcelAtlas plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        plugin.tileCache().invalidateBlock(event.getBlock().getWorld().getName(),
                event.getBlock().getX(), event.getBlock().getZ());
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        plugin.tileCache().invalidateBlock(event.getBlock().getWorld().getName(),
                event.getBlock().getX(), event.getBlock().getZ());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.dropState(event.getPlayer());
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!AtlasSettingsMenu.TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        AtlasPlayerState state = plugin.stateFor(player);
        int slot = event.getRawSlot();
        switch (slot) {
            case 0 -> { // Zoom out
                if (state.zoomSlot() > 0) state.setZoomSlot(state.zoomSlot() - 1);
            }
            case 1 -> { // Zoom in
                if (state.zoomSlot() < 2) state.setZoomSlot(state.zoomSlot() + 1);
            }
            case 2 -> state.setMarkersOn(!state.markersOn()); // Family markers toggle
            case 8 -> player.closeInventory(); // Back
            default -> {
                // Info slot and empty slots: no action.
            }
        }
        if (slot != 8) {
            AtlasSettingsMenu.open(plugin, player);
        }
    }
}
