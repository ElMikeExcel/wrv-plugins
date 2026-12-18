package exceltestmode;

import java.time.Instant;
import java.util.Locale;

/**
 * Combat Mode (v6) — pure state + format logic, no Bukkit types, so the
 * plain-JVM test suite can exercise it (same pattern as TestModeMath).
 *
 * Design (Mike, Dec 8, 2026, 22:36 CT —
 * ~/workspace/embodiment-design-20261208/combat-mode/DESIGN.md):
 * Combat Mode is a Test Mode feature. It can only be armed for a player
 * who is listed in Test Mode, it is session-scoped (in-memory only,
 * never persisted; cleared when the player is delisted, quits, or the
 * plugin disables), it defaults OFF, every arm / disarm / accuracy
 * change is logged, and it carries an accuracy dial 0-100 (100 =
 * terminator; below 100 the body deliberately misses at the set rate).
 *
 * The server tells the body the mode is armed through a plain chat
 * marker line sent only to that player (see markerArmed/markerDisarmed);
 * the IrisBody mod scans its chat for these markers and refuses to
 * enter combat mode without a current ARMED marker.
 */
public final class CombatMode {

    public static final double DEFAULT_ACCURACY = 100.0;

    private CombatMode() {}

    /** One player's combat-mode session state. */
    public static final class Session {
        private boolean armed;
        private double accuracy = DEFAULT_ACCURACY;
        private Instant armedAt;
        private String armedBy = "";

        public boolean armed() { return armed; }
        public double accuracy() { return accuracy; }
        public Instant armedAt() { return armedAt; }
        public String armedBy() { return armedBy; }

        /** Arm with the stored (or default) accuracy. */
        public void arm(Instant at, String by) {
            armed = true;
            armedAt = at;
            armedBy = by == null ? "" : by;
        }

        /** Arm and set the dial in one step. */
        public void arm(double accuracyPct, Instant at, String by) {
            accuracy = sanitizeAccuracy(accuracyPct);
            arm(at, by);
        }

        public void disarm() {
            armed = false;
            armedAt = null;
            armedBy = "";
        }

        /** Set the dial (allowed whether armed or not; applies at arm). */
        public void setAccuracy(double accuracyPct) {
            accuracy = sanitizeAccuracy(accuracyPct);
        }
    }

    /** Clamp the dial into [0, 100]; NaN falls back to the default. */
    public static double sanitizeAccuracy(double value) {
        if (Double.isNaN(value)) return DEFAULT_ACCURACY;
        if (value < 0.0) return 0.0;
        if (value > 100.0) return 100.0;
        return value;
    }

    /** The chat marker the server sends the player when combat arms. */
    public static String markerArmed(double accuracyPct) {
        return "[ExcelTestMode] COMBATMODE ARMED accuracy=" + fmt(sanitizeAccuracy(accuracyPct));
    }

    /** The chat marker the server sends the player when combat disarms. */
    public static String markerDisarmed() {
        return "[ExcelTestMode] COMBATMODE DISARMED";
    }

    /** One combat-mode log line (server log + combat-mode.log share it). */
    public static String logLine(Instant at, String player, String uuid,
                                 String action, Double accuracyPct, String by) {
        StringBuilder sb = new StringBuilder();
        sb.append(at).append(" player=").append(player)
          .append(" uuid=").append(uuid)
          .append(" action=").append(action);
        if (accuracyPct != null) sb.append(" accuracy=").append(fmt(accuracyPct));
        sb.append(" by=").append(by);
        return sb.toString();
    }

    static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
