package com.winkreyes.tapdetails;

import java.util.Set;

/**
 * Pure (no Bukkit) set of top-inventory type NAMES treated as chest GUIs.
 * Kept Bukkit-free so unit tests can verify the set without a running
 * server: loading Bukkit's InventoryType outside a server fails on
 * Paper 1.21+ (its static init needs a RegistryAccess implementation),
 * which is exactly what broke the first v2 test run.
 * The listener matches by InventoryType.name() against this set.
 */
public final class ChestTypes {

    public static final Set<String> NAMES = Set.of(
        "CHEST", "ENDER_CHEST", "BARREL", "SHULKER_BOX",
        "DISPENSER", "DROPPER", "HOPPER");

    private ChestTypes() {}

    public static boolean includes(String inventoryTypeName) {
        return inventoryTypeName != null && NAMES.contains(inventoryTypeName);
    }
}
