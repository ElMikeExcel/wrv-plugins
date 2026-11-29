import com.winkreyes.exceltdguard.core.FlightDecision;
import com.winkreyes.exceltdguard.core.Snapshot;
import com.winkreyes.exceltdguard.core.TDGuardSettings;
import com.winkreyes.exceltdguard.core.TDPredicate;
import com.winkreyes.exceltdguard.core.TransitionLogic;
import com.winkreyes.exceltdguard.core.TransitionLogic.CrossingAction;
import com.winkreyes.exceltdguard.core.TransitionLogic.WorldKind;

/**
 * 0.1.1 session-boundary pins (Marvin Nov 19, Bugs 2 + 3):
 * hub vs session-clone kinds, the kind-classified crossing table,
 * and the entry flight guard decision. The two-match scripted
 * sequence is the Bug 2 proof shape: enter, play a match, quit
 * to the hub (restore fires), play a second match (fresh
 * snapshot), quit again (restore fires again).
 */
public final class SessionBoundaryTest {
    public static void run() {
        System.out.println("SessionBoundaryTest:");
        TDPredicate p = TDGuardSettings.defaults().predicate();

        // Hub vs session-clone kinds
        Check.ok(p.isHubWorld("etd_spawn", "minecraft:etd_spawn"), "hub kind: etd_spawn is the hub");
        Check.ok(!p.isSessionWorld("etd_spawn", "minecraft:etd_spawn"), "hub kind: etd_spawn is NOT a session clone");
        Check.ok(p.isSessionWorld("etd_tutorial_0", "minecraft:etd_tutorial_0"), "session kind: tutorial clone is a session world");
        Check.ok(p.isSessionWorld("etd_focus_0", "minecraft:etd_focus_0"), "session kind: focus clone is a session world");
        Check.ok(!p.isHubWorld("etd_focus_0", "minecraft:etd_focus_0"), "session kind: focus clone is NOT the hub");
        Check.ok(p.isSessionWorld("etd_newfuturelevel_3", null), "session kind: future level clone matches by prefix");
        Check.ok(!p.isHubWorld("world", "minecraft:overworld"), "overworld is neither hub nor session");
        Check.ok(!p.isSessionWorld("world", "minecraft:overworld"), "overworld is not a session world");
        Check.ok(!p.isHubWorld("eternaltd_blueprint_conversion", "minecraft:eternaltd_blueprint_conversion"),
                "scratch world is not the hub");
        Check.ok(!p.isSessionWorld("eternaltd_blueprint_conversion", "minecraft:eternaltd_blueprint_conversion"),
                "scratch world is not a session world");
        Check.ok(!p.isHubWorld(null, null), "null/null is not the hub");
        Check.ok(!p.isSessionWorld(null, null), "null/null is not a session world");

        // Kind-classified crossing table (WorldKind aliases for brevity)
        WorldKind OUT = WorldKind.OUTSIDE;
        WorldKind HUB = WorldKind.HUB;
        WorldKind SES = WorldKind.SESSION;
        Check.eq(CrossingAction.SNAPSHOT, TransitionLogic.onWorldCrossing(OUT, HUB, false), "outside->hub without snapshot snapshots");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(OUT, HUB, true), "outside->hub with snapshot keeps it");
        Check.eq(CrossingAction.SNAPSHOT, TransitionLogic.onWorldCrossing(OUT, SES, false), "outside->session (direct /etd join) snapshots");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(OUT, SES, true), "outside->session with snapshot keeps it");
        Check.eq(CrossingAction.SNAPSHOT, TransitionLogic.onWorldCrossing(HUB, SES, false), "hub->session without snapshot snapshots (session start)");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(HUB, SES, true), "hub->session with snapshot keeps it");
        Check.eq(CrossingAction.RESTORE, TransitionLogic.onWorldCrossing(SES, HUB, true), "BUG 2: session->hub with snapshot RESTORES (match end / /etd quit)");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(SES, HUB, false), "session->hub without snapshot is a noop");
        Check.eq(CrossingAction.RESTORE, TransitionLogic.onWorldCrossing(SES, OUT, true), "session->outside with snapshot restores");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(SES, OUT, false), "session->outside without snapshot is a noop");
        Check.eq(CrossingAction.RESTORE_THEN_SNAPSHOT, TransitionLogic.onWorldCrossing(SES, SES, true),
                "session->session hop restores then re-snapshots");
        Check.eq(CrossingAction.SNAPSHOT, TransitionLogic.onWorldCrossing(SES, SES, false),
                "session->session hop without snapshot snapshots");
        Check.eq(CrossingAction.RESTORE, TransitionLogic.onWorldCrossing(HUB, OUT, true), "hub->outside with snapshot restores");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(HUB, OUT, false), "hub->outside without snapshot is a noop");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(HUB, HUB, true), "hub->hub is a noop");
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(OUT, OUT, false), "outside->outside is a noop");

        // Scripted two-match sequence (the Bug 2 proof shape)
        boolean has = false;
        Check.eq(CrossingAction.SNAPSHOT, TransitionLogic.onWorldCrossing(OUT, HUB, has), "seq: enter hub snapshots");
        has = true;
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(HUB, SES, has), "seq: enter match 1 keeps snapshot");
        Check.eq(CrossingAction.RESTORE, TransitionLogic.onWorldCrossing(SES, HUB, has), "seq: quit match 1 to hub RESTORES food");
        has = false;
        Check.eq(CrossingAction.SNAPSHOT, TransitionLogic.onWorldCrossing(HUB, SES, has), "seq: enter match 2 takes a FRESH snapshot");
        has = true;
        Check.eq(CrossingAction.RESTORE, TransitionLogic.onWorldCrossing(SES, HUB, has), "seq: quit match 2 to hub RESTORES food again");
        has = false;
        Check.eq(CrossingAction.NOOP, TransitionLogic.onWorldCrossing(HUB, OUT, has), "seq: leave hub with no snapshot is a noop");

        // Entry flight guard decision (Bug 3)
        Snapshot noFlight = new Snapshot(20, 5.0f, 0.0f, false, false, 0.1f, 0L, "world", false, false);
        Snapshot hadFlight = new Snapshot(20, 5.0f, 0.0f, true, true, 0.1f, 0L, "world", false, false);
        Check.ok(FlightDecision.suppressOnSessionEntry(noFlight, "SURVIVAL", false),
                "BUG 3: survival player with no pre-entry flight gets the entry guard");
        Check.ok(FlightDecision.suppressOnSessionEntry(noFlight, "ADVENTURE", false),
                "guard applies in adventure too");
        Check.ok(!FlightDecision.suppressOnSessionEntry(noFlight, "CREATIVE", false),
                "guard never applies in creative (vanilla owns flight)");
        Check.ok(!FlightDecision.suppressOnSessionEntry(noFlight, "SPECTATOR", false),
                "guard never applies in spectator");
        Check.ok(!FlightDecision.suppressOnSessionEntry(noFlight, "SURVIVAL", true),
                "guard never applies to a keep-flight permission holder");
        Check.ok(!FlightDecision.suppressOnSessionEntry(hadFlight, "SURVIVAL", false),
                "guard never applies when the player had flight before entry");
        Check.ok(!FlightDecision.suppressOnSessionEntry(null, "SURVIVAL", false),
                "guard never applies without a snapshot");
        Check.ok(!FlightDecision.suppressOnSessionEntry(noFlight, "UNKNOWN", false),
                "guard never applies for an unknown gamemode (fail safe)");
    }
}
