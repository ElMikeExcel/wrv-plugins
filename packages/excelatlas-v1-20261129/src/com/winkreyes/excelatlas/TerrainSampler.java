package com.winkreyes.excelatlas;

import com.winkreyes.excelatlas.core.TerrainShading;
import com.winkreyes.excelatlas.core.TileKey;
import com.winkreyes.excelatlas.core.ZoomLevel;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Terrain sampling (DESIGN.md §2): renders one 128x128 tile at a
 * zoom. For each pixel: the top block at the sampled column gives
 * the base colour; height relief against the northern neighbour
 * shades land; water columns shade by depth to the floor. Water
 * is detected from the top block; depth is counted downward
 * (capped at 12) and the floor material colours the water.
 *
 * ASYNC since v1. The 0.1.0 sampler read the live world on the
 * main thread (World.getHighestBlockYAt / getBlockAt per pixel);
 * for a tile reaching into unloaded chunks those calls fall into
 * ServerChunkCache.syncLoad and stall the server thread — the
 * Nov 27, 2026 Paper Watchdog dumps (two 10-second stalls,
 * TerrainSampler.samplePixel -> CraftWorld.getHighestBlockYAt ->
 * syncLoad, waiting on overworld chunks (4,29) and (67,24)) are
 * the evidence (plugin audit 2026-11-28, finding 2).
 *
 * The v1 flow never blocks and never reads a live block:
 *  1. Every chunk a tile touches — plus the chunks under the
 *     northern neighbour row the relief shading reads — is
 *     requested through Paper's async chunk loader
 *     (World.getChunkAtAsync), which loads off the main thread.
 *  2. Each delivered chunk is frozen into an immutable
 *     ChunkSnapshot, wrapped as a ChunkView.
 *  3. The 128x128 sampling then runs off the main thread against
 *     those snapshots only (CompletableFuture.thenApplyAsync).
 * If any chunk does not come back (load failed), the build
 * completes with null — "not ready" — and the caller leaves the
 * tile uncached; the next refresh re-requests it. The sampling
 * math itself (base colours, relief, water depth) is unchanged
 * from 0.1.0, so a ready tile renders pixel-identical output.
 */
public final class TerrainSampler {

    public static final int WATER_DEPTH_CAP = 12;

    private TerrainSampler() {}

    /** Pack a chunk coordinate pair into one map key. */
    public static long chunkPack(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /**
     * Chunk coordinates a tile build needs: every chunk under the
     * tile's square, PLUS the chunks under the northern neighbour
     * row (blockZ - bpp for the tile's first pixel row), which the
     * relief shading reads.
     */
    public static List<int[]> chunksForTile(TileKey key) {
        int bpp = ZoomLevel.blocksPerPixel(key.ladderIndex());
        int across = ZoomLevel.blocksAcross(key.ladderIndex());
        int minChunkX = Math.floorDiv(key.tileX(), 16);
        int maxChunkX = Math.floorDiv(key.tileX() + across - 1, 16);
        int minChunkZ = Math.floorDiv(key.tileZ() - bpp, 16);
        int maxChunkZ = Math.floorDiv(key.tileZ() + across - 1, 16);
        List<int[]> chunks = new ArrayList<>();
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                chunks.add(new int[]{cx, cz});
            }
        }
        return chunks;
    }

    /**
     * Async tile build: request every needed chunk through Paper's
     * async loader, snapshot each delivered chunk, then sample
     * off-thread from the snapshots. Completes with the 128x128
     * pixel array, or with null when a chunk is not ready — the
     * render pass for that tile is skipped, never waited on. A
     * failed chunk load completes the future exceptionally, which
     * the caller treats the same as not-ready.
     */
    public static CompletableFuture<int[]> buildTileAsync(World world, TileKey key) {
        List<int[]> coords = chunksForTile(key);
        List<CompletableFuture<ChunkSnapshot>> waiting = new ArrayList<>(coords.size());
        for (int[] c : coords) {
            waiting.add(world.getChunkAtAsync(c[0], c[1], true)
                    .thenApply(chunk -> chunk == null ? null
                            : chunk.getChunkSnapshot(true, false, false)));
        }
        int minHeight = world.getMinHeight();
        int maxHeight = world.getMaxHeight();
        return CompletableFuture.allOf(waiting.toArray(new CompletableFuture<?>[0]))
                .thenApplyAsync(ignored -> {
                    Map<Long, ChunkView> views = new HashMap<>();
                    for (int i = 0; i < coords.size(); i++) {
                        ChunkSnapshot snap = waiting.get(i).getNow(null);
                        if (snap == null) return null; // a chunk is not ready: skip this tile pass
                        views.put(chunkPack(coords.get(i)[0], coords.get(i)[1]),
                                new ChunkView.SnapshotChunkView(snap));
                    }
                    return buildTile(views, key, minHeight, maxHeight);
                });
    }

    /**
     * Sample a tile from chunk views. Returns the 128x128 pixel
     * array, or null when any needed chunk view is missing (tile
     * not ready). Pure data work — safe on any thread.
     */
    public static int[] buildTile(Map<Long, ChunkView> views, TileKey key, int minHeight, int maxHeight) {
        for (int[] c : chunksForTile(key)) {
            if (!views.containsKey(chunkPack(c[0], c[1]))) return null;
        }
        int bpp = ZoomLevel.blocksPerPixel(key.ladderIndex());
        int[] pixels = new int[128 * 128];
        for (int pz = 0; pz < 128; pz++) {
            for (int px = 0; px < 128; px++) {
                int blockX = key.tileX() + px * bpp;
                int blockZ = key.tileZ() + pz * bpp;
                pixels[pz * 128 + px] = samplePixel(views, blockX, blockZ, bpp, minHeight, maxHeight);
            }
        }
        return pixels;
    }

    static int samplePixel(Map<Long, ChunkView> views, int blockX, int blockZ, int bpp,
                           int minHeight, int maxHeight) {
        int height = highestY(views, blockX, blockZ);
        Material type = typeAt(views, blockX, height, blockZ, minHeight, maxHeight);
        if (type == Material.WATER) {
            int depth = 0;
            Material floor = Material.DIRT;
            for (int d = 1; d <= WATER_DEPTH_CAP; d++) {
                Material below = typeAt(views, blockX, height - d, blockZ, minHeight, maxHeight);
                if (below == Material.WATER) {
                    depth++;
                } else {
                    floor = below;
                    break;
                }
            }
            int floorRgb = baseColor(floor);
            // Shallow water shows the floor; deep water goes blue.
            int waterRgb = blend(floorRgb, 0x3F76E4, Math.min(1.0, 0.35 + 0.08 * depth));
            return TerrainShading.shadeWater(waterRgb, depth);
        }
        int northHeight = highestY(views, blockX, blockZ - bpp);
        return TerrainShading.shadeLand(baseColor(type), height, northHeight);
    }

    private static ChunkView viewFor(Map<Long, ChunkView> views, int blockX, int blockZ) {
        ChunkView view = views.get(chunkPack(Math.floorDiv(blockX, 16), Math.floorDiv(blockZ, 16)));
        if (view == null) {
            throw new IllegalStateException("no chunk view for block " + blockX + "," + blockZ);
        }
        return view;
    }

    private static int highestY(Map<Long, ChunkView> views, int blockX, int blockZ) {
        return viewFor(views, blockX, blockZ)
                .highestBlockYAt(Math.floorMod(blockX, 16), Math.floorMod(blockZ, 16));
    }

    private static Material typeAt(Map<Long, ChunkView> views, int blockX, int y, int blockZ,
                                   int minHeight, int maxHeight) {
        // Outside the build height the live world reads as air (NMS
        // default state); the snapshot API would throw instead, so
        // clamp here to keep the sampled output identical.
        if (y < minHeight || y >= maxHeight) return Material.AIR;
        return viewFor(views, blockX, blockZ)
                .blockTypeAt(Math.floorMod(blockX, 16), y, Math.floorMod(blockZ, 16));
    }

    /** Blend two RGB colours: 0.0 = all a, 1.0 = all b. */
    static int blend(int a, int b, double bWeight) {
        int r = (int) Math.round(((a >> 16) & 0xFF) * (1 - bWeight) + ((b >> 16) & 0xFF) * bWeight);
        int g = (int) Math.round(((a >> 8) & 0xFF) * (1 - bWeight) + ((b >> 8) & 0xFF) * bWeight);
        int bl = (int) Math.round((a & 0xFF) * (1 - bWeight) + (b & 0xFF) * bWeight);
        return (r << 16) | (g << 8) | bl;
    }

    /** Vanilla-map-style base colour for a material, by name family. */
    public static int baseColor(Material type) {
        String name = type.name();
        switch (type) {
            case GRASS_BLOCK: return 0x7FB238;
            case DIRT: case DIRT_PATH: case COARSE_DIRT: case ROOTED_DIRT: return 0x79553A;
            case PODZOL: case MYCELIUM: return 0x6B4A2A;
            case STONE: case ANDESITE: case DIORITE: case GRANITE: return 0x7D7D7D;
            case COBBLESTONE: case MOSSY_COBBLESTONE: return 0x6E6E6E;
            case SAND: case RED_SAND: return 0xDBD3A0;
            case GRAVEL: return 0x8A8A8A;
            case CLAY: return 0x9CA4AE;
            case SNOW_BLOCK: case SNOW: case POWDER_SNOW: return 0xF0F0F0;
            case ICE: case PACKED_ICE: case BLUE_ICE: case FROSTED_ICE: return 0xA0D8EF;
            case WATER: return 0x3F76E4;
            case LAVA: return 0xE65A00;
            case OBSIDIAN: case CRYING_OBSIDIAN: return 0x1A0F2E;
            case BEDROCK: return 0x555555;
            case NETHERRACK: return 0x6E3B3B;
            case SOUL_SAND: case SOUL_SOIL: return 0x5A4030;
            case OAK_LEAVES: case BIRCH_LEAVES: case SPRUCE_LEAVES: case JUNGLE_LEAVES:
            case ACACIA_LEAVES: case DARK_OAK_LEAVES: case MANGROVE_LEAVES:
            case CHERRY_LEAVES: case AZALEA_LEAVES: return 0x2D6E2F;
            default:
                break;
        }
        if (name.contains("LEAVES")) return 0x2D6E2F;
        if (name.contains("LOG") || name.contains("STEM")) return 0x6B5230;
        if (name.contains("PLANKS") || name.contains("WOOD")) return 0x9C7F4F;
        if (name.contains("WOOL")) return 0xE0E0E0;
        if (name.contains("CONCRETE")) return 0x8A8A8A;
        if (name.contains("STONE") || name.contains("BRICK") || name.contains("DEEPSLATE")) return 0x7D7D7D;
        if (name.contains("SAND")) return 0xDBD3A0;
        if (name.contains("SNOW")) return 0xF0F0F0;
        if (name.contains("ICE")) return 0xA0D8EF;
        if (name.contains("GRASS") || name.contains("FERN") || name.contains("FLOWER")
                || name.contains("SAPLING") || name.contains("BUSH")) return 0x5E9E34;
        if (name.contains("GLASS")) return 0xBFE8F0;
        return 0x808080;
    }
}
