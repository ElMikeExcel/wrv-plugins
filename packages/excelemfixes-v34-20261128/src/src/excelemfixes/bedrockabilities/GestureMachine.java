package excelemfixes.bedrockabilities;

/**
 * The per-player gesture state machine for the bedrock-abilities
 * module's v2 input layer (ExcelEMFixes v34). Pure logic: the
 * caller feeds it sneak-press / sneak-release / attack / use
 * edges with a millisecond clock and acts on the returned
 * {@link Outcome}. One machine per player; machines share
 * nothing, so no state can leak across players.
 *
 * THE TWO GESTURE LEGS
 *
 * Chord (the design's Option 1, mapping per the Nov 28, 2026
 * input probe, the input probe (~/workspace/bedrock-abilities-v2-design-20261128/PROBE.md)): a double-tap of sneak (two presses
 * within doubleTapWindowMs) opens a short ability window
 * (openWindowMs). Inside the window exactly one input fires
 * exactly one slot through the module's existing gateway:
 * attack -> Signature, use -> Utility, a third sneak tap ->
 * Mobility. Jump binds NOTHING: the probe could not produce a
 * jump from a Bedrock client (28 desktop-client space taps, zero
 * signal; the phone touch-jump path is untested), so Mobility
 * rides the third tap - sneak was the most reliable signal the
 * probe measured. With the thirdTapUtility toggle on, the
 * third tap and the use-click swap slots (third tap -> Utility,
 * use -> Mobility), for owners whose use-clicks are unreliable.
 *
 * Hold (the design's Option 2): while the player is sneaking,
 * attack -> Signature and use -> Utility, no window. Mobility
 * is deliberately NOT bound on this leg: the only candidate
 * patterns (sneak-release-then-tap, double-press while held)
 * either collide with the chord opener or fire on an input
 * sequence that also occurs in ordinary crouch play, so they
 * cannot be made false-fire-safe; Mobility on this leg stays
 * with the chord window, the sigil, or the /abilities form.
 * That is a deliberate, documented omission, not a gap.
 *
 * Priority: while a chord window is open, the chord mapping
 * wins (a sneak press is the third tap, not a hold input);
 * the hold mapping applies only outside an open window.
 *
 * FALSE-FIRE GUARDS (the release gate for this layer - a
 * Bedrock player sneaking for ordinary reasons must not spray
 * abilities):
 *  G1. A single sneak press never fires anything and never
 *      opens the window; the opener is the double-tap pattern,
 *      which does not occur in ordinary crouch play.
 *  G2. One fire per window: the first input inside the window
 *      fires and closes it. Nothing chains.
 *  G3. Reopen cooldown: after a window closes - fired OR
 *      expired - sneak presses are ignored (for priming) until
 *      reopenCooldownMs has passed since the close. Sneak spam
 *      therefore yields at most one cast per window+cooldown
 *      cycle, never a spray.
 *  G4. Window expiry is silent and total: an input after the
 *      window lapses is ordinary play, byte for byte.
 *  G5. With the hold leg OFF, sneak+attack and sneak+use are
 *      ordinary play (crouch-fighting, sneak-mining) - the
 *      machine returns no fire for them, ever. With hold ON
 *      those casts are the leg's documented, intended
 *      behavior (EliteMobs' own cooldown and cost still gate
 *      every repeat).
 *  G6. Every method is independently toggleable; all off =
 *      the machine is never fed and the module is v25.
 *
 * Timing is lazy: expiry is evaluated on each call against the
 * supplied clock, so the machine needs no tick loop and behaves
 * identically in tests and in production.
 */
public final class GestureMachine {

    /**
     * The result of feeding one input edge.
     *
     * @param fired       the slot to fire through the gateway,
     *                    or null when this input fires nothing
     * @param windowOpened true only on the edge that opens the
     *                    chord window (the listener shows the
     *                    action-bar cue on this edge)
     */
    public record Outcome(BridgeSlot fired, boolean windowOpened) {
        public static final Outcome NONE = new Outcome(null, false);
    }

    private boolean sneaking;
    private boolean primed;
    private long lastPressMs;
    private boolean windowOpen;
    private long windowUntilMs;
    private long cooldownUntilMs = Long.MIN_VALUE;

    /**
     * A sneak PRESS edge (releases go to {@link #sneakRelease}).
     * May open the window (second press of a double-tap) or fire
     * the third-tap slot (a press while the window is open).
     */
    public Outcome sneakPress(long nowMs, GestureSettings settings) {
        sneaking = true;
        if (!settings.chordEnabled()) {
            return Outcome.NONE;
        }
        expireIfNeeded(nowMs, settings);
        if (windowOpen) {
            // Third tap inside the window.
            BridgeSlot slot = settings.thirdTapUtility()
                    ? BridgeSlot.UTILITY : BridgeSlot.MOBILITY;
            closeWindow(nowMs, settings);
            return new Outcome(slot, false);
        }
        if (nowMs < cooldownUntilMs) {
            // G3: presses during the reopen cooldown do not prime.
            return Outcome.NONE;
        }
        if (primed && nowMs - lastPressMs <= settings.doubleTapWindowMs()) {
            primed = false;
            windowOpen = true;
            windowUntilMs = nowMs + settings.openWindowMs();
            return new Outcome(null, true);
        }
        primed = true;
        lastPressMs = nowMs;
        return Outcome.NONE;
    }

    /** A sneak RELEASE edge. Never fires; the window is time-based, not held. */
    public void sneakRelease(long nowMs) {
        sneaking = false;
    }

    /** An attack (left-click) edge. */
    public Outcome attack(long nowMs, GestureSettings settings) {
        expireIfNeeded(nowMs, settings);
        if (windowOpen) {
            closeWindow(nowMs, settings);
            return new Outcome(BridgeSlot.SIGNATURE, false);
        }
        if (settings.holdEnabled() && sneaking) {
            return new Outcome(BridgeSlot.SIGNATURE, false);
        }
        return Outcome.NONE;
    }

    /** A use (right-click) edge. */
    public Outcome use(long nowMs, GestureSettings settings) {
        expireIfNeeded(nowMs, settings);
        if (windowOpen) {
            BridgeSlot slot = settings.thirdTapUtility()
                    ? BridgeSlot.MOBILITY : BridgeSlot.UTILITY;
            closeWindow(nowMs, settings);
            return new Outcome(slot, false);
        }
        if (settings.holdEnabled() && sneaking) {
            return new Outcome(BridgeSlot.UTILITY, false);
        }
        return Outcome.NONE;
    }

    /** True while the chord window is open at the given time. */
    public boolean windowOpen(long nowMs, GestureSettings settings) {
        expireIfNeeded(nowMs, settings);
        return windowOpen;
    }

    /** True while the player is sneaking (last toggle edge was a press). */
    public boolean sneaking() {
        return sneaking;
    }

    /** Drops all state (quit, module reload, method toggles changed). */
    public void reset() {
        sneaking = false;
        primed = false;
        windowOpen = false;
        cooldownUntilMs = Long.MIN_VALUE;
    }

    /**
     * The sigil item's click mapping (the design's Option 3),
     * kept here as a pure function so it is unit-tested with the
     * rest of the input layer: with the sigil held, left-click
     * fires Signature, right-click fires Utility, and
     * sneak + left-click fires Mobility.
     */
    public static BridgeSlot sigilSlot(boolean attackInput, boolean sneaking) {
        if (attackInput) {
            return sneaking ? BridgeSlot.MOBILITY : BridgeSlot.SIGNATURE;
        }
        return BridgeSlot.UTILITY;
    }

    private void expireIfNeeded(long nowMs, GestureSettings settings) {
        if (windowOpen && nowMs > windowUntilMs) {
            windowOpen = false;
            // G3: the reopen cooldown runs from the moment the
            // window lapsed, even when the lapse is only noticed
            // on a later input.
            cooldownUntilMs = Math.max(cooldownUntilMs,
                    windowUntilMs + settings.reopenCooldownMs());
        }
        if (primed && nowMs - lastPressMs > settings.doubleTapWindowMs()) {
            primed = false;
        }
    }

    private void closeWindow(long nowMs, GestureSettings settings) {
        windowOpen = false;
        primed = false;
        cooldownUntilMs = Math.max(cooldownUntilMs,
                nowMs + settings.reopenCooldownMs());
    }
}
