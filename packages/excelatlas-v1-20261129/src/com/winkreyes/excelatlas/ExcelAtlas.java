package com.winkreyes.excelatlas;

import com.winkreyes.excelatlas.core.AtlasSettings;
import com.winkreyes.excelatlas.core.TileCache;
import com.winkreyes.excelatlas.core.TileKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ExcelAtlas v1 — Phase 1 core minimap (DESIGN.md §12).
 * (First release under the plain v-number rule, D247; the build
 * before this one was 0.1.0. v1's change: tile builds are async —
 * see TerrainSampler.)
 * Our own map plugin on the vanilla map item: tile-cached terrain
 * with height-relief + water-depth shading, per-player compositing,
 * 3 zooms (128 / 512 / 2048 blocks), player arrow north-up, family
 * markers with edge clamping, tunable refresh, action-bar info line.
 * Java + Bedrock parity: the map item is the same surface on both,
 * and the settings menu is one inventory GUI (Geyser renders it as
 * a Bedrock form). Phase 2 (radar, waypoints) and Phase 3 (cave
 * mode, rotation, fog-of-war Atlas) are NOT in this build.
 */
public final class ExcelAtlas extends JavaPlugin {

    private TileCache tileCache;
    private AtlasSettings settings;
    private int atlasRegistryId = -1;
    private final Map<UUID, AtlasPlayerState> states = new HashMap<>();
    private final Queue<TileKey> pendingTiles = new ArrayDeque<>();
    /** Tiles with an async build in flight (v1); completions land off-thread. */
    private final Set<TileKey> inFlightTiles = ConcurrentHashMap.newKeySet();
    private AtlasRenderTask renderTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        int refreshTicks = getConfig().getInt("refresh-ticks", AtlasSettings.DEFAULT_REFRESH_TICKS);
        boolean markersOn = getConfig().getBoolean("markers-default-on", true);
        int defaultZoom = getConfig().getInt("default-zoom-slot", 1);
        int cacheCap = getConfig().getInt("tile-cache-cap", TileCache.DEFAULT_CAP_TILES);
        try {
            settings = new AtlasSettings(refreshTicks, markersOn, defaultZoom);
        } catch (IllegalArgumentException e) {
            getLogger().warning("ExcelAtlas: bad config (" + e.getMessage() + ") — using defaults.");
            settings = AtlasSettings.defaults();
            refreshTicks = settings.refreshTicks();
            defaultZoom = settings.defaultZoomSlot();
        }
        tileCache = new TileCache(cacheCap);

        // Atlas item: register in the ExcelItems registry (design law).
        atlasRegistryId = AtlasItem.register(this);

        getServer().getPluginManager().registerEvents(new AtlasListener(this), this);
        var cmd = getCommand("atlas");
        if (cmd != null) {
            cmd.setExecutor(new AtlasCommands(this));
        } else {
            getLogger().warning("ExcelAtlas: /atlas command missing from plugin.yml — commands unavailable.");
        }

        renderTask = new AtlasRenderTask(this);
        renderTask.runTaskTimer(this, 20L, 2L);
        getLogger().info("ExcelAtlas " + BuildInfo.VERSION + " ready — build " + BuildInfo.BUILD_ID
                + "; refresh " + refreshTicks + " ticks; zooms 128/512/2048 blocks; "
                + "registry id " + atlasRegistryId + "; tile cache cap " + cacheCap + ".");
    }

    @Override
    public void onDisable() {
        if (renderTask != null) renderTask.cancel();
        getLogger().info("ExcelAtlas " + BuildInfo.VERSION + " disabled.");
    }

    public TileCache tileCache() {
        return tileCache;
    }

    public AtlasSettings settings() {
        return settings;
    }

    public int atlasRegistryId() {
        return atlasRegistryId;
    }

    public AtlasPlayerState stateFor(Player player) {
        return states.computeIfAbsent(player.getUniqueId(),
                k -> new AtlasPlayerState(settings.defaultZoomSlot(), settings.markersDefaultOn()));
    }

    public void dropState(Player player) {
        states.remove(player.getUniqueId());
    }

    /** Queue a tile for the budgeted build (at most one start per tick). */
    public void requestTileBuild(TileKey key) {
        if (tileCache.contains(key)) return;
        if (inFlightTiles.contains(key)) return;
        if (pendingTiles.contains(key)) return;
        pendingTiles.add(key);
    }

    public TileKey pollPendingTile() {
        return pendingTiles.poll();
    }

    /**
     * Start an async build for a queued tile (v1). The chunks load
     * through Paper's async loader and the sampling runs off the
     * main thread on immutable chunk snapshots (TerrainSampler),
     * so the server thread never waits on a chunk load. A tile
     * whose chunks are not ready completes with null and stays
     * uncached — the next refresh re-requests it; a failed build
     * logs once and is likewise retried on the next request.
     */
    public void startTileBuild(TileKey key) {
        World world = worldFor(key);
        if (world == null) return;
        if (!inFlightTiles.add(key)) return;
        TerrainSampler.buildTileAsync(world, key).whenComplete((pixels, error) -> {
            inFlightTiles.remove(key);
            if (error != null) {
                getLogger().warning("ExcelAtlas: async tile build failed for " + key
                        + " (" + error.getMessage() + ") — tile skipped, will retry on next request.");
                return;
            }
            if (pixels != null) {
                tileCache.put(key, pixels);
            }
        });
    }

    public World worldFor(TileKey key) {
        return getServer().getWorld(key.world());
    }
}
