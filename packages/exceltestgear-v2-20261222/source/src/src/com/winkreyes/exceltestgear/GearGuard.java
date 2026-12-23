package com.winkreyes.exceltestgear;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** The lock: a non-tester can never hold, pick up, wear, or fight with a
 *  tagged TEST GEAR item, and a tester wearing tagged armor takes only the
 *  configured fraction of incoming damage. */
public final class GearGuard implements Listener {
    private final ExcelTestGear plugin;
    private final GearFactory factory;

    public GearGuard(ExcelTestGear plugin, GearFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    /** Remove every tagged item from a non-tester's inventory/armor/offhand.
     *  Returns how many stacks were removed. */
    public int sweep(Player player) {
        if (plugin.isTester(player)) return 0;
        PlayerInventory inv = player.getInventory();
        int removed = 0;
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (factory.isTestGear(contents[i])) {
                inv.setItem(i, null);
                removed++;
            }
        }
        if (removed > 0) {
            player.sendMessage("[TEST GEAR] That gear is locked to tester accounts and was removed.");
            plugin.getLogger().warning("Removed " + removed + " TEST GEAR stack(s) from non-tester " + player.getName());
        }
        return removed;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) { sweep(event.getPlayer()); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (factory.isTestGear(event.getItem().getItemStack()) && !plugin.isTester(player)) {
            event.setCancelled(true);
            event.getItem().remove();
            player.sendMessage("[TEST GEAR] That gear is locked to tester accounts.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (plugin.isTester(player)) return;
        if (factory.isTestGear(event.getCurrentItem()) || factory.isTestGear(event.getCursor())) {
            event.setCancelled(true);
            sweep(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!plugin.isTester(player) && factory.isTestGear(event.getOldCursor())) {
            event.setCancelled(true);
            sweep(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        // Testers may drop gear for staging; the pickup lock + sweep keep it out of other hands.
        if (!plugin.isTester(event.getPlayer())) sweep(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (factory.isTestGear(hand) && !"sword".equals(factory.kindOf(hand)) && !plugin.isTester(player)) {
            event.setCancelled(true);
            sweep(player);
            return;
        }
        if ("sword".equals(factory.kindOf(hand)) && !plugin.isTester(player)) {
            event.setCancelled(true);
            sweep(player);
        }
    }

    /** The bow's twin of the sword branch in onAttack: an arrow hit reaches
     *  onAttack with the arrow (not the player) as damager, so a non-tester
     *  is stopped at the shot instead. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if ("bow".equals(factory.kindOf(event.getBow())) && !plugin.isTester(player)) {
            event.setCancelled(true);
            sweep(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.isTester(player)) return;
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (factory.isTestGear(piece)) {
                event.setDamage(event.getDamage() * plugin.armorDamageMultiplier());
                return;
            }
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (factory.isTestGear(off)) event.setDamage(event.getDamage() * plugin.armorDamageMultiplier());
    }
}
