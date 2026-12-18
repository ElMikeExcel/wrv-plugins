package com.winkreyes.excelatlas.core;

import java.util.Objects;

/** One cached terrain tile: one world, one zoom, one tile origin. Pure JVM. */
public record TileKey(String world, int ladderIndex, int tileX, int tileZ) {
    public TileKey {
        Objects.requireNonNull(world, "world required");
        if (ladderIndex < 0 || ladderIndex >= ZoomLevel.LADDER_BLOCKS_ACROSS.length) {
            throw new IllegalArgumentException("ladder index out of range: " + ladderIndex);
        }
    }

    /** The tile containing a world block at this zoom. */
    public static TileKey forBlock(String world, int ladderIndex, int blockX, int blockZ) {
        int across = ZoomLevel.blocksAcross(ladderIndex);
        return new TileKey(world, ladderIndex,
                ZoomLevel.tileOrigin(blockX, across), ZoomLevel.tileOrigin(blockZ, across));
    }
}
