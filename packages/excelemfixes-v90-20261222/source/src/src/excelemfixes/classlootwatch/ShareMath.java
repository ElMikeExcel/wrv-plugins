package excelemfixes.classlootwatch;

import java.util.Locale;

/**
 * The class-loot contribution gate, computed exactly as EliteMobs
 * 10.9.29 computes it in ClassLootCoverage.dropLoot:
 *
 * <pre>  recordedDamage / encounterMaxHealth >= gateShare</pre>
 *
 * (EM hardcodes gateShare = 0.1; here it is config-driven so the
 * logged verdict can follow EM if EM ever changes its rule.)
 *
 * Pure Java, no Bukkit or EliteMobs types, so it is unit-tested
 * headless. A missing, zero, negative or non-finite denominator is
 * never guessed: the share is reported as unavailable and the
 * verdict as UNKNOWN.
 */
public final class ShareMath {

    /** Gate verdict for one damager. */
    public enum Verdict { PASS, FAIL, UNKNOWN }

    /** Result for one damager. {@code share} is NaN when unavailable. */
    public record Result(double share, Verdict verdict) {
        public boolean shareAvailable() {
            return !Double.isNaN(share);
        }
    }

    private ShareMath() {}

    /** True when {@code encounterMax} can serve as the gate's denominator. */
    public static boolean usableDenominator(Double encounterMax) {
        return encounterMax != null
                && !encounterMax.isNaN()
                && !encounterMax.isInfinite()
                && encounterMax > 0.0;
    }

    /**
     * Share and verdict for one damager. Same double arithmetic and
     * the same {@code >=} comparison as EliteMobs.
     */
    public static Result evaluate(Double recordedDamage, Double encounterMax, double gateShare) {
        if (!usableDenominator(encounterMax)
                || recordedDamage == null
                || recordedDamage.isNaN()
                || recordedDamage.isInfinite()) {
            return new Result(Double.NaN, Verdict.UNKNOWN);
        }
        double share = recordedDamage / encounterMax;
        return new Result(share, share >= gateShare ? Verdict.PASS : Verdict.FAIL);
    }

    /**
     * A share (0..1) as a percentage a person can read. Ordinary
     * shares get 2 decimals ("9.00%"); tiny shares (a few hits on a
     * huge boss) keep their magnitude in scientific form
     * ("1.67e-07%") instead of collapsing to "0.00%".
     */
    public static String percent(double share) {
        if (Double.isNaN(share)) return "unavailable";
        double pct = share * 100.0;
        if (pct == 0.0) return "0%";
        if (Math.abs(pct) >= 0.01) return String.format(Locale.ROOT, "%.2f%%", pct);
        return String.format(Locale.ROOT, "%.2e%%", pct);
    }

    /** A health or damage amount with thousands separators, 2 decimals. */
    public static String amount(Double value) {
        if (value == null || value.isNaN()) return "unavailable";
        if (value.isInfinite()) return value > 0 ? "infinite" : "-infinite";
        return String.format(Locale.ROOT, "%,.2f", value);
    }
}
