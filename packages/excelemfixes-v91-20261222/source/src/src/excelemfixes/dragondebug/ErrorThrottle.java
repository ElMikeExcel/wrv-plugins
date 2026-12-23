package excelemfixes.dragondebug;

/**
 * Lets at most one error line through per window (default one
 * minute) and counts the ones it held back, so a read that fails on
 * every watch run cannot flood the log. Pure Java; the clock is passed
 * in so it is unit-tested.
 */
public final class ErrorThrottle {

    public static final long DEFAULT_WINDOW_MS = 60_000L;

    private final long windowMs;
    private long lastLoggedAt = Long.MIN_VALUE;
    private int suppressed;

    public ErrorThrottle(long windowMs) {
        this.windowMs = windowMs;
    }

    /**
     * Returns null when this error should be held back. Otherwise it
     * returns the number of errors held back since the last logged one
     * (0 or more) and resets that count.
     */
    public synchronized Integer admit(long nowMs) {
        if (lastLoggedAt != Long.MIN_VALUE && nowMs - lastLoggedAt < windowMs) {
            suppressed++;
            return null;
        }
        lastLoggedAt = nowMs;
        int held = suppressed;
        suppressed = 0;
        return held;
    }
}
