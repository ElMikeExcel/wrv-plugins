package com.winkreyes.excelatlas.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The player arrow (DESIGN.md §3): north-up — the world stays fixed,
 * the arrow rotates with the holder's facing. The arrow is a triangle
 * (tip forward, two rear corners) plus a tail notch, rotated by yaw
 * and rasterised to map-pixel offsets from map center. Pure JVM.
 */
public final class PlayerArrow {

    /** Arrow colour: white with a dark outline drawn by the compositor. */
    public static final int ARROW_RGB = 0xFFFFFF;
    public static final int OUTLINE_RGB = 0x202020;

    private PlayerArrow() {}

    /** Base arrow shape pointing north (-z), in pixel offsets from center. */
    private static final int[][] BASE_SHAPE = {
            {0, -6}, {0, -5}, {0, -4}, {0, -3}, {0, -2}, {0, -1}, {0, 0},
            {-1, -5}, {1, -5}, {-1, -4}, {1, -4}, {-2, -3}, {2, -3},
            {-2, -2}, {2, -2}, {-3, -1}, {3, -1}, {-3, 0}, {3, 0},
            {-4, 1}, {4, 1}, {-4, 2}, {4, 2}, {-5, 3}, {5, 3},
            {-3, 2}, {3, 2}, {-2, 3}, {2, 3}, {-1, 4}, {1, 4}, {0, 4}, {0, 3},
    };

    /**
     * Arrow pixels for a yaw in degrees (Bukkit yaw: 0 = south, -90 =
     * east, 180/-180 = north, 90 = west). The rotation maps the
     * north-pointing base shape onto the holder's facing.
     */
    public static List<int[]> pixelsForYaw(float yawDegrees) {
        // Facing angle: 0 = north. Bukkit yaw 180/-180 = north.
        double facing = Math.toRadians(yawDegrees + 180.0);
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        List<int[]> out = new ArrayList<>(BASE_SHAPE.length);
        for (int[] p : BASE_SHAPE) {
            int rx = (int) Math.round(p[0] * cos - p[1] * sin);
            int ry = (int) Math.round(p[0] * sin + p[1] * cos);
            out.add(new int[]{rx, ry});
        }
        return out;
    }

    /** 8-way compass facing for a yaw (N, NE, E, SE, S, SW, W, NW). */
    public static String compassForYaw(float yawDegrees) {
        String[] points = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        double normalized = ((yawDegrees + 180.0) % 360.0 + 360.0) % 360.0;
        int index = (int) Math.floor((normalized + 22.5) / 45.0) % 8;
        return points[index];
    }
}
