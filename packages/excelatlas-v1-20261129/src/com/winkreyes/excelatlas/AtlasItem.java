package com.winkreyes.excelatlas;

import com.winkreyes.excelitems.api.ExcelItemsAPI;
import com.winkreyes.excelitems.core.ItemDefinition;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * The Atlas item (DESIGN.md §12 Phase 1): a custom item registered
 * once in the ExcelItems registry per the custom-item design law —
 * permanent ID + key "atlas", identity in the item's own data.
 * The ID is minted from the registry's next free ID at enable (live:
 * 5, after the four M1 items) and logged; the key is the stable
 * reference. Behavior code lives here, never in ExcelItems.
 * If ExcelItems is absent (should not happen — plugin.yml depend),
 * minting falls back to a plain filled map stamped with our legacy
 * mark so the item stays recognizable.
 */
public final class AtlasItem {

    public static final String REGISTRY_KEY = "atlas";
    public static final String HANDLER_ID = "excelatlas:atlas";
    public static final String LEGACY_NAMESPACE = "excelatlas";
    public static final String LEGACY_KEY = "atlas";

    private AtlasItem() {}

    /** Register the definition + behavior; returns the assigned registry ID, or -1 on failure. */
    public static int register(JavaPlugin plugin) {
        try {
            ExcelItemsAPI api = ExcelItemsAPI.get();
            int id = api.nextId();
            ItemDefinition def = new ItemDefinition(
                    id,
                    REGISTRY_KEY,
                    "&6Atlas",
                    "FILLED_MAP",
                    null,
                    null,
                    false,
                    List.of("&7Your map of the valley —",
                            "&7terrain, family markers,",
                            "&7and your arrow, live."),
                    ItemDefinition.Kind.ITEM,
                    LEGACY_NAMESPACE,
                    LEGACY_KEY,
                    null,
                    1,
                    HANDLER_ID);
            api.register(def);
            api.registerBehavior(id, () -> HANDLER_ID);
            plugin.getLogger().info("ExcelAtlas: registered Atlas item in ExcelItems registry "
                    + "as ID " + id + " (key atlas, handler " + HANDLER_ID + ").");
            return id;
        } catch (Throwable t) {
            plugin.getLogger().warning("ExcelAtlas: ExcelItems registration failed ("
                    + t.getClass().getSimpleName() + ": " + t.getMessage()
                    + ") — minting falls back to a plain filled map with the legacy mark.");
            return -1;
        }
    }

    /** Mint one Atlas bound to a MapView (map id stamped on the item). */
    public static ItemStack mint(JavaPlugin plugin, int registryId, int mapId) {
        ItemStack stack = null;
        if (registryId > 0) {
            try {
                stack = ExcelItemsAPI.get().create(registryId);
            } catch (Throwable t) {
                plugin.getLogger().warning("ExcelAtlas: registry mint failed ("
                        + t.getClass().getSimpleName() + "), using fallback mint.");
            }
        }
        if (stack == null) {
            stack = new ItemStack(org.bukkit.Material.FILLED_MAP);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§6Atlas");
                meta.getPersistentDataContainer().set(
                        new NamespacedKey(plugin, LEGACY_KEY),
                        PersistentDataType.BYTE, (byte) 1);
                stack.setItemMeta(meta);
            }
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof MapMeta mapMeta) {
            mapMeta.setMapId(mapId);
            stack.setItemMeta(mapMeta);
        }
        return stack;
    }

    /** True when this stack is an Atlas (registry identity first, legacy mark fallback). */
    public static boolean isAtlas(JavaPlugin plugin, int registryId, ItemStack stack) {
        if (stack == null || stack.getType() != org.bukkit.Material.FILLED_MAP) return false;
        if (registryId > 0) {
            try {
                if (ExcelItemsAPI.get().isItem(stack, registryId)) return true;
            } catch (Throwable ignored) {
                // Fall through to the legacy mark.
            }
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        Byte mark = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, LEGACY_KEY), PersistentDataType.BYTE);
        return mark != null && mark == (byte) 1;
    }
}
