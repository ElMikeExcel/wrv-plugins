package excelemfixes.rewardsinbox;

/**
 * What one claim request did. {@code message} is the plain line the
 * player is told (may be empty); {@code handoff} is set only for
 * {@link Status#OPENS_SOURCE}: the source's own screen, which the
 * inbox opens on the next tick after closing itself (only one screen
 * can be open at a time, so the inbox — not the provider — decides
 * when it runs).
 */
public record ClaimOutcome(Status status, int claimed, String message, Runnable handoff) {

    public enum Status {
        /** Items were handed over through the source's own path. */
        CLAIMED,
        /** The source's own screen opens; the player takes it there. */
        OPENS_SOURCE,
        /** Nothing from this source was waiting. */
        NOTHING_WAITING,
        /** The reward is no longer waiting (already collected). */
        ALREADY_CLAIMED,
        /** It could not be handed over now; it stays waiting. */
        KEPT,
        /** The source is switched off or not answering. */
        UNAVAILABLE
    }

    public ClaimOutcome {
        message = message == null ? "" : message;
        claimed = Math.max(0, claimed);
    }

    public static ClaimOutcome claimed(int count, String message) {
        return new ClaimOutcome(Status.CLAIMED, count, message, null);
    }

    public static ClaimOutcome opensSource(String message, Runnable handoff) {
        return new ClaimOutcome(Status.OPENS_SOURCE, 0, message, handoff);
    }

    public static ClaimOutcome nothing() {
        return new ClaimOutcome(Status.NOTHING_WAITING, 0, "", null);
    }

    public static ClaimOutcome alreadyClaimed() {
        return new ClaimOutcome(Status.ALREADY_CLAIMED, 0,
                "That reward was already collected.", null);
    }

    public static ClaimOutcome kept(String message) {
        return new ClaimOutcome(Status.KEPT, 0, message, null);
    }

    public static ClaimOutcome unavailable() {
        return new ClaimOutcome(Status.UNAVAILABLE, 0,
                "That reward can't be collected right now. It is still saved for you.", null);
    }
}
