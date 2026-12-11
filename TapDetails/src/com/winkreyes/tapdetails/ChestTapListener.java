package com.winkreyes.tapdetails;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bedrock-only chest-GUI two-tap interception (TapDetails v2).
 *
 * First tap on a non-empty top-inventory slot: the click is CANCELLED
 * (nothing is taken), the item's details are shown to the player in chat
 * (name, amount/type, lore, enchantments), and the slot is armed.
 * Second tap on the same slot with the same item, within the configured
 * timeout: the click passes through untouched — take/select exactly as
 * a normal click would. Any other tap re-arms on the new slot.
 *
 * Java players are never touched (they have hover). Without
 * Geyser/Floodgate the Bedrock check is false for everyone and this
 * listener is inert. Only normal LEFT/RIGHT clicks are intercepted;
 * every other click type passes through and clears the armed state.
 */
public final class ChestTapListener implements Listener {

    private final TapDetailsPlugin plugin;
    private final Map<UUID, ChestTapState> states = new ConcurrentHashMap<>();

    ChestTapListener(TapDetailsPlugin plugin) { this.plugin = plugin; }

    private ChestTapState state(Player p) {
        long timeout = Math.max(1L, plugin.getConfig().getLong("chest.arm-timeout-seconds", 30L)) * 1000L;
        return states.computeIfAbsent(p.getUniqueId(), id -> new ChestTapState(timeout));
    }

    static String itemKey(ItemStack item) {
        ItemMeta meta = item.hasItemMeta() ? item.getItemMeta() : null;
        String name = meta != null && meta.hasDisplayName() ? meta.getDisplayName() : "";
        String lore = meta != null && meta.hasLore() ? String.join("\n", meta.getLore()) : "";
        String ench = meta != null ? meta.getEnchants().toString() : "";
        return item.getType().name() + "|" + name + "|" + lore + "|" + ench;
    }

    static java.util.List<String> detailLines(ItemStack item) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        ItemMeta meta = item.hasItemMeta() ? item.getItemMeta() : null;
        String name = meta != null && meta.hasDisplayName() ? meta.getDisplayName()
            : item.getType().name().toLowerCase().replace('_', ' ');
        lines.add(name + " x" + item.getAmount());
        lines.add("Type: " + item.getType().name());
        if (meta != null && meta.hasLore()) lines.addAll(meta.getLore());
        if (meta != null && meta.hasEnchants()) {
            meta.getEnchants().forEach((e, lvl) ->
                lines.add(e.getKey().toString() + " " + lvl));
        }
        return lines;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();
        if (top == null || !ChestTypes.includes(top.getType().name())) return;
        // Only clicks on the top (chest) inventory itself are intercepted.
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(top)) {
            state(player).clear();
            return;
        }
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) {
            state(player).clear();
            return; // shift/number/double/etc. clicks pass through untouched
        }
        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType().isAir()) { state(player).clear(); return; }
        if (!FormBridge.isBedrockPlayer(player)) return; // Java: never touched

        ChestTapState.Result r = state(player).tap(
            event.getSlot(), itemKey(item), System.currentTimeMillis());
        if (r == ChestTapState.Result.PASS) {
            return; // second tap: let the click do exactly what it normally does
        }
        // First tap: stop everything, show details, hold.
        event.setCancelled(true);
        player.sendMessage("--- Details (tap the same slot again to take) ---");
        for (String line : detailLines(item)) player.sendMessage(line);
        player.sendMessage("--- Tap again to take / select ---");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player p) state(p).clear();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player p) states.remove(p.getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        states.remove(event.getPlayer().getUniqueId());
    }
}
