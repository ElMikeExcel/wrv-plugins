package com.winkreyes.excelatlas.core;

/**
 * The action-bar info line (DESIGN.md §1, surface 2; §12 Phase 1):
 * coordinates, biome, facing. Pure string formatting, no Bukkit.
 * Pure JVM.
 */
public final class ActionBarInfo {

    private ActionBarInfo() {}

    /** e.g. "123 64 -456 · Plains · N" — biome prettified from its enum name. */
    public static String format(int x, int y, int z, String biomeName, float yawDegrees) {
        return x + " " + y + " " + z + " · " + prettifyBiome(biomeName)
                + " · " + PlayerArrow.compassForYaw(yawDegrees);
    }

    /** PLAINS -> Plains, SNOWY_TAIGA -> Snowy Taiga, THE_VOID -> The Void. */
    public static String prettifyBiome(String biomeName) {
        if (biomeName == null || biomeName.isBlank()) return "Unknown";
        String[] parts = biomeName.toLowerCase().replace('_', ' ').split(" ");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) sb.append(part.substring(1));
        }
        return sb.toString();
    }
}
