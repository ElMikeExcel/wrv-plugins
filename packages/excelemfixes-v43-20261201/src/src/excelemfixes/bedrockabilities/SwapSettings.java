package excelemfixes.bedrockabilities;

/**
 * The hotbar-swap settings for the bedrock-abilities module
 * (ExcelEMFixes v35): the fourth menu-free ability input,
 * and the module's first platform-neutral one - a per-player
 * mode (default OFF, persisted as a preference) in which
 * hotbar slots 1-3 show the player's class abilities and a
 * click on one fires it through the module's existing
 * gateway, while the real items from those slots are held
 * in a persisted server-side store and restored exactly on
 * every exit path.
 *
 * Mike's ruling, Nov 28, 2026, 11:40 PM CT: NO enchant, NO
 * special item - any weapon works once the player has a
 * class, and gating follows EliteMobs' own ability
 * decisions exactly. This record therefore holds no gating
 * knobs at all, and never will: the no-item/no-enchant
 * gating, the slot mapping's existence, the
 * restore-on-exit behavior and the absence of a local
 * cooldown are the feature's contract, not preferences.
 * What an owner CAN tune is whether the leg exists, whether
 * the use-click also fires, and how often a swapped
 * player's icons refresh.
 *
 * Pure data - no Bukkit, no EliteMobs. {@link #of} clamps
 * the refresh period into its sane band so a hand-edited
 * config can never make the validation sweep degenerate
 * (a zero period would spin; an enormous one would leave
 * class loss and intruder repairs waiting minutes).
 */
public record SwapSettings(boolean enabled, boolean fireOnUseClick, int refreshTicks) {

    public static final int DEFAULT_REFRESH_TICKS = 20;
    public static final int MIN_REFRESH_TICKS = 1;
    public static final int MAX_REFRESH_TICKS = 200;

    /** The shipped defaults: leg on, use-click fires, refresh every 20 ticks. */
    public static final SwapSettings DEFAULTS =
            new SwapSettings(true, true, DEFAULT_REFRESH_TICKS);

    /** The leg fully off - /abilities swap answers "off" and changes nothing. */
    public static final SwapSettings OFF =
            new SwapSettings(false, true, DEFAULT_REFRESH_TICKS);

    /** Builds settings from raw config values, clamping the refresh period. */
    public static SwapSettings of(boolean enabled, boolean fireOnUseClick, int refreshTicks) {
        return new SwapSettings(enabled, fireOnUseClick,
                Math.max(MIN_REFRESH_TICKS, Math.min(MAX_REFRESH_TICKS, refreshTicks)));
    }
}
