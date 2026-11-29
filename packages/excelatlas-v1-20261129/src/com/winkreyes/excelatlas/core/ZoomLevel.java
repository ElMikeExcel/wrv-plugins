package com.winkreyes.excelatlas.core;

/**
 * The zoom ladder (DESIGN.md §2). Full ladder spans 128 blocks across
 * at closest to 2,048 at widest; Phase 1 ships three zooms from it:
 * 128 / 512 / 2,048 blocks across. One map pixel covers
 * blocksAcross / 128 blocks. Pure JVM.
 */
public final class ZoomLevel {

    public static final int[] LADDER_BLOCKS_ACROSS = {128, 256, 512, 1024, 2048};

    /** Phase 1 zoom indices into the ladder: 0 (128), 2 (512), 4 (2048). */
    public static final int[] PHASE1_INDICES = {0, 2, 4};

    public static final int MAP_PIXELS = 128;

    private ZoomLevel() {}

    public static int blocksAcross(int ladderIndex) {
        if (ladderIndex < 0 || ladderIndex >= LADDER_BLOCKS_ACROSS.length) {
            throw new IllegalArgumentException("ladder index out of range: " + ladderIndex);
        }
        return LADDER_BLOCKS_ACROSS[ladderIndex];
    }

    /** Blocks per map pixel at this ladder index (always a whole number on this ladder). */
    public static int blocksPerPixel(int ladderIndex) {
        return blocksAcross(ladderIndex) / MAP_PIXELS;
    }

    /** Phase-1 zoom slot (0..2) -> ladder index. */
    public static int phase1LadderIndex(int phase1Slot) {
        if (phase1Slot < 0 || phase1Slot >= PHASE1_INDICES.length) {
            throw new IllegalArgumentException("Phase 1 zoom slot out of range: " + phase1Slot);
        }
        return PHASE1_INDICES[phase1Slot];
    }

    /** Bukkit MapView.Scale name for a ladder index (kept as a string so core stays Bukkit-free). */
    public static String scaleName(int ladderIndex) {
        switch (ladderIndex) {
            case 0: return "CLOSEST";
            case 1: return "CLOSE";
            case 2: return "NORMAL";
            case 3: return "FAR";
            case 4: return "FARTHEST";
            default: throw new IllegalArgumentException("ladder index out of range: " + ladderIndex);
        }
    }

    /** World block coordinate of the west/north edge of the tile containing a block. */
    public static int tileOrigin(int blockCoord, int blocksAcross) {
        return Math.floorDiv(blockCoord, blocksAcross) * blocksAcross;
    }
}
