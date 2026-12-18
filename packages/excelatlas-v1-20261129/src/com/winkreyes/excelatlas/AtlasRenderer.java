package com.winkreyes.excelatlas;

import com.winkreyes.excelatlas.core.MapCompositor;
import com.winkreyes.excelatlas.core.MarkerClamp;
import com.winkreyes.excelatlas.core.TileKey;
import com.winkreyes.excelatlas.core.ZoomLevel;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapPalette;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The map renderer (DESIGN.md §2–3): a contextual MapRenderer that
 * draws the holder's frame — shared tile-cached terrain, family
 * markers edge-clamped, the holder's arrow at center, north-up.
 * Rendering only happens when the render task sends the map (see
 * AtlasRenderTask's signature gate), and only for holders.
 */
public final class AtlasRenderer extends MapRenderer {

    /** Stable per-player marker colours (family members each get their own). */
    static final int[] MARKER_COLORS = {
            0xE53935, 0x1E88E5, 0x43A047, 0xFB8C00,
            0x8E24AA, 0x00ACC1, 0xFDD835, 0xEC407A,
    };

    private final ExcelAtlas plugin;

    public AtlasRenderer(ExcelAtlas plugin) {
        super(true); // contextual: render per player, not once globally
        this.plugin = plugin;
    }

    @Override
    public void render(MapView map, MapCanvas canvas, Player player) {
        AtlasPlayerState state = plugin.stateFor(player);
        int ladderIndex = ZoomLevel.phase1LadderIndex(state.zoomSlot());
        int bpp = ZoomLevel.blocksPerPixel(ladderIndex);
        int px = player.getLocation().getBlockX();
        int pz = player.getLocation().getBlockZ();
        TileKey key = TileKey.forBlock(player.getWorld().getName(), ladderIndex, px, pz);
        var tile = plugin.tileCache().get(key);
        if (tile == null) {
            plugin.requestTileBuild(key);
            // Placeholder until the tile builds (one tick later): flat mid-grey.
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    canvas.setPixel(x, y, MapPalette.matchColor(0x80, 0x80, 0x80));
                }
            }
            return;
        }
        List<MapCompositor.Marker> markers = new ArrayList<>();
        if (state.markersOn()) {
            for (Player other : plugin.getServer().getOnlinePlayers()) {
                if (other.getUniqueId().equals(player.getUniqueId())) continue;
                if (!other.getWorld().equals(player.getWorld())) continue;
                int dx = MarkerClamp.toPixels(other.getLocation().getX() - px, bpp);
                int dz = MarkerClamp.toPixels(other.getLocation().getZ() - pz, bpp);
                markers.add(new MapCompositor.Marker(dx, dz, colorFor(other.getUniqueId())));
            }
        }
        int[] frame = MapCompositor.compose(tile.pixels(), player.getLocation().getYaw(), markers);
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                int rgb = frame[y * 128 + x];
                canvas.setPixel(x, y, MapPalette.matchColor((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF));
            }
        }
    }

    static int colorFor(UUID uuid) {
        int idx = Math.floorMod(uuid.hashCode(), MARKER_COLORS.length);
        return MARKER_COLORS[idx];
    }
}
