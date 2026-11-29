package com.winkreyes.excelatlas;

import com.winkreyes.excelatlas.core.ActionBarInfo;
import com.winkreyes.excelatlas.core.MapCompositor;
import com.winkreyes.excelatlas.core.MarkerClamp;
import com.winkreyes.excelatlas.core.TileKey;
import com.winkreyes.excelatlas.core.ZoomLevel;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

/**
 * The render loop (DESIGN.md §2, §11): a few times per second,
 * tunable; render ONLY for holders (pocket mode costs no picture
 * work — a player not holding the Atlas gets nothing); one pending
 * tile build per tick so a new tile never hitches the server;
 * dirty-region discipline — a map is re-sent only when its frame
 * signature changed (tile version, center block, yaw bucket, or
 * marker positions), so a stationary holder costs one send, not a
 * stream. The action-bar info line rides the same tick.
 */
public final class AtlasRenderTask extends BukkitRunnable {

    private final ExcelAtlas plugin;

    public AtlasRenderTask(ExcelAtlas plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        // Start at most one async tile build per tick (budgeted).
        // The build itself never touches the server thread: chunks
        // load through Paper's async loader and sampling runs
        // off-thread on chunk snapshots (TerrainSampler v1). An
        // unready tile is skipped and re-requested by a later
        // refresh — it is never waited on here. (0.1.0 built the
        // tile synchronously on this thread and sync-loaded any
        // unloaded chunk it touched: the Nov 27, 2026 watchdog
        // stalls, plugin audit 2026-11-28 finding 2.)
        TileKey pending = plugin.pollPendingTile();
        if (pending != null) {
            plugin.startTileBuild(pending);
        }

        int holders = 0;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (holdsAtlas(player)) holders++;
        }
        int refreshTicks = plugin.settings().effectiveRefreshTicks(holders);
        long intervalMs = refreshTicks * 50L;
        long now = System.currentTimeMillis();

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!holdsAtlas(player)) continue;
            AtlasPlayerState state = plugin.stateFor(player);
            if (now < state.nextRefreshMs()) continue;
            state.setNextRefreshMs(now + intervalMs);
            refresh(player, state);
        }
    }

    private void refresh(Player player, AtlasPlayerState state) {
        int ladderIndex = ZoomLevel.phase1LadderIndex(state.zoomSlot());
        int bpp = ZoomLevel.blocksPerPixel(ladderIndex);
        int px = player.getLocation().getBlockX();
        int pz = player.getLocation().getBlockZ();
        TileKey key = TileKey.forBlock(player.getWorld().getName(), ladderIndex, px, pz);
        var tile = plugin.tileCache().get(key);
        if (tile == null) {
            plugin.requestTileBuild(key);
        }
        // Ensure the player's MapView matches zoom + world, and the held item points at it.
        MapView view = state.mapView();
        if (view == null || !view.getWorld().equals(player.getWorld())
                || !view.getScale().name().equals(ZoomLevel.scaleName(ladderIndex))) {
            view = plugin.getServer().createMap(player.getWorld());
            view.setScale(MapView.Scale.valueOf(ZoomLevel.scaleName(ladderIndex)));
            view.setCenterX(px);
            view.setCenterZ(pz);
            view.addRenderer(new AtlasRenderer(plugin));
            view.setTrackingPosition(false);
            state.setMapView(view);
            stampHeldItem(player, view.getId());
        }
        view.setCenterX(px);
        view.setCenterZ(pz);

        // Frame signature: re-send only when something actually changed.
        List<MapCompositor.Marker> markers = new ArrayList<>();
        if (state.markersOn()) {
            for (Player other : plugin.getServer().getOnlinePlayers()) {
                if (other.getUniqueId().equals(player.getUniqueId())) continue;
                if (!other.getWorld().equals(player.getWorld())) continue;
                int dx = MarkerClamp.toPixels(other.getLocation().getX() - px, bpp);
                int dz = MarkerClamp.toPixels(other.getLocation().getZ() - pz, bpp);
                markers.add(new MapCompositor.Marker(dx, dz, AtlasRenderer.colorFor(other.getUniqueId())));
            }
        }
        long tileVersion = tile == null ? -1 : tile.version();
        String signature = MapCompositor.signature(tileVersion, px, pz,
                player.getLocation().getYaw(), markers);
        if (!signature.equals(state.lastSignature())) {
            state.setLastSignature(signature);
            player.sendMap(view);
        }

        // Action-bar info line: coords, biome, facing (Phase 1 surface 2).
        String biome = player.getLocation().getBlock().getBiome().name();
        String line = ActionBarInfo.format(px, player.getLocation().getBlockY(), pz,
                biome, player.getLocation().getYaw());
        player.sendActionBar(Component.text(line));
    }

    private boolean holdsAtlas(Player player) {
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off = player.getInventory().getItemInOffHand();
        return AtlasItem.isAtlas(plugin, plugin.atlasRegistryId(), main)
                || AtlasItem.isAtlas(plugin, plugin.atlasRegistryId(), off);
    }

    private void stampHeldItem(Player player, int mapId) {
        for (ItemStack stack : new ItemStack[]{
                player.getInventory().getItemInMainHand(),
                player.getInventory().getItemInOffHand()}) {
            if (!AtlasItem.isAtlas(plugin, plugin.atlasRegistryId(), stack)) continue;
            if (stack.getItemMeta() instanceof MapMeta mapMeta && mapMeta.getMapId() != mapId) {
                mapMeta.setMapId(mapId);
                stack.setItemMeta(mapMeta);
            }
        }
    }
}
