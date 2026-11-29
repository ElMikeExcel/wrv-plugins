import com.winkreyes.exceltdguard.core.FlightDecision;
import com.winkreyes.exceltdguard.core.FlightDecision.Action;
import com.winkreyes.exceltdguard.core.Snapshot;

/** Flight-strip decision truth table (SCOPE section 5 rules 3-4). */
public final class FlightDecisionTest {
    private static Snapshot snap(boolean allowFlight) {
        return new Snapshot(14, 3f, 0f, allowFlight, allowFlight, 0.1f, 1000L, "world", false, false);
    }

    public static void run() {
        System.out.println("FlightDecisionTest:");
        Snapshot hadFlight = snap(true);
        Snapshot noFlight = snap(false);

        // Pre-TD flight restores exactly, in every gamemode, grounded or not.
        Check.eq(Action.RESTORE_EXACT, FlightDecision.decide(hadFlight, "SURVIVAL", false, true), "had flight + survival + ground = restore exact");
        Check.eq(Action.RESTORE_EXACT, FlightDecision.decide(hadFlight, "SURVIVAL", false, false), "had flight + survival + airborne = restore exact (no defer on restore)");
        Check.eq(Action.RESTORE_EXACT, FlightDecision.decide(hadFlight, "CREATIVE", false, true), "had flight + creative = restore exact");
        Check.eq(Action.RESTORE_EXACT, FlightDecision.decide(hadFlight, "SPECTATOR", false, false), "had flight + spectator = restore exact");

        // No pre-TD flight: strip only for survival/adventure without keep-permission.
        Check.eq(Action.STRIP_NOW, FlightDecision.decide(noFlight, "SURVIVAL", false, true), "no flight + survival + ground = strip now");
        Check.eq(Action.STRIP_NOW, FlightDecision.decide(noFlight, "ADVENTURE", false, true), "no flight + adventure + ground = strip now");
        Check.eq(Action.STRIP_DEFERRED, FlightDecision.decide(noFlight, "SURVIVAL", false, false), "no flight + survival + AIRBORNE = strip deferred (no mid-air yank)");
        Check.eq(Action.STRIP_DEFERRED, FlightDecision.decide(noFlight, "ADVENTURE", false, false), "no flight + adventure + airborne = strip deferred");
        Check.eq(Action.LEAVE_FLIGHT, FlightDecision.decide(noFlight, "CREATIVE", false, true), "no flight + creative = leave (vanilla owns flight)");
        Check.eq(Action.LEAVE_FLIGHT, FlightDecision.decide(noFlight, "SPECTATOR", false, false), "no flight + spectator = leave");
        Check.eq(Action.LEAVE_FLIGHT, FlightDecision.decide(noFlight, "SURVIVAL", true, true), "keep-flight permission holder is never stripped");
        Check.eq(Action.LEAVE_FLIGHT, FlightDecision.decide(noFlight, "ADVENTURE", true, false), "keep-flight holder airborne also left alone");
        Check.eq(Action.LEAVE_FLIGHT, FlightDecision.decide(null, "SURVIVAL", false, true), "null snapshot leaves flight");
        Check.eq(Action.LEAVE_FLIGHT, FlightDecision.decide(noFlight, "UNKNOWN_MODE", false, true), "unknown gamemode fails safe (never strips)");

        // Food gate
        Check.ok(FlightDecision.foodRestores("SURVIVAL"), "food restores in survival");
        Check.ok(FlightDecision.foodRestores("ADVENTURE"), "food restores in adventure");
        Check.ok(!FlightDecision.foodRestores("CREATIVE"), "food NOT overwritten in creative");
        Check.ok(!FlightDecision.foodRestores("SPECTATOR"), "food NOT overwritten in spectator");
    }
}
