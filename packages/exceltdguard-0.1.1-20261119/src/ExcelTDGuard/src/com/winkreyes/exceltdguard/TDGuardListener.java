package com.winkreyes.exceltdguard;

import com.winkreyes.exceltdguard.core.TDPredicate;
import com.winkreyes.exceltdguard.core.TransitionLogic;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * The world-boundary listener surface (SCOPE.md section 3c).
 * Every TD entry/exit path - /etd hub, /etd join, custody restore,
 * /etd quit, /spawn, admin /tp, match end - is a teleport, so
 * PlayerTeleportEvent at MONITOR sees them all; PlayerChangedWorldEvent
 * is the redundant second trigger the probe confirmed fires at TD
 * crossings (hub and clones are distinct Bukkit worlds). Both feed
 * the same idempotent transition function. Join/respawn handle the
 * disconnect, restart, and death paths. Quit never restores - the
 * snapshot simply persists for the next join or exit crossing.
 * 0.1.1: crossings are classified by kind (OUTSIDE / HUB /
 * SESSION), so a session-clone -&gt; hub teleport (/etd quit,
 * match end) restores food at session end instead of being a
 * TD-&gt;TD no-op, and a hub -&gt; clone teleport snapshots when
 * none is held and starts the entry flight guard.
 */
final class TDGuardListener implements Listener {

    private final ExcelTDGuard plugin;

    TDGuardListener(ExcelTDGuard plugin) {
        this.plugin = plugin;
    }

    private boolean isTD(World w) {
        if (w == null) return false;
        TDPredicate p = plugin.settings().predicate();
        return p.isTD(w.getName(), w.getKey().toString());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        World from = event.getFrom().getWorld();
        World to = event.getTo() == null ? null : event.getTo().getWorld();
        if (from == to) return;
        plugin.onCrossing(event.getPlayer(), from, to);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        plugin.onCrossing(player, event.getFrom(), player.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean inTD = isTD(player.getWorld());
        boolean has = plugin.store().has(player.getUniqueId());
        switch (TransitionLogic.onJoin(inTD, has)) {
            case RESTORE_NOW -> plugin.restore(player);
            case CAPTURE_MID_SESSION -> plugin.capture(player, true);
            case KEEP_PENDING, NOOP -> { /* nothing */ }
        }
        // Reconciliation for a player who joined already inside TD
        // before this plugin enabled is handled by the same capture
        // path above (no snapshot + in TD).
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        // Never restore at quit (SCOPE section 3c): EternalTD's own
        // state is unresolved and the player is gone. The snapshot
        // was saved synchronously when taken; nothing to do.
        if (plugin.settings().debug() && plugin.store().has(event.getPlayer().getUniqueId())) {
            plugin.getLogger().info("ExcelTDGuard: " + event.getPlayer().getName()
                    + " quit with a pending TD snapshot (restores at next join/exit)");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        boolean respawnInTD = event.getRespawnLocation().getWorld() != null
                && isTD(event.getRespawnLocation().getWorld());
        boolean has = plugin.store().has(player.getUniqueId());
        if (TransitionLogic.onRespawn(respawnInTD, has)
                == TransitionLogic.RespawnAction.RESTORE_NOW) {
            // Respawn applies after this event returns; restore one
            // tick later so the food/flight writes land on the
            // respawned player, not the corpse state.
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline() && !isTD(player.getWorld())) plugin.restore(player);
            });
        }
    }
}
