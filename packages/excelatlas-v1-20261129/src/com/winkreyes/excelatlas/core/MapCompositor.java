package com.winkreyes.excelatlas.core;

import java.util.List;

/**
 * Per-player compositing (DESIGN.md §2–3): one 128x128 frame composed
 * from the shared tile-cached terrain plus that player's dynamic
 * layers, in order: terrain, family/party markers (edge-clamped),
 * player arrow at map center (north-up). Markers are drawn as 3x3
 * squares in the member's colour with a dark border pixel ring so
 * they read on any terrain. Pure JVM.
 */
public final class MapCompositor {

    public static final int SIZE = 128;
    public static final int CENTER = 64;

    /** One dynamic marker: map-pixel offset from center + colour. */
    public record Marker(int dx, int dz, int rgb) {}

    private MapCompositor() {}

    /**
     * Compose one frame. {@code terrain} is 128x128 RGB ints (the
     * tile for the holder's position at the current zoom). Markers
     * are clamped to the border; the holder arrow is drawn last so
     * it is never hidden under a marker.
     */
    public static int[] compose(int[] terrain, float holderYaw, List<Marker> markers) {
        if (terrain == null || terrain.length != SIZE * SIZE) {
            throw new IllegalArgumentException("terrain must be 128x128");
        }
        int[] frame = terrain.clone();
        if (markers != null) {
            for (Marker m : markers) {
                MarkerClamp.Clamped c = MarkerClamp.clamp(m.dx(), m.dz());
                drawMarker(frame, CENTER + c.x(), CENTER + c.z(), m.rgb());
            }
        }
        drawArrow(frame, holderYaw);
        return frame;
    }

    /** Frame signature for the dirty-region gate: re-send only when this changes. */
    public static String signature(long tileVersion, int centerBlockX, int centerBlockZ,
                                   float yawBucket, List<Marker> markers) {
        StringBuilder sb = new StringBuilder();
        sb.append(tileVersion).append('|').append(centerBlockX).append('|').append(centerBlockZ)
                .append('|').append((int) (yawBucket / 5.0f));
        if (markers != null) {
            for (Marker m : markers) {
                sb.append('|').append(m.dx()).append(',').append(m.dz()).append(',').append(m.rgb());
            }
        }
        return sb.toString();
    }

    private static void drawMarker(int[] frame, int cx, int cz, int rgb) {
        // 3x3 colour square with a 1px dark ring (5x5 total footprint).
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -2; oz <= 2; oz++) {
                int x = cx + ox;
                int z = cz + oz;
                if (x < 0 || x >= SIZE || z < 0 || z >= SIZE) continue;
                boolean ring = Math.abs(ox) == 2 || Math.abs(oz) == 2;
                frame[z * SIZE + x] = ring ? PlayerArrow.OUTLINE_RGB : rgb;
            }
        }
    }

    private static void drawArrow(int[] frame, float yawDegrees) {
        List<int[]> pixels = PlayerArrow.pixelsForYaw(yawDegrees);
        // Outline pass first (8-neighbourhood), then the white arrow.
        for (int[] p : pixels) {
            int x = CENTER + p[0];
            int z = CENTER + p[1];
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    int px = x + ox;
                    int pz = z + oz;
                    if (px < 0 || px >= SIZE || pz < 0 || pz >= SIZE) continue;
                    frame[pz * SIZE + px] = PlayerArrow.OUTLINE_RGB;
                }
            }
        }
        for (int[] p : pixels) {
            int x = CENTER + p[0];
            int z = CENTER + p[1];
            if (x < 0 || x >= SIZE || z < 0 || z >= SIZE) continue;
            frame[z * SIZE + x] = PlayerArrow.ARROW_RGB;
        }
    }
}
