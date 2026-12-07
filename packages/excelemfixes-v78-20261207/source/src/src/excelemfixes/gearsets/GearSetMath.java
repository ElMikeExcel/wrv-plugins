package excelemfixes.gearsets;

import java.util.List;

/**
 * Pure gear-set logic (no Bukkit): set matching, the §6.1
 * 4-of-4 threshold, type-1 damage maths, and the type-2 proc
 * cooldown gate. Unit-tested by GearSetsTest.
 *
 * Balance law (BRIEF §7): a set bonus is worth roughly +5% on
 * its themed axis at most - fractions are clamped to
 * [0, MAX_FRACTION] here so no config can quietly ship a
 * double-digit set bonus.
 */
public final class GearSetMath {

    public static final double MAX_FRACTION = 0.05;

    private GearSetMath() {}

    /** Strip colour codes / whitespace for display-name matching. */
    public static String normalize(String name) {
        if (name == null) return "";
        String stripped = name.replaceAll("(?i)[&§][0-9a-fk-orx]", "");
        return stripped.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Base display name with a trailing difficulty tag removed
     * ("Cursed Helm [Hard]" -> "cursed helm"). Farmable packs
     * drop one family at three strengths whose item names differ
     * only by that tag (SPEC Dec 3, 2026: per-difficulty variants
     * all count toward the same slot). Only the three authored
     * tags strip - any other bracketed suffix is part of the name.
     */
    public static String baseName(String name) {
        String n = normalize(name);
        // Trailing tags: "Cursed Helm [Hard]"; leading tags: the
        // Frost Palace format "[Normal] Frost Helm" / a mythic
        // prefix in full-width brackets. Strip repeatedly so a
        // name carrying both still reduces to its base.
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String tag : new String[] {"[normal]", "[hard]", "[mythic]", "[$difficulty]",
                    "『normal』", "『hard』", "『mythic』"}) {
                if (n.endsWith(tag)) { n = n.substring(0, n.length() - tag.length()).trim(); changed = true; }
                if (n.startsWith(tag)) { n = n.substring(tag.length()).trim(); changed = true; }
            }
        }
        return n;
    }

    /**
     * Template-identity match (class-loot spike, Dec 3, 2026 -
     * PROVEN by jar analysis + mirror probe): EliteMobs stamps
     * every constructed custom item, class-loot drops included,
     * with the PersistentDataContainer key elitemobs:custom_item_id
     * holding the item's template filename. A worn piece whose
     * stamped id names this slot's template file satisfies the
     * slot regardless of its generated display name. The stamped
     * form may or may not carry the .yml suffix - both are
     * accepted.
     */
    public static boolean templateMatches(String templateFile, String stampedId) {
        if (templateFile == null || templateFile.isBlank()
                || stampedId == null || stampedId.isBlank()) return false;
        String t = templateFile.trim().toLowerCase(java.util.Locale.ROOT);
        String s = stampedId.trim().toLowerCase(java.util.Locale.ROOT);
        return t.equals(s) || (t + ".yml").equals(s) || t.equals(s + ".yml");
    }

    /** Slot satisfaction by name OR by class-loot template identity. */
    public static boolean slotMatches(GearSetDef def, int slot, String candidateName,
                                      String stampedTemplateId) {
        if (slotMatches(def, slot, candidateName)) return true;
        if (def == null || def.classLootFiles().size() != 4) return false;
        return templateMatches(def.classLootFiles().get(slot), stampedTemplateId);
    }

    /** 4-of-4 check over worn names + worn template ids (parallel lists). */
    public static boolean fullSet(GearSetDef def, List<String> wornNamesBySlot,
                                  List<String> wornTemplateIdsBySlot) {
        if (def == null || !def.enabled() || !def.wellFormed()) return false;
        if (wornNamesBySlot == null || wornTemplateIdsBySlot == null) return false;
        for (int slot = 0; slot < 4; slot++) {
            String name = slot < wornNamesBySlot.size() ? wornNamesBySlot.get(slot) : null;
            String id = slot < wornTemplateIdsBySlot.size() ? wornTemplateIdsBySlot.get(slot) : null;
            if (!slotMatches(def, slot, name, id)) return false;
        }
        return true;
    }

    /** True when a worn/held name satisfies one slot of a set. */
    public static boolean slotMatches(GearSetDef def, int slot, String candidateName) {
        if (def == null || slot < 0 || slot >= def.pieceNames().size()) return false;
        String want = baseName(def.pieceNames().get(slot));
        return !want.isEmpty() && want.equals(baseName(candidateName));
    }

    /** How many of the set's 4 slots the worn names satisfy (0-4). */
    public static int matchedPieces(GearSetDef def, List<String> wornNamesBySlot) {
        if (def == null || wornNamesBySlot == null) return 0;
        int matched = 0;
        for (int slot = 0; slot < 4 && slot < wornNamesBySlot.size(); slot++) {
            if (slotMatches(def, slot, wornNamesBySlot.get(slot))) matched++;
        }
        return matched;
    }

    /** §6.1: one threshold, 4 of 4. */
    public static boolean fullSet(GearSetDef def, List<String> wornNamesBySlot) {
        return def != null && def.enabled() && def.wellFormed()
                && matchedPieces(def, wornNamesBySlot) == 4;
    }

    public static double clampFraction(double fraction) {
        if (Double.isNaN(fraction) || fraction < 0.0) return 0.0;
        return Math.min(fraction, MAX_FRACTION);
    }

    /** Type 1, attacker axis: damage x (1 + dealt fraction). */
    public static double boostedDamage(double damage, GearSetDef def) {
        if (damage <= 0.0 || def == null) return damage;
        return damage * (1.0 + clampFraction(def.damageDealtFraction()));
    }

    /** Type 1, defender axis: damage x (1 - taken reduction). */
    public static double reducedDamage(double damage, GearSetDef def) {
        if (damage <= 0.0 || def == null) return damage;
        return damage * (1.0 - clampFraction(def.damageTakenReductionFraction()));
    }

    /** Extra fraction a DAMAGE_MARK adds to hits on a marked target. */
    public static double markedDamage(double damage, double markFraction) {
        if (damage <= 0.0) return damage;
        return damage * (1.0 + clampFraction(markFraction));
    }

    /** Proc gate: fires only when the cooldown has fully elapsed. */
    public static boolean procReady(long lastProcTick, long nowTick, int cooldownTicks) {
        if (cooldownTicks <= 0) return true;
        return nowTick - lastProcTick >= cooldownTicks;
    }
}
