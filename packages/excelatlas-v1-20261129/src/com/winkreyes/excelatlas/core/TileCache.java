package com.winkreyes.excelatlas.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tile cache (DESIGN.md §2): terrain is rendered once per tile per zoom
 * and invalidated on block change, never on a timer. Tiles are
 * 128x128 RGB pixel arrays (one int per pixel, 0xRRGGBB). LRU with a
 * cap so the cache cannot grow without bound; every tile carries a
 * monotonically increasing version so renderers can tell a stale
 * frame from a fresh one (dirty-region discipline). Pure JVM.
 */
public final class TileCache {

    public static final int DEFAULT_CAP_TILES = 512;
    public static final int PIXELS_PER_TILE = 128 * 128;

    private final int cap;
    private final LinkedHashMap<TileKey, Tile> tiles;
    private long versionCounter = 0;

    public TileCache() {
        this(DEFAULT_CAP_TILES);
    }

    public TileCache(int cap) {
        if (cap < 1) throw new IllegalArgumentException("cap must be >= 1: " + cap);
        this.cap = cap;
        this.tiles = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<TileKey, Tile> eldest) {
                return size() > TileCache.this.cap;
            }
        };
    }

    /** One cached tile: its pixels plus the version they were rendered at. */
    public record Tile(int[] pixels, long version) {
        public Tile {
            if (pixels == null || pixels.length != PIXELS_PER_TILE) {
                throw new IllegalArgumentException("tile pixels must be 128x128");
            }
        }
    }

    public synchronized Tile get(TileKey key) {
        return tiles.get(key);
    }

    public synchronized boolean contains(TileKey key) {
        return tiles.containsKey(key);
    }

    /** Store (or replace) a tile; returns its new version. */
    public synchronized long put(TileKey key, int[] pixels) {
        long version = ++versionCounter;
        tiles.put(key, new Tile(pixels.clone(), version));
        return version;
    }

    /** Invalidate every cached tile (any zoom) containing this block. Returns tiles dropped. */
    public synchronized int invalidateBlock(String world, int blockX, int blockZ) {
        int dropped = 0;
        var it = tiles.keySet().iterator();
        while (it.hasNext()) {
            TileKey key = it.next();
            if (!key.world().equals(world)) continue;
            int across = ZoomLevel.blocksAcross(key.ladderIndex());
            if (blockX >= key.tileX() && blockX < key.tileX() + across
                    && blockZ >= key.tileZ() && blockZ < key.tileZ() + across) {
                it.remove();
                dropped++;
            }
        }
        return dropped;
    }

    public synchronized int size() {
        return tiles.size();
    }

    public int cap() {
        return cap;
    }
}
