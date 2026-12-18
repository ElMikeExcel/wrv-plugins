package excelemfixes.mount.core;

/**
 * The ride-in settle policy (v40): pure decisions for the
 * watcher that floats a dismissed rider down.
 *
 * The v38/v39 settle was ONE fixed 120-tick Slow Falling
 * application, gated on the player being airborne at the
 * crossing instant. Two failures followed (v38 self-test,
 * Nov 29, 2026): at y=95 the effect expired mid-descent
 * (66 ticks left just after crossing; 9.2 HP of fall damage
 * on a ~25-block descent), and a control crossing where the
 * player read as grounded at the crossing instant got no
 * protection at all before a fall that started moments
 * later. A fixed duration can never match a variable fall
 * distance, so v40 protects UNTIL LANDING instead:
 *
 * - the watcher runs on a refresh cadence and re-applies
 *   Slow Falling whenever the player is airborne, so the
 *   effect can never expire mid-descent;
 * - it is armed even when the player reads grounded at the
 *   crossing instant, and stays armed through a grace
 *   window, so a fall that begins just after the crossing
 *   is still covered;
 * - it ends when a player who has been airborne lands, or
 *   when the grace window passes with the player never
 *   leaving the ground, or at a hard maximum duration
 *   (a bound, never the mechanism).
 *
 * No Bukkit types here: the services feed it plain facts
 * and the unit suite pins every branch.
 */
public final class SettlePolicy {

    /** One-shot legacy duration (ticks) kept for the
     *  settle.enabled=false fallback path. */
    public static final int LEGACY_EFFECT_TICKS = 120;
    /** Ticks between watcher checks. */
    public static final int DEFAULT_REFRESH_TICKS = 10;
    /** Slow Falling duration per (re)application: comfortably
     *  longer than the refresh cadence, short enough that a
     *  landed player is not left floating for long. */
    public static final int EFFECT_TICKS = 60;
    /** How long the watcher stays armed for a player who
     *  reads grounded at the crossing (10 s): covers a fall
     *  that begins just after the crossing. */
    public static final int DEFAULT_GRACE_TICKS = 200;
    /** Hard bound on one settle watch (5 min). A bound, not
     *  the mechanism: landing ends the watch long before. */
    public static final int DEFAULT_MAX_TICKS = 6000;

    private SettlePolicy() {}

    /** Sanitize a configured refresh cadence: 1..100 ticks. */
    public static int refreshTicks(int configured) {
        if (configured < 1) return DEFAULT_REFRESH_TICKS;
        return Math.min(configured, 100);
    }

    /** Sanitize a configured maximum watch, in seconds:
     *  10..3600 s, returned in ticks. */
    public static int maxTicks(int configuredSeconds) {
        int seconds = configuredSeconds < 10 ? DEFAULT_MAX_TICKS / 20
                : Math.min(configuredSeconds, 3600);
        return seconds * 20;
    }

    /** Sanitize a configured grace window, in ticks:
     *  0..1200 ticks. */
    public static int graceTicks(int configured) {
        if (configured < 0) return DEFAULT_GRACE_TICKS;
        return Math.min(configured, 1200);
    }

    /**
     * Should Slow Falling be (re)applied on this watcher
     * tick? Only while the player is actually airborne and
     * the watch is still inside its hard bound. Grounded
     * ticks inside the grace window keep the watch armed
     * but apply nothing (no needless effect on a walker).
     */
    public static boolean shouldApply(boolean airborne, int elapsedTicks,
                                      int maxTicks) {
        return airborne && elapsedTicks <= maxTicks;
    }

    /**
     * Should the watch end on this tick?
     *
     * @param airborne     the player is off the ground now
     * @param seenAirborne the player has been airborne at
     *                     some tick since the watch armed
     * @param elapsedTicks ticks since the watch armed
     * @param graceTicks   the grounded grace window
     * @param maxTicks     the hard bound
     */
    public static boolean isFinished(boolean airborne, boolean seenAirborne,
                                     int elapsedTicks, int graceTicks,
                                     int maxTicks) {
        if (elapsedTicks > maxTicks) return true;
        if (airborne) return false;
        // Grounded: finished once a protected descent has
        // landed, or once the grace window has passed with
        // the player never leaving the ground.
        return seenAirborne || elapsedTicks >= graceTicks;
    }
}
