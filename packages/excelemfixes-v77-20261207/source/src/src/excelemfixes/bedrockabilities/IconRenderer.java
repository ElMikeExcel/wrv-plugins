package excelemfixes.bedrockabilities;

import java.util.List;

/**
 * Renders one ability slot into an icon spec (ExcelEMFixes
 * v35, bedrock-abilities): the pure SlotView -> (material,
 * name, lore) decision the seam turns into a real stack
 * and stamps with the PDC marker. Because the icons are
 * rendered from the same live SlotView the /abilities
 * form builds its buttons from, the hotbar and the form
 * can never disagree about what a player has.
 *
 *  - Present slot: the slot's icon material, EM's live
 *    ability name, and lore carrying the slot label and
 *    the cost in the module's existing form wording
 *    (Labels.number + the form's "not enough yet"), so
 *    the words are reused, not paraphrased.
 *  - Absent slot: a locked placeholder - GRAY_DYE,
 *    "Signature - not unlocked", the form's "nothing
 *    learned yet" in the lore. The slot is SHOWN as
 *    locked, never left holding the real item and never
 *    hidden: a partial swap would break the
 *    NORMAL/SWAPPED invariant. RESEARCH-VERIFICATION
 *    (v35 build log): with today's EliteMobs content
 *    this state cannot actually occur - a classed
 *    player always resolves all three slots (Mobility
 *    from the root kit, Signature/Utility from the
 *    active form), and a slot is absent only when the
 *    player has no class at all, when the whole view is
 *    no-class and engage is refused before any icon is
 *    rendered. "Unlocked" in EM is form-level: an
 *    un-unlocked form is never the active form. The
 *    locked spec is defensive rendering for a future
 *    EM content state, kept so the renderer is total
 *    over SlotView.
 *  - Cooldown: EliteMobs' snapshots carry no cooldown
 *    field (checked against the jar at build time - see
 *    the v35 build log), so icons show name, cost and
 *    affordability only. Cooldown truth stays where it
 *    already lives: EM's fire-time refusal and EM's own
 *    HUD. This renderer invents no local cooldown mirror,
 *    by design.
 */
public final class IconRenderer {

    private IconRenderer() {}

    /** One icon as data: material name, display name, lore lines, locked flag. */
    public record IconSpec(String materialName, String displayName,
                           List<String> lore, boolean locked) {
        public IconSpec {
            lore = lore == null ? List.of() : List.copyOf(lore);
        }
    }

    /** The icon spec for a slot's live view. */
    public static IconSpec render(SlotView view) {
        BridgeSlot slot = view.slot();
        String slotLabel = slot.displayName();
        if (!view.present()) {
            return new IconSpec(SwapSlots.LOCKED_MATERIAL_NAME,
                    slotLabel + " - not unlocked",
                    List.of(slotLabel, "Nothing learned yet"),
                    true);
        }
        String name = view.abilityName() == null || view.abilityName().isBlank()
                ? slotLabel : view.abilityName();
        String costLine;
        if (view.cost() != null) {
            StringBuilder line = new StringBuilder(Labels.number(view.cost()));
            if (view.resourceName() != null) {
                line.append(' ').append(view.resourceName());
            }
            if (!view.affordable()) {
                line.append(" (not enough yet)");
            }
            costLine = line.toString();
        } else {
            costLine = "Tap and click to use";
        }
        return new IconSpec(SwapSlots.materialName(slot), name,
                List.of(slotLabel, costLine), false);
    }

    /**
     * The engage action-bar line naming the three live
     * abilities, in GestureCue's style ("Signature: Haste -
     * Utility: ... - Mobility: Dodge"); absent slots are
     * omitted, and a view with nothing present yields null
     * (the seam shows nothing rather than a hollow cue).
     */
    public static String engageCue(ClassView view) {
        if (view == null || !view.anyPresent()) {
            return null;
        }
        StringBuilder out = new StringBuilder("Hotbar swap on");
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            BridgeSlot slot = SwapSlots.slotAt(i);
            SlotView sv = view.slot(slot);
            if (sv.present()) {
                String name = sv.abilityName() == null || sv.abilityName().isBlank()
                        ? slot.displayName() : sv.abilityName();
                out.append(" - ").append(slot.displayName()).append(": ").append(name);
            }
        }
        return out.toString();
    }
}
