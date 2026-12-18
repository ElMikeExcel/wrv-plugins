package excelemfixes.bedrockabilities;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pure claim-review ledger (no Bukkit): who has an armed Class
 * Sigil claim review, and until when. Time is injected (millis)
 * so unit tests drive it deterministically. The semantics mirror
 * the pack's purchase-review ledgers (VendorArms / BuyFlow),
 * minus money — a sigil claim is free, so an arm snapshots
 * nothing but its own expiry:
 * <ul>
 *   <li>Arming DELIVERS NOTHING. It opens the review the player
 *       confirms with {@code /classsigil confirm}.</li>
 *   <li>One review per player: arming again replaces the old
 *       one (a player who taps the shop listing and then talks
 *       to the guild vendor holds exactly one review).</li>
 *   <li>A review lives 30 seconds — the house review window.
 *       An expired review is dropped on sight; confirming
 *       against nothing (or an expired review) is a clean
 *       NOT_ARMED / EXPIRED, never a delivery.</li>
 * </ul>
 */
public final class SigilClaimMachine {

    /** How long an armed claim review stays confirmable. */
    public static final long REVIEW_WINDOW_MILLIS = 30_000L;

    /** Why a confirm did not go through. */
    public enum ConfirmState {
        /** A live review was consumed: proceed to the gate + delivery. */
        READY,
        /** No review was armed for this player. */
        NOT_ARMED,
        /** A review existed but its 30 seconds ran out. */
        EXPIRED
    }

    private final Map<UUID, Long> arms = new HashMap<>();

    /** Arm (or re-arm, replacing any live review) a claim review. */
    public void arm(UUID player, long nowMillis) {
        arms.put(player, nowMillis + REVIEW_WINDOW_MILLIS);
    }

    /** True when the player holds a live (unexpired) review. */
    public boolean peek(UUID player, long nowMillis) {
        Long expires = arms.get(player);
        if (expires == null) return false;
        if (nowMillis > expires) {
            arms.remove(player);
            return false;
        }
        return true;
    }

    /**
     * Take the player's review for confirmation. READY consumes
     * the review (a claim is confirmable exactly once); EXPIRED
     * also drops it; NOT_ARMED changes nothing.
     */
    public ConfirmState consume(UUID player, long nowMillis) {
        Long expires = arms.get(player);
        if (expires == null) return ConfirmState.NOT_ARMED;
        arms.remove(player);
        return nowMillis > expires ? ConfirmState.EXPIRED : ConfirmState.READY;
    }

    /** Drop any review (player gone, module stopping). */
    public void forget(UUID player) {
        arms.remove(player);
    }

    /** Drop every review (module disable / reload). */
    public void clearAll() {
        arms.clear();
    }
}
