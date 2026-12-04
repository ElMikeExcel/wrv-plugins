import excelemfixes.mount.core.SettlePolicy;

/**
 * Settle policy (ExcelEMFixes v40, summon-mount): the
 * ride-in settle protects until landing instead of for one
 * fixed 120-tick dose. Pins the altitude case from the v38
 * self-test (a ~25-block descent outlasted the old dose;
 * real flight heights of 40-80 blocks would have been
 * lethal), the grounded-at-crossing control case, and the
 * config sanitizers.
 */
public final class MountSettleTest {

    public static void run() {
        // ---- the altitude case: a long descent stays
        // protected for its whole length, however long.
        // Simulate watcher ticks at the default cadence for
        // a 5-minute descent (far beyond any real fall):
        // every airborne tick reapplies, none finishes.
        int refresh = SettlePolicy.DEFAULT_REFRESH_TICKS;
        boolean alwaysApplied = true;
        boolean neverFinished = true;
        for (int elapsed = 0; elapsed <= 6000; elapsed += refresh) {
            if (!SettlePolicy.shouldApply(true, elapsed,
                    SettlePolicy.DEFAULT_MAX_TICKS)) {
                alwaysApplied = false;
            }
            if (SettlePolicy.isFinished(true, true, elapsed,
                    SettlePolicy.DEFAULT_GRACE_TICKS,
                    SettlePolicy.DEFAULT_MAX_TICKS)) {
                neverFinished = false;
            }
        }
        Check.ok(alwaysApplied,
                "settle: every airborne tick reapplies Slow Falling");
        Check.ok(neverFinished,
                "settle: an airborne watch never finishes mid-descent");
        Check.ok(SettlePolicy.EFFECT_TICKS > refresh,
                "settle: effect duration outlasts the refresh cadence"
                        + " (no gap between applications)");

        // The old fixed dose would have ended at 120 ticks;
        // the policy is still applying long past it.
        Check.ok(SettlePolicy.shouldApply(true, 1000,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: still applying at 1000 ticks (old dose died at 120)");

        // ---- landing ends the watch
        Check.ok(SettlePolicy.isFinished(false, true, 300,
                        SettlePolicy.DEFAULT_GRACE_TICKS,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: grounded after being airborne = landed, watch ends");
        Check.ok(!SettlePolicy.shouldApply(false, 300,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: no effect applied while grounded");

        // ---- the control case: grounded at the crossing
        // instant. The watch stays armed through the grace
        // window, so a fall beginning inside it is covered;
        // it retires once the window passes with the player
        // never leaving the ground.
        Check.ok(!SettlePolicy.isFinished(false, false, 100,
                        SettlePolicy.DEFAULT_GRACE_TICKS,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: grounded inside grace window stays armed");
        Check.ok(SettlePolicy.shouldApply(true, 150,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: a fall starting inside the grace window is covered");
        Check.ok(SettlePolicy.isFinished(false, false,
                        SettlePolicy.DEFAULT_GRACE_TICKS,
                        SettlePolicy.DEFAULT_GRACE_TICKS,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: grace window passed, never airborne = watch retires");

        // ---- the hard bound is a bound, not the mechanism
        Check.ok(SettlePolicy.isFinished(true, true,
                        SettlePolicy.DEFAULT_MAX_TICKS + 1,
                        SettlePolicy.DEFAULT_GRACE_TICKS,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: past the hard max the watch ends even airborne");
        Check.ok(!SettlePolicy.shouldApply(true,
                        SettlePolicy.DEFAULT_MAX_TICKS + 1,
                        SettlePolicy.DEFAULT_MAX_TICKS),
                "settle: no application past the hard max");

        // ---- config sanitizers
        Check.eq(SettlePolicy.DEFAULT_REFRESH_TICKS,
                SettlePolicy.refreshTicks(0),
                "settle: refresh 0 falls back to the default");
        Check.eq(100, SettlePolicy.refreshTicks(9999),
                "settle: refresh is capped at 100 ticks");
        Check.eq(10, SettlePolicy.refreshTicks(10),
                "settle: a sane refresh passes through");
        Check.eq(SettlePolicy.DEFAULT_MAX_TICKS,
                SettlePolicy.maxTicks(0),
                "settle: max-seconds 0 falls back to the default");
        Check.eq(600, SettlePolicy.maxTicks(30),
                "settle: max-seconds converts to ticks");
        Check.eq(72000, SettlePolicy.maxTicks(99999),
                "settle: max-seconds is capped at one hour");
        Check.eq(SettlePolicy.DEFAULT_GRACE_TICKS,
                SettlePolicy.graceTicks(-1),
                "settle: negative grace falls back to the default");
        Check.eq(0, SettlePolicy.graceTicks(0),
                "settle: grace 0 is honored (watch only a live descent)");
    }
}
