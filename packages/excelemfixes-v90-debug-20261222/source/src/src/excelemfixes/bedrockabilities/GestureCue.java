package excelemfixes.bedrockabilities;

/**
 * The action-bar cue shown the moment a player's chord window
 * opens - the same feedback job Magic's action bar does for the
 * selected spell (DESIGN.md section 1): the state is visible
 * BEFORE the click, not after, and it names the player's real
 * abilities, read live from EliteMobs through the gateway's
 * ClassView. Pure text building, unit-tested.
 *
 * Shape: "Abilities ready - attack: Haste - use: Cleanse -
 * sneak again: Dodge". A slot whose ability is absent is
 * omitted; when no slot is present at all (no class, or
 * nothing resolved) the cue is null and the listener shows
 * nothing - a window that can fire nothing stays silent.
 * The use / sneak-again labels follow the thirdTapUtility
 * mapping swap so the cue always names what each input will
 * actually fire.
 */
public final class GestureCue {

    private GestureCue() {}

    /** The cue line for a window opening, or null when nothing can fire. */
    public static String line(ClassView view, boolean thirdTapUtility) {
        if (view == null || !view.anyPresent()) {
            return null;
        }
        StringBuilder out = new StringBuilder("Abilities ready");
        append(out, "attack", view.slot(BridgeSlot.SIGNATURE));
        append(out, "use", view.slot(thirdTapUtility
                ? BridgeSlot.MOBILITY : BridgeSlot.UTILITY));
        append(out, "sneak again", view.slot(thirdTapUtility
                ? BridgeSlot.UTILITY : BridgeSlot.MOBILITY));
        return out.toString();
    }

    private static void append(StringBuilder out, String input, SlotView slot) {
        if (slot == null || !slot.present()) {
            return;
        }
        String name = slot.abilityName();
        out.append(" - ").append(input).append(": ")
                .append(name == null || name.isBlank() ? slot.slot().displayName() : name);
    }
}
