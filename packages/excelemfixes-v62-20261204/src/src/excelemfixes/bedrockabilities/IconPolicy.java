package excelemfixes.bedrockabilities;

/**
 * The leak matrix as one pure function (ExcelEMFixes v35,
 * bedrock-abilities, design section 4.6): every inventory
 * interaction a swapped player can attempt is decided
 * here, from plain facts the Bukkit seam gathers, so the
 * whole table is unit-testable and the seam stays thin.
 * Icons are identified ONLY by the module's PDC marker -
 * never by material, name or lore.
 *
 * The verdicts:
 *  - ALLOW: the interaction is ordinary play; untouched.
 *  - CANCEL: the event is cancelled; nothing moves.
 *  - DELETE_ICON: the clicked stack is an icon OUTSIDE its
 *    one legal home (slots 1-3 of a currently-SWAPPED
 *    player). The seam cancels the click and replaces the
 *    stack with air. Icons are module display objects with
 *    zero item value - deleting one can never lose player
 *    property - so a leaked icon is litter to sweep, never
 *    an item to protect.
 *
 * Slot facts are expressed in the seam's terms: the
 * clicked slot's zone (a swap slot, another hotbar slot,
 * a main-inventory row, a container slot, or outside any
 * inventory), already translated from Bukkit's raw slot
 * numbering for whatever view is open.
 */
public final class IconPolicy {

    private IconPolicy() {}

    public enum Verdict { ALLOW, CANCEL, DELETE_ICON }

    public enum Zone { SWAP_SLOT, HOTBAR_OTHER, MAIN_ROW, CONTAINER, OUTSIDE }

    public enum ClickKind {
        PLAIN, SHIFT, NUMBER_KEY, SWAP_OFFHAND, DOUBLE_CLICK, DROP, OTHER
    }

    /**
     * An inventory click (design I1, I2, I5, I10). Facts:
     * swapped = the player is SWAPPED; zone = where the
     * clicked slot lives; kind = the click type;
     * hotbarButton = the NUMBER_KEY target (0-8, else -1);
     * currentIsIcon / cursorIsIcon = PDC marker reads;
     * cursorMaterialIsIconMaterial = the I10 collect check.
     */
    public static Verdict click(boolean swapped, Zone zone, ClickKind kind,
                                  int hotbarButton,
                                  boolean currentIsIcon, boolean cursorIsIcon,
                                  boolean cursorMaterialIsIconMaterial) {
        // An icon outside its legal home is deleted on sight
        // (design 4.8). Its legal home is a swap slot of a
        // SWAPPED player; anywhere else - including any slot
        // of a NORMAL player - it is litter.
        if (currentIsIcon && !(swapped && zone == Zone.SWAP_SLOT)) {
            return Verdict.DELETE_ICON;
        }
        if (cursorIsIcon) {
            return Verdict.CANCEL;
        }
        if (swapped && zone == Zone.SWAP_SLOT) {
            return Verdict.CANCEL;
        }
        if (kind == ClickKind.NUMBER_KEY && swapped
                && hotbarButton >= SwapSlots.FIRST_SLOT
                && hotbarButton < SwapSlots.FIRST_SLOT + SwapSlots.SLOT_COUNT) {
            return Verdict.CANCEL;
        }
        if (kind == ClickKind.DOUBLE_CLICK && swapped && cursorMaterialIsIconMaterial) {
            // I10: collect-to-cursor gathers same-material
            // stacks and could vacuum an icon into the cursor
            // despite the PDC difference. Slightly broad (it
            // also blocks gathering real glowstone dust while
            // swapped) - a decision, not a surprise.
            return Verdict.CANCEL;
        }
        return Verdict.ALLOW;
    }

    /** A drag (design I3): cancelled if it touches a swap slot or drags an icon. */
    public static Verdict drag(boolean swapped, boolean touchesSwapSlot, boolean draggedIsIcon) {
        if (draggedIsIcon) {
            return Verdict.CANCEL;
        }
        if (swapped && touchesSwapSlot) {
            return Verdict.CANCEL;
        }
        return Verdict.ALLOW;
    }

    /** The drop key / PlayerDropItemEvent (design I4). */
    public static Verdict drop(boolean droppedIsIcon) {
        return droppedIsIcon ? Verdict.CANCEL : Verdict.ALLOW;
    }

    /** PlayerSwapHandItemsEvent (design I6): an icon never reaches the offhand. */
    public static Verdict swapHands(boolean mainHandIsIcon, boolean offHandIsIcon) {
        return (mainHandIsIcon || offHandIsIcon) ? Verdict.CANCEL : Verdict.ALLOW;
    }

    /** Interact-with-entity while holding a stack (design I8: item frames, armor stands). */
    public static Verdict interactEntity(boolean heldIsIcon) {
        return heldIsIcon ? Verdict.CANCEL : Verdict.ALLOW;
    }
}
