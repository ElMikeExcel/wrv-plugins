package exceltestmode;

/**
 * Pure math for the test-mode module. No Bukkit or EliteMobs
 * types, so the whole class is unit-testable on a plain JVM.
 *
 * The module's one idea: a listed test player takes FULL
 * damage — the hit is never scaled, never cancelled — except
 * that the portion of a hit which would carry them below the
 * configured health floor is trimmed, so the hit lands them
 * exactly ON the floor. The numbers here are that trim:
 *
 *  - the victim's damage pool is health + absorption
 *    (absorption hearts are spent before health, so a hit
 *    eats the pool in that order and health after the hit
 *    is pool - damage whenever the hit outlasts absorption);
 *  - the damage the victim may still take is pool - floor;
 *  - a hit whose final damage fits inside that allowance
 *    passes completely untouched;
 *  - a hit that would break the floor is cut back to the
 *    allowance, expressed on the event's BASE damage through
 *    the event's own final/base ratio, so the event's
 *    modifier chain (armour, resistance, blocking) settles
 *    at the allowance rather than at a hand-computed number.
 *
 * The floor is in health points (2.0 = one heart). The
 * sanitizer only rejects values that cannot be a tuning
 * choice: non-positive (a floor of 0 is death itself — the
 * module would do nothing), non-finite, or above the cap
 * (a floor above any sane health pool would silently zero
 * every hit, which is god mode, not a test floor).
 */
public final class TestModeMath {

    private TestModeMath() {}

    /** Shipped default floor: 2.0 HP = one heart. */
    public static final double DEFAULT_FLOOR_HP = 2.0;

    /** Highest floor the sanitizer accepts (see class doc). */
    public static final double MAX_FLOOR_HP = 100.0;

    /** Sanitizes the configured floor (see class doc). */
    public static double sanitizeFloor(double floorHp) {
        if (!Double.isFinite(floorHp) || floorHp <= 0.0
                || floorHp > MAX_FLOOR_HP) {
            return DEFAULT_FLOOR_HP;
        }
        return floorHp;
    }

    /**
     * The damage the victim may still take before the hit
     * would break the floor: (health + absorption) - floor,
     * never negative. A victim already at or below the floor
     * may take 0 — further hits land as 0-damage events.
     */
    public static double allowedDamage(double health, double absorption,
                                       double floorHp) {
        double pool = health + Math.max(0.0, absorption);
        return Math.max(0.0, pool - sanitizeFloor(floorHp));
    }

    /**
     * True when a hit of the given FINAL damage would take
     * the victim below the floor. Non-positive or non-finite
     * damage never breaks the floor (nothing to trim).
     * Landing exactly ON the floor is not breaking it.
     */
    public static boolean wouldBreakFloor(double health, double absorption,
                                          double finalDamage, double floorHp) {
        if (!Double.isFinite(finalDamage) || finalDamage <= 0.0) {
            return false;
        }
        double pool = health + Math.max(0.0, absorption);
        return pool - finalDamage < sanitizeFloor(floorHp);
    }

    /**
     * The new BASE damage that makes the event's final damage
     * settle at allowedFinal, preserving the event's own
     * final/base ratio (the modifier chain's pricing). When
     * the allowance covers the whole hit, the base passes
     * untouched; when the allowance is 0, the base becomes 0
     * (the event still fires — nothing is ever cancelled).
     */
    public static double scaledBaseDamage(double baseDamage, double finalDamage,
                                          double allowedFinal) {
        if (!Double.isFinite(baseDamage) || !Double.isFinite(finalDamage)
                || finalDamage <= 0.0) {
            return baseDamage;
        }
        if (allowedFinal <= 0.0) return 0.0;
        if (allowedFinal >= finalDamage) return baseDamage;
        return baseDamage * (allowedFinal / finalDamage);
    }

    // ------------------------------------------------------------------
    // v4 — the ExcelDowned pre-emption cap
    // ------------------------------------------------------------------

    /**
     * The margin kept below the victim's health by the
     * downed-safe cap: ~6 orders of magnitude above the
     * rescale's floating-point noise (the handler's settle
     * pass re-checks the settled number against the cap)
     * and ~6 orders below any real damage quantum, so the
     * cap is never the number a proof measures — it only
     * ever binds where ExcelDowned's trigger would.
     */
    public static final double DOWNED_EPSILON = 1.0e-6;

    /**
     * ExcelDowned's lethal test, mirrored exactly (its
     * FixPolicy.entersDowned receives this as the `lethal`
     * input, verified against the live 1.0.5 jar): a
     * standing player is downed when the event's FINAL
     * damage is greater than or equal to their CURRENT
     * health. Absorption is NOT counted — the test is
     * blind to absorption hearts, which is precisely the
     * corner the floor alone cannot cover (see
     * combinedCap).
     */
    public static boolean wouldTriggerDowned(double health, double finalDamage) {
        return Double.isFinite(finalDamage) && health > 0.0
                && finalDamage >= health;
    }

    /**
     * The largest final damage that cannot satisfy
     * ExcelDowned's lethal test against a victim at the
     * given health: health minus DOWNED_EPSILON, never
     * negative. A hit settled at or below this number
     * leaves the test false no matter when it is read.
     */
    public static double downedSafeCap(double health) {
        if (!Double.isFinite(health) || health <= 0.0) return 0.0;
        return Math.max(0.0, health - DOWNED_EPSILON);
    }

    /**
     * The v4 clamp allowance: the v3 floor allowance and
     * the downed-safe cap, whichever is tighter. Above the
     * floor with no absorption the floor allowance is the
     * tighter of the two and behavior is v3's exactly; the
     * downed-safe cap binds only where ExcelDowned would
     * otherwise trigger — a victim at the floor taking
     * further hits, and the absorption corner (a victim
     * whose pool would absorb a hit whole while the hit
     * still meets or exceeds their bare health).
     */
    public static double combinedCap(double health, double absorption,
                                     double floorHp) {
        return Math.min(allowedDamage(health, absorption, floorHp),
                downedSafeCap(health));
    }

    // ------------------------------------------------------------------
    // v5 — floor enforcement (a listed player never SITS below the floor)
    // ------------------------------------------------------------------

    /**
     * True when a living victim's bare health is below the
     * floor. Absorption does not count here: absorption is a
     * buffer spent before health, and the Nov 28, 2026 death
     * was a player whose HEALTH sat at ~1 HP under a 2.0
     * floor for three minutes — the pool view (health +
     * absorption) would have called some of that state fine
     * while any bypassed hit could kill him. Enforcement is
     * priced on health alone, deliberately.
     */
    public static boolean isBelowFloor(double health, double floorHp) {
        return Double.isFinite(health) && health > 0.0
                && health < sanitizeFloor(floorHp);
    }

    /**
     * The health the enforcer sets for a below-floor victim:
     * exactly the floor. Returns the current health unchanged
     * when no lift applies (dead, at/above the floor, or a
     * non-finite reading), so callers can compare and log
     * only real lifts.
     */
    public static double enforcementTarget(double health, double floorHp) {
        return isBelowFloor(health, floorHp) ? sanitizeFloor(floorHp) : health;
    }
}
