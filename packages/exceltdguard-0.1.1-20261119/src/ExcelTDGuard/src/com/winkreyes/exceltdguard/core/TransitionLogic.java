package com.winkreyes.exceltdguard.core;

/**
 * The pure transition state machine (SCOPE.md sections 3c and 5.5).
 * Every trigger - teleport, changed-world, join, respawn, sweep -
 * feeds the same decision function, and transitions are idempotent:
 * snapshot only when none exists, restore only when one does, so
 * double-firing triggers collapse to a single apply.
 */
public final class TransitionLogic {

    public enum Crossing { SNAPSHOT, RESTORE, NOOP }

    private TransitionLogic() {}

    /** The three world kinds at a crossing (0.1.1 session boundary). */
    public enum WorldKind { OUTSIDE, HUB, SESSION }

    /** Ordered actions for a kind-classified crossing (0.1.1). */
    public enum CrossingAction { SNAPSHOT, RESTORE, RESTORE_THEN_SNAPSHOT, NOOP }

    /**
     * Decide a world crossing by kind (0.1.1 - supersedes the
     * boolean {@link #onCrossing}: the old TD-&gt;TD NOOP hid the
     * session boundary, because /etd quit and match end teleport
     * the player from a session clone to the hub, which IS a TD
     * world - so 0.1.0 never restored food at quit/match end,
     * and Marvin's Nov 19 report shows the hunger staying depleted
     * in the hub. Session ends now restore; session starts now
     * snapshot when none is held (so a second match after a first
     * session-end restore gets a fresh pre-session snapshot).
     *
     * <ul>
     *   <li>OUTSIDE -&gt; HUB / SESSION: snapshot if none held (visit entry).</li>
     *   <li>HUB -&gt; SESSION: snapshot if none held (session start).</li>
     *   <li>SESSION -&gt; HUB: restore if held (session end: match end / /etd quit).</li>
     *   <li>SESSION -&gt; OUTSIDE: restore if held (exit).</li>
     *   <li>SESSION -&gt; SESSION: restore then snapshot (direct session hop).</li>
     *   <li>HUB -&gt; OUTSIDE: restore if held (leave the hub).</li>
     *   <li>Same-kind crossings: no-op.</li>
     * </ul>
     * The disconnect-residue rule survives: a snapshot is never
     * overwritten while one is held (SNAPSHOT only fires when
     * none exists), so a re-entry keeps the ORIGINAL pre-TD state.
     */
    public static CrossingAction onWorldCrossing(WorldKind from, WorldKind to, boolean hasSnapshot) {
        // Same-kind is a no-op EXCEPT session -> session: a direct
        // hop between two session clones ends one session and
        // starts another, so it falls through to the switch below.
        if (from == to && from != WorldKind.SESSION) return CrossingAction.NOOP;
        switch (to) {
            case SESSION -> {
                if (from == WorldKind.OUTSIDE || from == WorldKind.HUB) {
                    return hasSnapshot ? CrossingAction.NOOP : CrossingAction.SNAPSHOT;
                }
                // SESSION -> SESSION: end the old session, start the new one.
                return hasSnapshot ? CrossingAction.RESTORE_THEN_SNAPSHOT : CrossingAction.SNAPSHOT;
            }
            case HUB -> {
                if (from == WorldKind.OUTSIDE) {
                    return hasSnapshot ? CrossingAction.NOOP : CrossingAction.SNAPSHOT;
                }
                // SESSION -> HUB: session end (match end / /etd quit).
                return hasSnapshot ? CrossingAction.RESTORE : CrossingAction.NOOP;
            }
            case OUTSIDE -> {
                return hasSnapshot ? CrossingAction.RESTORE : CrossingAction.NOOP;
            }
            default -> {
                return CrossingAction.NOOP;
            }
        }
    }

    /**
     * Decide a world crossing (0.1.0 legacy, boolean form).
     * Kept only for the historical pins: production uses
     * {@link #onWorldCrossing}, whose kind split is what makes
     * session-end restores fire. The legacy TD-&gt;TD NOOP is the
     * 0.1.0 behaviour Bug 2 retires - do not route new code here.
     *
     * @param fromIsTD    the world being left is a TD world
     * @param toIsTD      the world being entered is a TD world
     * @param hasSnapshot a snapshot is already held for the player
     */
    public static Crossing onCrossing(boolean fromIsTD, boolean toIsTD, boolean hasSnapshot) {
        if (!fromIsTD && toIsTD) {
            // Entry: snapshot only when none exists. The disconnect
            // residue case keeps the ORIGINAL snapshot on re-entry -
            // it is still the true pre-TD state (SCOPE section 5.2).
            return hasSnapshot ? Crossing.NOOP : Crossing.SNAPSHOT;
        }
        if (fromIsTD && !toIsTD) {
            return hasSnapshot ? Crossing.RESTORE : Crossing.NOOP;
        }
        return Crossing.NOOP; // TD->TD and non-TD->non-TD
    }

    public enum JoinAction { RESTORE_NOW, KEEP_PENDING, CAPTURE_MID_SESSION, NOOP }

    /**
     * Decide a join (SCOPE section 3c PlayerJoinEvent): a persisted
     * snapshot with the player outside TD restores immediately; a
     * join inside TD keeps it pending; a join inside TD with no
     * snapshot takes a best-effort mid-session capture.
     */
    public static JoinAction onJoin(boolean inTD, boolean hasSnapshot) {
        if (hasSnapshot && !inTD) return JoinAction.RESTORE_NOW;
        if (hasSnapshot) return JoinAction.KEEP_PENDING;
        if (inTD) return JoinAction.CAPTURE_MID_SESSION;
        return JoinAction.NOOP;
    }

    public enum RespawnAction { RESTORE_NOW, STAY_PENDING, NOOP }

    /** Decide a respawn (SCOPE section 3c PlayerRespawnEvent). */
    public static RespawnAction onRespawn(boolean respawnInTD, boolean hasSnapshot) {
        if (!hasSnapshot) return RespawnAction.NOOP;
        return respawnInTD ? RespawnAction.STAY_PENDING : RespawnAction.RESTORE_NOW;
    }

    public enum SweepAction { SNAPSHOT_MISSED_ENTRY, RESTORE_MISSED_EXIT, APPLY_PENDING_STRIP, NOOP }

    /**
     * Decide one sweep reconciliation for one online player
     * (SCOPE section 3c safety-net sweep). A pending flight strip
     * applies on the first on-ground tick outside TD; until then the
     * player is left alone (the strip entry is the retained snapshot
     * whose food half already restored at the exit crossing).
     */
    public static SweepAction onSweep(boolean inTD, boolean hasSnapshot,
                                      boolean stripPending, boolean onGround) {
        if (inTD) {
            return hasSnapshot ? SweepAction.NOOP : SweepAction.SNAPSHOT_MISSED_ENTRY;
        }
        if (!hasSnapshot) return SweepAction.NOOP;
        if (stripPending) {
            return onGround ? SweepAction.APPLY_PENDING_STRIP : SweepAction.NOOP;
        }
        return SweepAction.RESTORE_MISSED_EXIT;
    }
}
