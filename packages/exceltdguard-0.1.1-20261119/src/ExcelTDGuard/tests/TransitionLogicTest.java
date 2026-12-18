import com.winkreyes.exceltdguard.core.TransitionLogic;
import com.winkreyes.exceltdguard.core.TransitionLogic.Crossing;
import com.winkreyes.exceltdguard.core.TransitionLogic.JoinAction;
import com.winkreyes.exceltdguard.core.TransitionLogic.RespawnAction;
import com.winkreyes.exceltdguard.core.TransitionLogic.SweepAction;

/** Transition state machine pins (SCOPE sections 3c, 5.2, 5.5, 6). */
public final class TransitionLogicTest {
    public static void run() {
        System.out.println("TransitionLogicTest:");
        // Crossings
        Check.eq(Crossing.SNAPSHOT, TransitionLogic.onCrossing(false, true, false), "non-TD->TD without snapshot snapshots");
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(false, true, true), "re-entry keeps ORIGINAL snapshot (disconnect residue)");
        Check.eq(Crossing.RESTORE, TransitionLogic.onCrossing(true, false, true), "TD->non-TD with snapshot restores");
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(true, false, false), "TD->non-TD without snapshot is a noop");
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(true, true, true), "LEGACY 0.1.0: TD->TD was a noop (production now uses onWorldCrossing - session->hub restores)");
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(true, true, false), "LEGACY 0.1.0: TD->TD without snapshot was a noop");
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(false, false, true), "non-TD->non-TD is a noop");
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(false, false, false), "non-TD->non-TD bare is a noop");

        // Scripted sequence: enter, hop TD->TD, exit, re-enter fresh
        // (LEGACY 0.1.0 boolean form - production now uses
        // onWorldCrossing; see SessionBoundaryTest for the 0.1.1
        // two-match sequence.)
        boolean has = false;
        Check.eq(Crossing.SNAPSHOT, TransitionLogic.onCrossing(false, true, has), "seq: first entry snapshots");
        has = true;
        Check.eq(Crossing.NOOP, TransitionLogic.onCrossing(true, true, has), "seq: hub->session keeps snapshot");
        Check.eq(Crossing.RESTORE, TransitionLogic.onCrossing(true, false, has), "seq: exit restores");
        has = false;
        Check.eq(Crossing.SNAPSHOT, TransitionLogic.onCrossing(false, true, has), "seq: re-entry takes a FRESH snapshot");

        // Scripted disconnect sequence: enter, quit event (no crossing), rejoin outside TD
        has = true;
        Check.eq(JoinAction.RESTORE_NOW, TransitionLogic.onJoin(false, has), "seq: disconnect then rejoin outside TD restores at join");
        Check.eq(JoinAction.KEEP_PENDING, TransitionLogic.onJoin(true, true), "rejoin inside TD keeps snapshot pending");
        Check.eq(JoinAction.CAPTURE_MID_SESSION, TransitionLogic.onJoin(true, false), "join inside TD without snapshot captures mid-session");
        Check.eq(JoinAction.NOOP, TransitionLogic.onJoin(false, false), "plain join outside TD is a noop");

        // Respawn
        Check.eq(RespawnAction.RESTORE_NOW, TransitionLogic.onRespawn(false, true), "respawn outside TD with snapshot restores");
        Check.eq(RespawnAction.STAY_PENDING, TransitionLogic.onRespawn(true, true), "respawn inside TD stays pending");
        Check.eq(RespawnAction.NOOP, TransitionLogic.onRespawn(false, false), "respawn without snapshot is a noop");
        Check.eq(RespawnAction.NOOP, TransitionLogic.onRespawn(true, false), "respawn in TD without snapshot is a noop");

        // Sweep
        Check.eq(SweepAction.SNAPSHOT_MISSED_ENTRY, TransitionLogic.onSweep(true, false, false, true), "sweep: in TD without snapshot = missed entry");
        Check.eq(SweepAction.NOOP, TransitionLogic.onSweep(true, true, false, true), "sweep: in TD with snapshot reconciled");
        Check.eq(SweepAction.RESTORE_MISSED_EXIT, TransitionLogic.onSweep(false, true, false, false), "sweep: outside TD with snapshot = missed exit restore");
        Check.eq(SweepAction.NOOP, TransitionLogic.onSweep(false, false, false, true), "sweep: outside TD bare reconciled");
        Check.eq(SweepAction.APPLY_PENDING_STRIP, TransitionLogic.onSweep(false, true, true, true), "sweep: pending strip applies on ground");
        Check.eq(SweepAction.NOOP, TransitionLogic.onSweep(false, true, true, false), "sweep: pending strip waits while airborne");
    }
}
