package excelair;

/**
 * Pure rendering math for the underwater air meter. No Bukkit types,
 * so the whole class is unit-testable on a plain JVM.
 *
 * The meter is a fixed-length segment bar plus, optionally, the
 * seconds of air left. Colour level is decided here (the plugin maps
 * it to an Adventure colour): OK above the warn percent, WARN at or
 * below it, CRITICAL at or below the critical percent — CRITICAL is
 * also the level that appends the "LOW AIR" text.
 */
public final class AirBar {

    public enum Level {OK, WARN, CRITICAL}

    /**
     * @param text           the full action-bar line, e.g. "Air ▰▰▰▰▰▰▱▱▱▱ 9s"
     * @param level          colour level for the line
     * @param filledSegments how many of the bar's segments are filled
     * @param percent        remaining air as a rounded percent of max
     * @param seconds        whole seconds of air left (ceil: any air
     *                       left shows at least 1s; 0 only at empty)
     */
    public record Rendered(String text, Level level, int filledSegments,
                           int percent, int seconds) {
    }

    public static final char FILLED = '▰';
    public static final char EMPTY = '▱';

    private AirBar() {
    }

    public static Rendered render(int remainingAir, int maxAir, int barLength,
                                  int warnPercent, int criticalPercent,
                                  boolean showSeconds) {
        int safeBar = Math.max(1, barLength);
        double fraction;
        int remTicks;
        if (maxAir <= 0) {
            // No air capacity configured: nothing to warn about.
            fraction = 1.0;
            remTicks = 0;
        } else {
            remTicks = Math.max(0, Math.min(remainingAir, maxAir));
            fraction = remTicks / (double) maxAir;
        }
        int percent = (int) Math.round(fraction * 100.0);
        int filled = (int) Math.round(fraction * safeBar);
        filled = Math.max(0, Math.min(filled, safeBar));
        int seconds = (int) Math.ceil(remTicks / 20.0);
        Level level = percent <= criticalPercent ? Level.CRITICAL
                : percent <= warnPercent ? Level.WARN
                : Level.OK;
        StringBuilder sb = new StringBuilder("Air ");
        for (int i = 0; i < safeBar; i++) {
            sb.append(i < filled ? FILLED : EMPTY);
        }
        if (showSeconds) {
            sb.append(' ').append(seconds).append('s');
        }
        if (level == Level.CRITICAL) {
            sb.append(" LOW AIR");
        }
        return new Rendered(sb.toString(), level, filled, percent, seconds);
    }
}
