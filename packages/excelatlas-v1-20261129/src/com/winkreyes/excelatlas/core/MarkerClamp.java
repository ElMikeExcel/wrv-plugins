package com.winkreyes.excelatlas.core;

/**
 * Edge clamping (DESIGN.md §3): a marker outside the map's coverage
 * clamps to the border in its direction, so the holder can always
 * tell which way to go to reach it. Map pixels run 0..127; markers
 * clamp inside a margin so the marker itself stays visible. Pure JVM.
 */
public final class MarkerClamp {

    public static final int MAP_SIZE = 128;
    public static final int EDGE_MARGIN = 2;

    private MarkerClamp() {}

    public record Clamped(int x, int z, boolean clamped) {}

    /**
     * Clamp a map-space offset (dx, dz in pixels from map center) to
     * the visible square. Inside offsets pass through untouched with
     * clamped=false; outside offsets land on the border with
     * clamped=true. The direction is preserved exactly (the clamp is
     * a uniform scale toward center, not an axis snap), so the border
     * position still points at the target.
     */
    public static Clamped clamp(int dx, int dz) {
        int limit = MAP_SIZE / 2 - 1 - EDGE_MARGIN; // 61
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        if (ax <= limit && az <= limit) {
            return new Clamped(dx, dz, false);
        }
        double scale = (double) limit / Math.max(ax, az);
        int cx = (int) Math.round(dx * scale);
        int cz = (int) Math.round(dz * scale);
        cx = Math.max(-limit, Math.min(limit, cx));
        cz = Math.max(-limit, Math.min(limit, cz));
        return new Clamped(cx, cz, true);
    }

    /** World offset (blocks) -> map pixel offset at this zoom. */
    public static int toPixels(double blockOffset, int blocksPerPixel) {
        return (int) Math.round(blockOffset / blocksPerPixel);
    }
}
