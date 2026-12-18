package com.winkreyes.exceltdguard.core;

/**
 * The flight-restore decision table (SCOPE.md section 5, rules 3-4).
 * Pure function of (snapshot flight state, gamemode at restore time,
 * keep-flight permission, on-ground) so the whole truth table is
 * pinned by the JVM suite.
 *
 * Gamemode is passed as its Bukkit name string to keep this core
 * Bukkit-free: SURVIVAL, ADVENTURE, CREATIVE, SPECTATOR.
 */
public final class FlightDecision {

    public enum Action {
        /** Snapshot had flight: put allowFlight/flying/flySpeed back exactly. */
        RESTORE_EXACT,
        /** Snapshot had no flight and the strip applies now: flying off, allowFlight off, flySpeed back. */
        STRIP_NOW,
        /** Strip applies but the player is airborne: restore food now, defer the strip to the sweep. */
        STRIP_DEFERRED,
        /** Never strip: creative/spectator (vanilla owns flight) or a keep-flight permission holder. Food handling is decided by {@link #foodRestores}. */
        LEAVE_FLIGHT
    }

    private FlightDecision() {}

    public static Action decide(Snapshot snap, String gameMode, boolean hasKeepPermission, boolean onGround) {
        if (snap == null) return Action.LEAVE_FLIGHT;
        if (snap.allowFlight()) return Action.RESTORE_EXACT;
        // Snapshot allow-flight is false from here.
        if ("CREATIVE".equals(gameMode) || "SPECTATOR".equals(gameMode)) {
            return Action.LEAVE_FLIGHT;
        }
        if (hasKeepPermission) return Action.LEAVE_FLIGHT;
        if ("SURVIVAL".equals(gameMode) || "ADVENTURE".equals(gameMode)) {
            return onGround ? Action.STRIP_NOW : Action.STRIP_DEFERRED;
        }
        // Unknown gamemode string: fail safe, never strip.
        return Action.LEAVE_FLIGHT;
    }

    /**
     * Food restore gate (SCOPE section 5.3): creative/spectator do
     * not drain food, so their food trio is never overwritten; every
     * other gamemode restores the trio exactly. The snapshot clears
     * either way (unless the strip was deferred, which retains only
     * the strip duty - food already restored at that crossing).
     */
    public static boolean foodRestores(String gameMode) {
        return !"CREATIVE".equals(gameMode) && !"SPECTATOR".equals(gameMode);
    }

    /**
     * Session-entry flight guard (0.1.1, Marvin Bug 3): should
     * TDGuard suppress flight when this player enters a session
     * clone? True only when the pre-entry snapshot had NO flight,
     * the player is in SURVIVAL or ADVENTURE, and they hold no
     * keep-flight permission. The guard forces flying off until
     * the player touches ground, then stops - after grounding,
     * EternalTD's own setPreventFlyToggle(true) keeps them
     * grounded, which is the steady-state session behaviour
     * Marvin describes ("only happens if you never touch the
     * ground"). The guard never touches creative/spectator
     * (vanilla owns flight), pre-entry fliers (restored exactly),
     * or permission holders, and it never polices flight later
     * in a match - in-session flight stays EternalTD's design
     * (SCOPE section 9), so a mid-match flight grant is a
     * MagmaGuy-side matter, not this guard's job.
     */
    public static boolean suppressOnSessionEntry(Snapshot snap, String gameMode, boolean hasKeepPermission) {
        if (snap == null) return false;
        if (snap.allowFlight()) return false;
        if (hasKeepPermission) return false;
        return "SURVIVAL".equals(gameMode) || "ADVENTURE".equals(gameMode);
    }
}
