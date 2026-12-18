package excelemfixes.mount.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pure per-player message throttle (no Bukkit): should this
 * explanatory message be shown again yet? Time is injected
 * (millis) so unit tests drive it deterministically.
 *
 * <p>Why it exists: the overworld mount explanations
 * (MountWorldMessages) fire on a summon attempt, and a player
 * can click a charm many times a second. Without a throttle the
 * explanation itself becomes the spam. The window is
 * {@link #WINDOW_MILLIS} per player per message kind — long
 * enough that click-spam shows the line once, short enough
 * that a player who missed it sees it again on the next
 * deliberate try a few seconds later. The block itself is never
 * throttled, only the telling.
 */
public final class MessageThrottle {

    /** Minimum gap between repeats of one message kind for one player. */
    public static final long WINDOW_MILLIS = 5_000L;

    /** The message kinds the mount services throttle independently. */
    public enum Kind { SUMMON_REFUSAL, ENTRY_DISMISSAL }

    private final Map<String, Long> lastSent = new HashMap<>();

    /**
     * True (and records the send) when this kind may be shown to
     * this player now; false when the last send is still inside
     * the window.
     */
    public boolean tryAcquire(UUID player, Kind kind, long nowMillis) {
        String key = player + ":" + kind;
        Long last = lastSent.get(key);
        if (last != null && nowMillis - last < WINDOW_MILLIS) return false;
        lastSent.put(key, nowMillis);
        return true;
    }

    /** Forget one player (quit — their next visit starts fresh). */
    public void forget(UUID player) {
        lastSent.keySet().removeIf(key -> key.startsWith(player + ":"));
    }

    /** Forget everyone (module disable / reload). */
    public void clearAll() {
        lastSent.clear();
    }
}
