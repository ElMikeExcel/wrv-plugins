import exceltestmode.TestModeMath;

/**
 * Plain-JVM suite for the v4 downed block: the pure cap
 * math (TestModeMath.downedSafeCap / combinedCap /
 * wouldTriggerDowned) plus hit-sequence simulations that
 * settle each hit EXACTLY as the handlers do — cap from
 * the production functions, base rescaled through
 * scaledBaseDamage, the settled final re-derived through
 * the event's own final/base ratio. The simulation's
 * settled number is the handler's FIRST-pass number; the
 * handler's settle pass only tightens it further, so a
 * no-trigger verdict here is conservative.
 *
 * The trigger under test is ExcelDowned's own, verified
 * against the live 1.0.5 jar: a standing player is
 * downed when the event's final damage >= their current
 * health (absorption not counted). The handler-side
 * gates the simulation models as booleans — listed
 * (the GainGate.isTestPlayer predicate) and the
 * block-downed toggle — are the handler's own first two
 * checks; the Bukkit wiring (HIGH before ExcelDowned's
 * HIGHEST) is exercised on the rig, as in v2/v3.
 */
public final class DownedBlockTest {

    private static final double FLOOR = 2.0;

    /** Settles one hit the way applyClamp does (first pass). */
    private static double settle(boolean listed, boolean block,
                                 double health, double absorption,
                                 double base, double fin) {
        if (!listed) return fin;
        double cap = block
                ? TestModeMath.combinedCap(health, absorption, FLOOR)
                : TestModeMath.allowedDamage(health, absorption, FLOOR);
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
        System.out.println("DownedBlockTest:");

        // ---- the mirrored trigger (ExcelDowned's lethal test)
        Check.ok(TestModeMath.wouldTriggerDowned(20.0, 20.0), "trigger: final == health downs (equality)");
        Check.ok(TestModeMath.wouldTriggerDowned(2.0, 2.0), "trigger: at the floor, a 2.0 hit downs");
        Check.ok(!TestModeMath.wouldTriggerDowned(20.0, 19.999999), "trigger: a hair below health does not down");
        Check.ok(!TestModeMath.wouldTriggerDowned(2.0, 0.0), "trigger: a 0-damage hit never downs");
        Check.ok(!TestModeMath.wouldTriggerDowned(2.0, Double.NaN), "trigger: NaN never downs");
        Check.ok(!TestModeMath.wouldTriggerDowned(0.0, 5.0), "trigger: no health, no downing test");

        // ---- the downed-safe cap
        Check.close(1.999999, TestModeMath.downedSafeCap(2.0), "cap: health 2.0 -> 1.999999");
        Check.close(19.999999, TestModeMath.downedSafeCap(20.0), "cap: health 20 -> 19.999999");
        Check.ok(TestModeMath.downedSafeCap(2.0) < 2.0, "cap: strictly below health");
        Check.close(0.0, TestModeMath.downedSafeCap(0.0), "cap: health 0 -> 0");
        Check.close(0.0, TestModeMath.downedSafeCap(Double.NaN), "cap: NaN health -> 0");

        // ---- combined cap: v3 parity where the floor binds,
        //      the downed cap binds only at Downed's trigger
        Check.close(18.0, TestModeMath.combinedCap(20.0, 0.0, FLOOR), "combined: 20hp no absorption -> floor allowance 18 (v3 parity)");
        Check.close(3.0, TestModeMath.combinedCap(5.0, 0.0, FLOOR), "combined: 5hp -> floor allowance 3 (v3 parity)");
        Check.close(0.0, TestModeMath.combinedCap(2.0, 0.0, FLOOR), "combined: at the floor -> 0");
        Check.close(1.999999, TestModeMath.combinedCap(2.0, 10.0, FLOOR), "combined: at the floor with absorption -> downed cap binds");

        // ---- the mauling at the floor: repeated hits, listed, block on
        {
            double health = 2.0, absorption = 0.0;
            for (int i = 1; i <= 5; i++) {
                double settled = settle(true, true, health, absorption, 5.0, 5.0);
                Check.close(0.0, settled, "mauling hit " + i + ": settled 0 at the floor");
                Check.ok(!TestModeMath.wouldTriggerDowned(health, settled),
                        "mauling hit " + i + ": Downed's test is false");
                double[] pool = spend(health, absorption, settled);
                health = pool[0]; absorption = pool[1];
            }
            Check.close(2.0, health, "mauling: health never leaves the floor");
        }

        // ---- crossing hit + a follow-up in the same tick
        {
            double settled = settle(true, true, 20.0, 0.0, 100.0, 100.0);
            Check.close(18.0, settled, "crossing: the lethal hit settles at the floor allowance");
            Check.ok(!TestModeMath.wouldTriggerDowned(20.0, settled), "crossing: no downing on the crossing hit");
            double health = 20.0 - settled;
            Check.close(2.0, health, "crossing: health lands exactly on the floor");
            double followUp = settle(true, true, health, 0.0, 7.0, 7.0);
            Check.close(0.0, followUp, "same-tick follow-up: settled 0");
            Check.ok(!TestModeMath.wouldTriggerDowned(health, followUp), "same-tick follow-up: no downing");
        }

        // ---- the absorption corner: the v3 hole, in numbers, then closed
        {
            double v3Settled = TestModeMath.allowedDamage(2.0, 10.0, FLOOR);
            Check.close(10.0, v3Settled, "hole: v3's pool allowance at the floor with absorption is 10");
            Check.ok(TestModeMath.wouldTriggerDowned(2.0, v3Settled),
                    "hole: that number satisfies Downed's test (v3 would down)");
            double health = 2.0, absorption = 10.0;
            for (int i = 1; i <= 3; i++) {
                double settled = settle(true, true, health, absorption, 11.0, 11.0);
                Check.close(1.999999, settled, "absorption mauling hit " + i + ": settled at the downed cap");
                Check.ok(!TestModeMath.wouldTriggerDowned(health, settled),
                        "absorption mauling hit " + i + ": Downed's test is false");
                double[] pool = spend(health, absorption, settled);
                health = pool[0]; absorption = pool[1];
            }
            Check.close(2.0, health, "absorption mauling: health stays on the floor");
            Check.near(4.000003, absorption, 1e-6, "absorption mauling: absorption spent by the capped hits only");
        }

        // ---- non-test players are untouched: the clamp never runs
        {
            double settled = settle(false, true, 20.0, 0.0, 25.0, 25.0);
            Check.close(25.0, settled, "unlisted: a lethal hit settles unclamped");
            Check.ok(TestModeMath.wouldTriggerDowned(20.0, settled),
                    "unlisted: Downed's test passes — stock downing proceeds");
            double small = settle(false, true, 20.0, 0.0, 5.0, 5.0);
            Check.close(5.0, small, "unlisted: an ordinary hit settles as stock");
        }

        // ---- toggled off mid-combat: stock behavior the moment it is off
        {
            double settled = settle(true, true, 20.0, 0.0, 100.0, 100.0);
            Check.ok(!TestModeMath.wouldTriggerDowned(20.0, settled), "toggle: listed hit is pre-empted");
            double health = 20.0 - settled;
            double off = settle(false, true, health, 0.0, 7.0, 7.0);
            Check.close(7.0, off, "toggle: the first hit after OFF settles unclamped");
            Check.ok(TestModeMath.wouldTriggerDowned(health, off),
                    "toggle: OFF means Downed downs as stock");
            double backOn = settle(true, true, 2.0, 0.0, 7.0, 7.0);
            Check.close(0.0, backOn, "toggle: back ON at the floor, the next hit settles 0");
            Check.ok(!TestModeMath.wouldTriggerDowned(2.0, backOn), "toggle: back ON, no downing");
        }

        // ---- block-downed off restores exact v3 behavior (the hole included)
        {
            double settled = settle(true, false, 2.0, 10.0, 11.0, 11.0);
            Check.close(10.0, settled, "block off: the absorption corner settles at v3's allowance");
            Check.ok(TestModeMath.wouldTriggerDowned(2.0, settled),
                    "block off: Downed's test passes — v3 behavior by the operator's choice");
            double floorHit = settle(true, false, 20.0, 0.0, 100.0, 100.0);
            Check.close(18.0, floorHit, "block off: the plain floor clamp is v3's exactly");
        }
    }
}
