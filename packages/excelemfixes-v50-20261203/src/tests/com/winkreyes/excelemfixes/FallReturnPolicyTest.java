import excelemfixes.fallreturn.FallReturnPolicy;

/**
 * Fall-return policy (v41): an elite in combat far below its
 * placement point, stranded and unreached, is returned; every
 * other shape is left alone.
 */
public final class FallReturnPolicyTest {

    private static final FallReturnPolicy.Settings S = new FallReturnPolicy.Settings(
            6.0,    // y-drop-threshold
            3000L,  // sustain-millis
            2.5,    // drift-allowance
            6.0,    // player-near-radius (bridge-side)
            10000L, // cooldown-millis
            5,      // max-returns-per-fight
            30000L, // fight-reset-millis
            2.0);   // void-margin

    private static FallReturnPolicy.Input in(boolean eligible, boolean combat, boolean below,
                                             boolean voidBand, boolean near, double x, double z) {
        return new FallReturnPolicy.Input(eligible, combat, below, voidBand, near, x, z);
    }

    private static FallReturnPolicy.Input stranded(double x, double z) {
        return in(true, true, true, false, false, x, z);
    }

    public static void run() {
        System.out.println("FallReturnPolicyTest");

        // Statics: the drop and the void band.
        Check.ok(FallReturnPolicy.isBelow(23.0, 16.0, 6.0), "specimen drop 23->16 is below at threshold 6");
        Check.ok(FallReturnPolicy.isBelow(23.0, 17.0, 6.0), "drop exactly at threshold counts");
        Check.ok(!FallReturnPolicy.isBelow(23.0, 17.5, 6.0), "drop under threshold does not count");
        Check.ok(!FallReturnPolicy.isBelow(23.0, 30.0, 6.0), "above the anchor is never below");
        Check.ok(FallReturnPolicy.inVoidBand(-62.0, -64.0, 2.0), "at minY+margin is the void band");
        Check.ok(!FallReturnPolicy.inVoidBand(-61.9, -64.0, 2.0), "above minY+margin is not");
        Check.close(5.0, FallReturnPolicy.drift(0, 0, 3, 4), "drift is horizontal distance");

        // Not below: nothing, ever.
        FallReturnPolicy.Tracker t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, true, false, false, false, 0, 0), S, 0L), "not below: no action");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, true, false, false, false, 0, 0), S, 100000L), "not below: still no action");

        // Below but not in combat (a wandering elite): nothing.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, false, true, false, false, 0, 0), S, 0L), "wandering elite below: no action");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, false, true, false, false, 0, 0), S, 100000L), "wandering elite below: never fires");

        // Below but not eligible (flying kind / excluded / out of scope): nothing.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(false, true, true, false, false, 0, 0), S, 0L), "ineligible below: no action");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(false, true, true, false, false, 0, 0), S, 100000L), "ineligible below: never fires");

        // The specimen shape: below, in combat, stranded — the
        // window must mature before the return fires.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(10, 10), S, 0L), "first sight below: window starts");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(10, 10), S, 2999L), "inside sustain: no return yet");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(10, 10), S, 3000L), "sustain reached: RETURN");

        // Rising back above the threshold mid-window resets it.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 0L), "window starts");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, true, false, false, false, 0, 0), S, 2000L), "back above threshold: window resets");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 2500L), "below again: new window");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 5499L), "new window not yet mature");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(0, 0), S, 5500L), "new window matures: RETURN");

        // Drift beyond the allowance restarts the window (it is
        // navigating — a designed descent, a pacing boss).
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 0L), "window starts at origin");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(3, 0), S, 2900L), "drift 3 > 2.5: window restarts");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(3, 0), S, 5899L), "restarted window not yet mature");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(3, 0), S, 5900L), "restarted window matures: RETURN");
        // Drift within the allowance does not restart it.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 0L), "window starts");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(1, 1), S, 3000L), "small shuffle inside allowance: RETURN on time");

        // A player nearby holds the return (the fight is
        // reachable where it stands); when they leave, the
        // already-mature window fires.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 0L), "window starts");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, true, true, false, true, 0, 0), S, 3000L), "player near at maturity: held");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, true, true, false, true, 0, 0), S, 9000L), "player still near: still held");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(0, 0), S, 9500L), "player gone, still stranded: RETURN");

        // The void band returns at once — no sustain window.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.RETURN,
                t.poll(in(true, true, true, true, false, 0, 0), S, 0L), "void band: immediate RETURN");

        // Cooldown after a return.
        t = new FallReturnPolicy.Tracker();
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 0L), "window starts");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(0, 0), S, 3000L), "first return fires");
        t.onReturned(S, 3000L);
        Check.eq(1, t.returnsUsed(), "one return counted");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 3500L), "cooldown: window does not even start");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, 13000L), "cooldown over: window starts");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(0, 0), S, 16000L), "second return after cooldown + sustain");

        // The per-fight cap: after max returns, never again this
        // fight — the module does not fight a designed mechanic.
        t = new FallReturnPolicy.Tracker();
        long now = 0L;
        for (int i = 0; i < 5; i++) {
            Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, now), "cap run " + i + ": window");
            Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(0, 0), S, now + 3000L), "cap run " + i + ": return");
            t.onReturned(S, now + 3000L);
            now += 3000L + 10000L;
        }
        Check.ok(t.isCapped(S), "capped after 5 returns");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, now), "capped: window does not fire");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, now + 60000L), "capped: never fires again this fight");

        // Out of combat for the reset span: a fresh fight gets a
        // fresh budget.
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, false, false, false, false, 0, 0), S, now + 60000L), "out of combat: reset timer starts");
        Check.eq(FallReturnPolicy.Action.NONE,
                t.poll(in(true, false, false, false, false, 0, 0), S, now + 90000L), "out of combat 30s: budget resets");
        Check.eq(0, t.returnsUsed(), "returns counter reset for the new fight");
        Check.eq(FallReturnPolicy.Action.NONE, t.poll(stranded(0, 0), S, now + 90000L), "new fight: window starts");
        Check.eq(FallReturnPolicy.Action.RETURN, t.poll(stranded(0, 0), S, now + 93000L), "new fight: return fires again");
    }
}
