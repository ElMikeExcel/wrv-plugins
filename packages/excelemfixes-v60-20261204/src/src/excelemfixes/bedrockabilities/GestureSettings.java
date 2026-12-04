package excelemfixes.bedrockabilities;

/**
 * The gesture-input settings for the bedrock-abilities module
 * (v2, ExcelEMFixes v34): the three menu-free Bedrock ability
 * inputs Mike ruled on Nov 28, 2026 ("Do all 3. We'll make
 * stuff optional with toggles"), each independently toggleable.
 *
 * Pure data - no Bukkit, no EliteMobs. The module reads the
 * modules.bedrock-abilities.gesture-input config section into
 * this shape through {@link #of}, which clamps every timing
 * into its sane band so a hand-edited config can never make
 * the state machine degenerate (a zero-length double-tap
 * window would make the chord unopenable; a zero reopen
 * cooldown would let sneak spam chain windows).
 *
 * Shipped defaults (also WRV's intended values, D246 - no
 * server-specific values here):
 *  - chord on, hold on, sigil on: all three inputs exist out
 *    of the box; an owner who dislikes one turns that one off.
 *  - thirdTapUtility OFF: the probe (PROBE.md, Nov 28, 2026)
 *    proved Bedrock use-clicks reliable on this stack, so the
 *    primary mapping is the design's - attack fires Signature,
 *    use fires Utility, and the third sneak tap inside the
 *    window fires Mobility (jump is NOT proven from a Bedrock
 *    client, so nothing binds to it). Turning thirdTapUtility
 *    ON swaps the two: the third tap fires Utility and the
 *    use-click fires Mobility - every slot stays reachable in
 *    both modes; it exists for owners whose Bedrock use-clicks
 *    are unreliable (sneak was the most reliable signal the
 *    probe measured).
 *  - double-tap window 600 ms (the design's opener; the probe
 *    read pairs at ~350 ms and ~550 ms as two clean presses),
 *    open window 20 ticks (1 s), reopen cooldown 10 ticks.
 *
 * With all three method toggles off, the gesture layer is
 * fully inert and the module behaves exactly as v25 did:
 * /abilities form only.
 */
public record GestureSettings(
        boolean chordEnabled,
        boolean holdEnabled,
        boolean sigilEnabled,
        boolean thirdTapUtility,
        long doubleTapWindowMs,
        long openWindowMs,
        long reopenCooldownMs) {

    public static final long DEFAULT_DOUBLE_TAP_WINDOW_MS = 600L;
    public static final long DEFAULT_OPEN_WINDOW_MS = 1000L;   // 20 ticks
    public static final long DEFAULT_REOPEN_COOLDOWN_MS = 500L; // 10 ticks

    /** The shipped defaults. */
    public static final GestureSettings DEFAULTS = new GestureSettings(
            true, true, true, false,
            DEFAULT_DOUBLE_TAP_WINDOW_MS, DEFAULT_OPEN_WINDOW_MS,
            DEFAULT_REOPEN_COOLDOWN_MS);

    /** Every method off - the v25 behavior (form only). */
    public static final GestureSettings ALL_OFF = new GestureSettings(
            false, false, false, false,
            DEFAULT_DOUBLE_TAP_WINDOW_MS, DEFAULT_OPEN_WINDOW_MS,
            DEFAULT_REOPEN_COOLDOWN_MS);

    /**
     * Builds settings from raw config values, clamping the
     * timings: double-tap window [150, 2000] ms, open window
     * [200, 5000] ms (4-100 ticks), reopen cooldown [0, 5000] ms.
     */
    public static GestureSettings of(boolean chordEnabled, boolean holdEnabled,
                                     boolean sigilEnabled, boolean thirdTapUtility,
                                     long doubleTapWindowMs, long openWindowMs,
                                     long reopenCooldownMs) {
        return new GestureSettings(chordEnabled, holdEnabled, sigilEnabled,
                thirdTapUtility,
                clamp(doubleTapWindowMs, 150L, 2000L),
                clamp(openWindowMs, 200L, 5000L),
                clamp(reopenCooldownMs, 0L, 5000L));
    }

    private static long clamp(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }

    /** True when either sneak-gesture leg (chord or hold) is on. */
    public boolean anyGesture() {
        return chordEnabled || holdEnabled;
    }

    /** True when any input method at all is on. */
    public boolean anyMethod() {
        return chordEnabled || holdEnabled || sigilEnabled;
    }
}
