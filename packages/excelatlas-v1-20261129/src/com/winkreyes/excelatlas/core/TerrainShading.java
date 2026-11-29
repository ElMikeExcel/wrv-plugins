package com.winkreyes.excelatlas.core;

/**
 * Terrain shading (DESIGN.md §2): height-relief shading (vanilla-style
 * north-face relief — a pixel is darker when the ground rises to its
 * north, lighter when it falls) and water-depth shading (deeper water
 * reads darker). Pure RGB math, no Bukkit. Pure JVM.
 */
public final class TerrainShading {

    private TerrainShading() {}

    /**
     * Relief factor from the height drop toward the north neighbour:
     * positive drop (ground falls to the north) brightens, negative
     * (ground rises to the north) darkens. Clamped to [0.70, 1.20]
     * so no pixel blows out or vanishes.
     */
    public static double reliefFactor(int height, int northHeight) {
        int drop = height - northHeight;
        double factor = 1.0 + 0.06 * drop;
        if (factor < 0.70) return 0.70;
        if (factor > 1.20) return 1.20;
        return factor;
    }

    /**
     * Water-depth factor: depth 1 (shallows) barely darkens, each
     * further block of depth darkens more, floored at 0.45 so deep
     * water stays readable instead of black.
     */
    public static double waterDepthFactor(int depthBlocks) {
        if (depthBlocks <= 0) return 1.0;
        double factor = 1.0 - 0.09 * depthBlocks;
        return Math.max(0.45, factor);
    }

    /** Apply a brightness factor to an 0xRRGGBB colour, clamping each channel to 0..255. */
    public static int applyFactor(int rgb, double factor) {
        int r = clampChannel((int) Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = clampChannel((int) Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = clampChannel((int) Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    /** Land pixel: base colour shaded by relief against its northern neighbour. */
    public static int shadeLand(int baseRgb, int height, int northHeight) {
        return applyFactor(baseRgb, reliefFactor(height, northHeight));
    }

    /** Water pixel: base water colour shaded by depth. */
    public static int shadeWater(int baseRgb, int depthBlocks) {
        return applyFactor(baseRgb, waterDepthFactor(depthBlocks));
    }

    private static int clampChannel(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
