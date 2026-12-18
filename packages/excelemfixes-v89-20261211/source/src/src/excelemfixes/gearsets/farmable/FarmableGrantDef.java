package excelemfixes.gearsets.farmable;

import java.util.List;

/**
 * One farmable set's UNWIRED-SLOT grant (Mike's Decision 1,
 * Dec 3, 2026): some packs author a full armour line but never
 * wire some slots into any drop list (Bone Monastery helmets +
 * boots, Frost Palace helmets + tank chestplates, Craftenmine's
 * Lab everything but the chestplates). The pack files stay
 * exactly as authored; instead, once a player has farmed every
 * WIRED piece of the set, the module grants each unwired piece
 * into their rewards chest - exactly once per player + set +
 * slot, through the same verified claims route as every other
 * grant (never a direct give).
 *
 * Retiring: if a future pack version wires the drops, set the
 * def's retired flag in config (farmable-grants.retired) and the
 * grant stands down - pieces already granted stay granted.
 *
 * itemFiles are the EliteMobs custom-item filenames of the 4
 * pieces in HEAD/CHEST/LEGS/FEET order (any one difficulty
 * variant's file builds the genuine item; the shipped defs use
 * the NORMAL variant). wiredSlots lists the slots that genuinely
 * drop; grantSlots lists the slots this grant covers. The two
 * lists partition the 4 slots.
 */
public record FarmableGrantDef(
        String setId,
        boolean enabled,
        List<Integer> wiredSlots,
        List<Integer> grantSlots,
        List<String> itemFiles) {

    public FarmableGrantDef {
        wiredSlots = wiredSlots == null ? List.of() : List.copyOf(wiredSlots);
        grantSlots = grantSlots == null ? List.of() : List.copyOf(grantSlots);
        itemFiles = itemFiles == null ? List.of() : List.copyOf(itemFiles);
    }

    public boolean wellFormed() {
        if (setId == null || setId.isBlank() || itemFiles.size() != 4) return false;
        if (itemFiles.stream().anyMatch(n -> n == null || n.isBlank())) return false;
        if (wiredSlots.isEmpty() || grantSlots.isEmpty()) return false;
        for (int s : wiredSlots) if (s < 0 || s > 3 || grantSlots.contains(s)) return false;
        for (int s : grantSlots) if (s < 0 || s > 3) return false;
        return wiredSlots.size() + grantSlots.size() == 4;
    }
}
