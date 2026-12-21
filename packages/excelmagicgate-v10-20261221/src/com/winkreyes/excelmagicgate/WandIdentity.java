package com.winkreyes.excelmagicgate;

/**
 * Bound-wand identity matching for the carried check (v10).
 *
 * The defect this closes: before v10, the bound-carried check in
 * MagicFloorHook compared the mage record's wand item — an
 * ItemStack REBUILT from the stored snapshot — against the live
 * inventory stacks with reference identity and ItemStack.equals.
 * ItemStack.equals covers the full item meta, and a live wand's
 * meta moves constantly (mana timestamp, active spell, credited-
 * cast lore), so the comparison failed for wands that were
 * physically carried whenever Magic had no active wand registered
 * for the player — exactly the state of a wand resting in a
 * storage slot. The false "not carried" verdict is the one the
 * wand-loss net (0.3.5) acts on by re-issuing a copy through
 * Magic's restoreWand: a duplicate bound wand (Mike's second
 * wand, found Dec 20, 2026, resting in inventory slots 30/35).
 *
 * Identity here is the triple Magic itself stamps on a wand:
 * template key, owner id, and the wand's own id. A carried wand
 * matches a bound record when the template keys are equal and no
 * stronger field contradicts — owner id and wand id must be equal
 * when BOTH sides record them; a field missing on one side does
 * not vote (older wands may not carry one). This mirrors Magic's
 * own restoreWand presence test, which is template-based,
 * strengthened so a same-template wand belonging to someone else
 * never counts as the bound wand.
 *
 * Pure and pinned by the unit suite, in the WandLossNet style.
 *
 * Excel — Winking Kings Valley (Iris / Mike).
 */
public final class WandIdentity {

    private WandIdentity() {}

    /**
     * True when the found (live, carried) wand is the bound wand:
     * same template, and owner id / wand id never contradict.
     * A null template on either side never matches — an untemplated
     * item is not identifiable as the bound wand.
     */
    public static boolean matches(String boundTemplate, String boundOwnerId, String boundWandId,
                                  String foundTemplate, String foundOwnerId, String foundWandId) {
        if (boundTemplate == null || foundTemplate == null) {
            return false;
        }
        if (!boundTemplate.equals(foundTemplate)) {
            return false;
        }
        return compatible(boundOwnerId, foundOwnerId)
                && compatible(boundWandId, foundWandId);
    }

    /** A field votes only when both sides record it. */
    private static boolean compatible(String a, String b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) {
            return true;
        }
        return a.equals(b);
    }
}
