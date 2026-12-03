package excelemfixes.arenacheckpoints;

/**
 * Immutable settings snapshot for the arena-checkpoints
 * module, read from config at enable / reload and swapped
 * atomically (house style). Shipped defaults are generic
 * (no arena, world or content names): checkpoints every 5
 * waves as the fallback interval, the picker opens 2 s
 * after a join, reach is polled every 2 s, and the unlock
 * book saves at most once per 30 s.
 */
public record ArenaCheckpointSettings(int checkpointInterval,
                                      int pickerDelayTicks,
                                      int reachPollTicks,
                                      int saveThrottleSeconds) {

    public static final int DEFAULT_CHECKPOINT_INTERVAL = 5;
    public static final int DEFAULT_PICKER_DELAY_TICKS = 40;
    public static final int DEFAULT_REACH_POLL_TICKS = 40;
    public static final int DEFAULT_SAVE_THROTTLE_SECONDS = 30;

    public static ArenaCheckpointSettings defaults() {
        return new ArenaCheckpointSettings(DEFAULT_CHECKPOINT_INTERVAL,
                DEFAULT_PICKER_DELAY_TICKS, DEFAULT_REACH_POLL_TICKS,
                DEFAULT_SAVE_THROTTLE_SECONDS);
    }

    /** Clamp a raw config read into sane bounds. */
    public static ArenaCheckpointSettings clamped(int interval, int pickerDelay,
                                                  int pollTicks, int saveThrottle) {
        return new ArenaCheckpointSettings(
                Math.max(1, Math.min(50, interval)),
                Math.max(0, Math.min(1200, pickerDelay)),
                Math.max(20, Math.min(1200, pollTicks)),
                Math.max(0, Math.min(3600, saveThrottle)));
    }
}
