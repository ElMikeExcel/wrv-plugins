import exceltestmode.TestModeMath;

/**
 * Plain-JVM suite for the v5 floor fix: the enforcement
 * math (isBelowFloor / enforcementTarget) plus hit-sequence
 * simulations of the THREE-pass clamp (HIGH, HIGHEST,
 * MONITOR) exactly as the handlers settle a hit — cap from
 * the production functions, base rescaled through
 * scaledBaseDamage, settled final re-derived through the
 * event's own final/base ratio, with a hostile post-HIGHEST
 * change modelled between the HIGHEST and MONITOR passes.
 *
 * The scenarios are the Nov 28, 2026 death, decomposed:
 * (a) listed while already below the floor, then hit;
 * (b) a hit raised back up after HIGHEST (the last-word
 * hole); (c) an event cancelled before HIGH and
 * un-cancelled at HIGHEST (the ignoreCancelled hole);
 * (d) the mauling at the floor, three passes deep;
 * (e) enforcement lifting the below-floor player before
 * any hit arrives (the enforcer's half of the fix).
 */
public final class FloorGuardTest {

    private static final double FLOOR = 2.0;

    /** One clamp pass, exactly as applyClamp settles it. */
    private static double pass(double health, double absorption,
                               double base, double fin) {
        double cap = TestModeMath.combinedCap(health, absorption, FLOOR);
        if (fin <= cap) return fin;
        double newBase = TestModeMath.scaledBaseDamage(base, fin, cap);
        return newBase * (fin / base);
    }

    /** Spends a settled hit against the pool: absorption first. */
    private static double[] spend(double health, double absorption, double settled) {
        double fromAbs = Math.min(absorption, settled);
        return new double[]{health - (settled - fromAbs), absorption - fromAbs};
    }

    public static void run() {
        System.out.println("FloorGuardTest:");

        // --- enforcement math ---
        Check.isTrue("below floor: 1.0 < 2.0",
                TestModeMath.isBelowFloor(1.0, FLOOR));
        Check.isTrue("below floor: 0.24 < 2.0 (the Nov 28 low)",
                TestModeMath.isBelowFloor(0.24, FLOOR));
        Check.isTrue("at floor is not below",
                !TestModeMath.isBelowFloor(2.0, FLOOR));
        Check.isTrue("above floor is not below",
                !TestModeMath.isBelowFloor(7.5, FLOOR));
        Check.isTrue("dead is not below (no resurrection)",
                !TestModeMath.isBelowFloor(0.0, FLOOR));
        Check.eq("enforcement target lifts 1.0 to the floor",
                2.0, TestModeMath.enforcementTarget(1.0, FLOOR));
        Check.eq("enforcement target lifts 0.24 to the floor",
                2.0, TestModeMath.enforcementTarget(0.24, FLOOR));
        Check.eq("enforcement target leaves 2.0 alone",
                2.0, TestModeMath.enforcementTarget(2.0, FLOOR));
        Check.eq("enforcement target leaves 20 alone",
                20.0, TestModeMath.enforcementTarget(20.0, FLOOR));
        Check.eq("enforcement target leaves 0 (dead) alone",
                0.0, TestModeMath.enforcementTarget(0.0, FLOOR));

        // --- (a) listed below the floor, ordinary hit, 3 passes ---
        {
            double health = 1.0, abs = 0.0;
            double fin = pass(health, abs, 3.57, 3.57);   // HIGH
            fin = pass(health, abs, 3.57, fin);           // HIGHEST
            fin = pass(health, abs, 3.57, fin);           // MONITOR
            Check.eq("below-floor hit settles 0 (cap is 0)", 0.0, fin);
            double[] after = spend(health, abs, fin);
            Check.eq("below-floor player survives the hit", 1.0, after[0]);
        }

        // --- (b) post-HIGHEST raise: the last-word hole ---
        {
            double health = 2.0, abs = 0.0;
            double fin = pass(health, abs, 3.57, 3.57);   // HIGH -> 0
            fin = pass(health, abs, 3.57, fin);           // HIGHEST -> 0
            fin = 3.57; // hostile: a post-HIGHEST hand restores the hit
            Check.isTrue("v4 (no MONITOR pass) dies here",
                    fin >= health);
            fin = pass(health, abs, 3.57, fin);           // MONITOR (v5)
            Check.eq("MONITOR pass re-trims the raised hit", 0.0, fin);
            double[] after = spend(health, abs, fin);
            Check.eq("player at the floor survives (b)", 2.0, after[0]);
        }

        // --- (c) cancelled before HIGH, un-cancelled at HIGHEST ---
        {
            // v4 shape: HIGH and HIGHEST both ignoreCancelled, the
            // event is cancelled at both, un-cancels after HIGHEST,
            // applies in full. v5 shape: passes check isCancelled at
            // their own moment; the MONITOR pass sees it live.
            double health = 2.0, abs = 0.0;
            double finV4 = 3.57; // never clamped under v4
            Check.isTrue("v4 shape: un-clamped hit is lethal at the floor",
                    finV4 >= health);
            double fin = pass(health, abs, 3.57, 3.57);   // MONITOR (v5)
            Check.eq("v5 MONITOR pass clamps the un-cancelled hit", 0.0, fin);
        }

        // --- (d) mauling at the floor, three passes, five hits ---
        {
            double health = 2.0, abs = 0.0;
            for (int i = 0; i < 5; i++) {
                double fin = pass(health, abs, 3.57, 3.57);
                fin = pass(health, abs, 3.57, fin);
                fin = pass(health, abs, 3.57, fin);
                double[] after = spend(health, abs, fin);
                health = after[0]; abs = after[1];
            }
            Check.eq("mauling at the floor: health pinned", 2.0, health);
        }

        // --- (e) the Nov 28 sequence, whole ---
        {
            // Mauled BEFORE listing (stock behavior, no clamp):
            double health = 20.0, abs = 0.0;
            double[] hits = {3.57, 3.57, 3.57, 3.57, 3.57, 1.07, 0.93};
            for (double h : hits) {
                double[] after = spend(health, abs, h);
                health = after[0]; abs = after[1];
            }
            Check.isTrue("pre-listing mauling leaves him below the floor",
                    health < FLOOR && health > 0.0);
            // Listed: the enforcer lifts him before any new hit.
            health = TestModeMath.enforcementTarget(health, FLOOR);
            Check.eq("enforcer lifts the newly listed player to the floor",
                    2.0, health);
            // The 18:03 hit arrives; three passes settle it.
            double fin = pass(health, abs, 3.57, 3.57);
            fin = pass(health, abs, 3.57, fin);
            fin = 3.57; // even if a post-HIGHEST hand restores it
            fin = pass(health, abs, 3.57, fin);
            double[] after = spend(health, abs, fin);
            Check.eq("the Nov 28 killing hit, replayed under v5: survives at the floor",
                    2.0, after[0]);
        }

        // --- crossing hit from full health still lands ON the floor ---
        {
            double health = 20.0, abs = 0.0;
            double fin = pass(health, abs, 25.0, 25.0);
            fin = pass(health, abs, 25.0, fin);
            fin = pass(health, abs, 25.0, fin);
            double[] after = spend(health, abs, fin);
            Check.eq("crossing hit lands exactly on the floor", 2.0, after[0]);
        }
    }
}
