package excelemfixes.bedrockabilities;

/**
 * The hotbar swap's fixed slot geometry (ExcelEMFixes v35,
 * bedrock-abilities): hotbar slots 1-3 (Bukkit inventory
 * slots 0, 1, 2) carry the class abilities while the swap
 * is on - slot 1 Signature, slot 2 Utility, slot 3
 * Mobility - and slots 4-9 are never touched. The order
 * follows the stock gesture grammar's prominence
 * (Signature is the primary attack ability) and the
 * /abilities form's reading order; it is a named constant
 * here so it is a one-line change if the order is ever
 * revisited.
 *
 * Pure constants - material NAMES, not Bukkit materials,
 * so the pure suites can pin the geometry without a
 * server. The Bukkit seam resolves the names. Icon
 * identity is NEVER the material: every icon stack the
 * module creates carries the PersistentDataContainer
 * marker named by {@link #ICON_PDC_KEY} (namespaced
 * excelemfixes:ability_icon, value = the slot id), and
 * that marker alone is what every safety check reads -
 * a player can rename a real item to anything, and real
 * items share materials with icons.
 *
 * Icon materials are three distinct vanilla materials
 * with no use behavior of their own - not placeable, not
 * edible, not a tool, not a weapon - so even a leaked
 * icon is inert. The locked placeholder (EliteMobs
 * resolved no ability for the slot) uses GRAY_DYE.
 */
public final class SwapSlots {

    private SwapSlots() {}

    /** Bukkit inventory slots the swap owns while on: 0, 1, 2 (hotbar 1-3). */
    public static final int FIRST_SLOT = 0;
    public static final int SLOT_COUNT = 3;

    /** PDC key name (namespace excelemfixes) stamped on every icon stack. */
    public static final String ICON_PDC_KEY = "ability_icon";

    /** The ability each hotbar position shows, in position order. */
    private static final BridgeSlot[] BY_INDEX = {
            BridgeSlot.SIGNATURE, BridgeSlot.UTILITY, BridgeSlot.MOBILITY};

    /** True when a Bukkit inventory slot is one of the three swap slots. */
    public static boolean isSwapSlot(int inventorySlot) {
        return inventorySlot >= FIRST_SLOT && inventorySlot < FIRST_SLOT + SLOT_COUNT;
    }

    /** The ability shown at a swap position (0, 1, 2), or null outside. */
    public static BridgeSlot slotAt(int index) {
        if (index < 0 || index >= SLOT_COUNT) {
            return null;
        }
        return BY_INDEX[index];
    }

    /** The swap position (0, 1, 2) an ability shows at, or -1 for none. */
    public static int indexOf(BridgeSlot slot) {
        if (slot == null) {
            return -1;
        }
        for (int i = 0; i < BY_INDEX.length; i++) {
            if (BY_INDEX[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    /** The PDC marker value stamped on the icon for a slot. */
    public static String markerValue(BridgeSlot slot) {
        return switch (slot) {
            case SIGNATURE -> "signature";
            case UTILITY -> "utility";
            case MOBILITY -> "mobility";
        };
    }

    /** The icon material name for a live (present) slot. */
    public static String materialName(BridgeSlot slot) {
        return switch (slot) {
            case SIGNATURE -> "GLOWSTONE_DUST";
            case UTILITY -> "REDSTONE";
            case MOBILITY -> "FEATHER";
        };
    }

    /** The icon material name for a locked (absent) slot. */
    public static final String LOCKED_MATERIAL_NAME = "GRAY_DYE";

    /** Every material name an icon can carry (live slots + locked). */
    public static boolean isIconMaterialName(String materialName) {
        return LOCKED_MATERIAL_NAME.equals(materialName)
                || "GLOWSTONE_DUST".equals(materialName)
                || "REDSTONE".equals(materialName)
                || "FEATHER".equals(materialName);
    }
}
