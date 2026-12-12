package com.excelmc.iriswitness;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Maps real Bukkit/Paper events to the probe witness vocabulary. MONITOR
 *  priority, observe-only: the witness never cancels or modifies anything. */
public final class WitnessListener implements Listener {
    private final IrisWitness plugin;
    private final Map<UUID, Location> lastLoggedPos = new HashMap<>();
    private final Map<UUID, Boolean> swimming = new HashMap<>();
    private final Map<UUID, Boolean> climbing = new HashMap<>();

    WitnessListener(IrisWitness plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        plugin.log("JOIN", e.getPlayer().getName(), "world=" + e.getPlayer().getWorld().getName());
        lastLoggedPos.put(e.getPlayer().getUniqueId(), e.getPlayer().getLocation().clone());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { plugin.log("QUIT", e.getPlayer().getName(), ""); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onResourcePack(PlayerResourcePackStatusEvent e) {
        plugin.log("RESOURCE_PACK", e.getPlayer().getName(), "status=" + e.getStatus());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        Location to = e.getTo(); if (to == null) return;
        Location last = lastLoggedPos.get(p.getUniqueId());
        if (last != null && last.getWorld() == to.getWorld() && last.distance(to) >= 2.0) {
            plugin.log("MOVE_DISTANCE", p.getName(), "dist=" + IrisWitness.fmt(last.distance(to)));
            lastLoggedPos.put(p.getUniqueId(), to.clone());
        }
        boolean inWater = p.isInWater();
        if (inWater && !swimming.getOrDefault(p.getUniqueId(), false)) {
            plugin.log("SWIM", p.getName(), "");
        }
        swimming.put(p.getUniqueId(), inWater);
        boolean onClimb = to.getBlock().getType().name().contains("LADDER")
                || to.getBlock().getType().name().contains("VINE")
                || to.getBlock().getType().name().contains("SCAFFOLDING");
        if (onClimb && !climbing.getOrDefault(p.getUniqueId(), false)) {
            plugin.log("CLIMB", p.getName(), "block=" + to.getBlock().getType());
        }
        climbing.put(p.getUniqueId(), onClimb);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJump(PlayerJumpEvent e) {
        // Paper's dedicated jump event (fires once per real jump, incl. the
        // 1-block ledge step MV4 probes). Added Dec 11, 2026 (G7 attempt 3):
        // MV4's expected JUMP event had no emitter in attempts 1-2.
        plugin.log("JUMP", e.getPlayer().getName(), "");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSneak(PlayerToggleSneakEvent e) {
        plugin.log(e.isSneaking() ? "SNEAK_ON" : "SNEAK_OFF", e.getPlayer().getName(), "");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSprint(PlayerToggleSprintEvent e) {
        plugin.log(e.isSprinting() ? "SPRINT_ON" : "SPRINT_OFF", e.getPlayer().getName(), "");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent e) {
        String detail = "action=" + e.getAction();
        if (e.getClickedBlock() != null) detail += " block=" + e.getClickedBlock().getType();
        if (e.getClickedBlock() != null) {
            plugin.log("INTERACT_BLOCK", e.getPlayer().getName(), detail);
        } else {
            plugin.log("INTERACT_AIR", e.getPlayer().getName(), detail);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        plugin.log("INTERACT_ENTITY", e.getPlayer().getName(),
                "entity=" + e.getRightClicked().getType() + " hand=" + e.getHand());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInvClick(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player) {
            plugin.log("INVENTORY_CLICK", e.getWhoClicked().getName(),
                    "slot=" + e.getSlot() + " raw_slot=" + e.getRawSlot()
                    + " click=" + e.getClick() + " action=" + e.getAction());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInvDrag(InventoryDragEvent e) {
        if (e.getWhoClicked() instanceof Player) {
            plugin.log("INVENTORY_DRAG", e.getWhoClicked().getName(), "slots=" + e.getInventorySlots());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInvOpen(InventoryOpenEvent e) {
        plugin.log("OPEN_INVENTORY", e.getPlayer().getName(),
                "title=" + e.getView().getTitle() + " type=" + e.getInventory().getType());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInvClose(InventoryCloseEvent e) {
        plugin.log("CLOSE_INVENTORY", e.getPlayer().getName(),
                "type=" + e.getInventory().getType()
                + " cursor=" + (e.getPlayer().getItemOnCursor() == null ? "empty" : e.getPlayer().getItemOnCursor().getType().toString()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamageByEntity(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player) {
            Player p = (Player) e.getDamager();
            boolean crit = p.getFallDistance() > 0 && !p.isOnGround();
            plugin.log("DAMAGE", p.getName(), "target=" + e.getEntity().getType()
                    + " amount=" + IrisWitness.fmt(e.getFinalDamage())
                    + " attack_cooldown=" + IrisWitness.fmt(p.getAttackCooldown())
                    + " crit=" + crit + " cause=" + e.getCause());
        } else if (e.getDamager() instanceof Projectile) {
            // Ranged hits: the damager is the projectile, not the player.
            // Attribute the hit to the player who shot it (FO-DROP-1797028168654).
            Projectile proj = (Projectile) e.getDamager();
            if (proj.getShooter() instanceof Player) {
                Player p = (Player) proj.getShooter();
                plugin.log("DAMAGE", p.getName(), "target=" + e.getEntity().getType()
                        + " amount=" + IrisWitness.fmt(e.getFinalDamage())
                        + " via=projectile projectile=" + proj.getType()
                        + " cause=" + e.getCause());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            plugin.log("DAMAGE_TAKEN", p.getName(), "amount=" + IrisWitness.fmt(e.getFinalDamage())
                    + " cause=" + e.getCause());
            if (p.isBlocking()) {
                plugin.log("BLOCKED_DAMAGE", p.getName(), "amount=" + IrisWitness.fmt(e.getFinalDamage()));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onShoot(EntityShootBowEvent e) {
        if (e.getEntity() instanceof Player) {
            plugin.log("SHOOT_BOW", e.getEntity().getName(), "force=" + IrisWitness.fmt(e.getForce())
                    + " bow=" + (e.getBow() == null ? "none" : e.getBow().getType().toString()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConsume(PlayerItemConsumeEvent e) {
        plugin.log("CONSUME", e.getPlayer().getName(), "item=" + e.getItem().getType());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player) {
            plugin.log("PICKUP", e.getEntity().getName(), "item=" + e.getItem().getItemStack().getType()
                    + " count=" + e.getItem().getItemStack().getAmount());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrop(PlayerDropItemEvent e) {
        plugin.log("DROP", e.getPlayer().getName(), "item=" + e.getItemDrop().getItemStack().getType());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        plugin.log("SWAP_HANDS", e.getPlayer().getName(), "");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onHeldChange(PlayerItemHeldEvent e) {
        plugin.log("HELD_CHANGE", e.getPlayer().getName(),
                "from=" + e.getPreviousSlot() + " to=" + e.getNewSlot());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        plugin.log("DEATH", e.getEntity().getName(), "cause=" +
                (e.getEntity().getLastDamageCause() == null ? "unknown" : e.getEntity().getLastDamageCause().getCause().toString()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        plugin.log("RESPAWN", e.getPlayer().getName(), "world=" + e.getRespawnLocation().getWorld().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent e) {
        plugin.log("WORLD_CHANGE", e.getPlayer().getName(),
                "from=" + e.getFrom().getName() + " to=" + e.getPlayer().getWorld().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChat(AsyncPlayerChatEvent e) {
        plugin.log("CHAT", e.getPlayer().getName(), "sender=player");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        plugin.log("COMMAND", e.getPlayer().getName(), "sender=player cmd=" +
                e.getMessage().split(" ")[0]);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(BlockBreakEvent e) {
        plugin.log("BLOCK_BREAK", e.getPlayer().getName(), "block=" + e.getBlock().getType());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlace(BlockPlaceEvent e) {
        plugin.log("BLOCK_CHANGE", e.getPlayer().getName(), "block=" + e.getBlock().getType()
                + " face=" + e.getBlockAgainst().getType());
    }

    /** True when using {@code tool} on {@code block} can transform the block
     *  in place (hoe tilling, shovel pathing, axe stripping) rather than
     *  placing a new block. Bukkit has no generic block-transform event and
     *  these actions never fire BlockPlaceEvent, so BLOCK_CHANGE for them
     *  must be detected by comparing the block before/after the use
     *  (FO-DROP-1797028168654; audit FO-DROP-1797021398858, probe US3). */
    private static boolean isTransformUse(Material tool, Material block) {
        String t = tool.name();
        String b = block.name();
        if (t.endsWith("_HOE")) {
            return block == Material.DIRT || block == Material.GRASS_BLOCK
                    || block == Material.COARSE_DIRT || block == Material.ROOTED_DIRT
                    || block == Material.DIRT_PATH;
        }
        if (t.endsWith("_SHOVEL")) {
            return block == Material.GRASS_BLOCK || block == Material.DIRT
                    || block == Material.COARSE_DIRT || block == Material.ROOTED_DIRT
                    || block == Material.GRAVEL || block == Material.SAND;
        }
        if (t.endsWith("_AXE")) {
            return b.endsWith("_LOG") || b.endsWith("_WOOD") || b.endsWith("_STEM")
                    || b.endsWith("_HYPHAE") || block == Material.BAMBOO_BLOCK;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTransformUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block clicked = e.getClickedBlock();
        if (clicked == null || e.getItem() == null) return;
        Material tool = e.getItem().getType();
        Material before = clicked.getType();
        if (!isTransformUse(tool, before)) return;
        // Capture the pre-use state now (MONITOR: the transform is already
        // applied or queued); re-read the same block one tick later and emit
        // BLOCK_CHANGE only if its type actually changed — no false lines
        // for failed uses (e.g. hoeing with air above the block denied).
        final Location loc = clicked.getLocation().clone();
        final String playerName = e.getPlayer().getName();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Material after = loc.getBlock().getType();
            if (after != before) {
                plugin.log("BLOCK_CHANGE", playerName, "block=" + after
                        + " from=" + before + " via=transform item=" + tool);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleEnter(VehicleEnterEvent e) {
        if (e.getEntered() instanceof Player) {
            plugin.log("VEHICLE_ENTER", e.getEntered().getName(), "vehicle=" + e.getVehicle().getType());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleExit(VehicleExitEvent e) {
        if (e.getExited() instanceof Player) {
            plugin.log("VEHICLE_EXIT", e.getExited().getName(), "vehicle=" + e.getVehicle().getType());
        }
    }
}
