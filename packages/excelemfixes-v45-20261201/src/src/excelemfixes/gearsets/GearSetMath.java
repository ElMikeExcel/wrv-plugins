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

    /** How many of the set's 4 slots the worn names satisfy (0-4). */
    public static int matchedPieces(GearSetDef def, List<String> wornNamesBySlot) {
        if (def == null || wornNamesBySlot == null) return 0;
        int matched = 0;
        for (int slot = 0; slot < 4 && slot < wornNamesBySlot.size(); slot++) {
            String want = normalize(def.pieceNames().size() > slot ? def.pieceNames().get(slot) : null);
            if (!want.isEmpty() && want.equals(normalize(wornNamesBySlot.get(slot)))) matched++;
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
