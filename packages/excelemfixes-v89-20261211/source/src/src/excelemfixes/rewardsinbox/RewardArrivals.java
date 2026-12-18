package excelemfixes.rewardsinbox;

import java.util.UUID;

/**
 * The mid-session heads-up seam (v87): a source calls
 * {@link #announce} the moment a reward lands for a player, and the
 * Rewards Inbox — when it is enabled, its arrival notice is on and
 * that source's provider is switched on — tells that player one line
 * naming the item and /rewards. With the inbox module off the sink is
 * unset and announce does nothing, so a source never depends on the
 * inbox being present.
 */
public final class RewardArrivals {

    /** Receives (provider id, player, item name). */
    public interface Sink {
        void arrived(String providerId, UUID player, String itemName);
    }

    private static volatile Sink sink;

    private RewardArrivals() {}

    /** Set by the inbox module on enable; cleared (null) on disable. */
    public static void bind(Sink newSink) {
        sink = newSink;
    }

    public static void announce(String providerId, UUID player, String itemName) {
        Sink s = sink;
        if (s == null || player == null) return;
        try {
            s.arrived(providerId, player, itemName);
        } catch (RuntimeException ignored) {
            // A notice must never break the source's own path.
        }
    }
}
