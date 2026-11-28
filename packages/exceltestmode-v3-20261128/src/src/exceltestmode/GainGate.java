package exceltestmode;

import java.util.UUID;

/**
 * The seam between the plugin and its three gain
 * hooks. The hook classes (package exceltestmode.hooks)
 * each compile against ONE foreign plugin's API and
 * are loaded only when that plugin is present on the
 * server; everything they need from ExcelTestMode
 * itself comes through this interface, which carries
 * no Bukkit and no foreign types, so the hooks never
 * reach back into the plugin class.
 *
 * Implemented by ExcelTestMode: isTestPlayer reads the
 * same per-player list the damage floor uses (a player
 * is "in test mode" exactly when they are listed and
 * the plugin is enabled — there is one list, one
 * meaning), the *On methods read the suppress-gains
 * config section, and record() writes one line to the
 * suppression log.
 */
public interface GainGate {

    /** True when the player is on the test-mode list right now. */
    boolean isTestPlayer(UUID uuid);

    /** The suppress-gains master toggle. */
    boolean masterOn();

    boolean mcMmoXpOn();

    boolean jobsXpOn();

    /** Jobs money + points (the per-action event and the payout backstop). */
    boolean jobsMoneyOn();

    boolean emSkillXpOn();

    /** EliteMobs kill rewards: loot items and currency via damager exclusion. */
    boolean emKillRewardsOn();

    /** Writes one suppressed-gain line to the suppression log. */
    void record(String playerName, UUID uuid, String source, String kind,
                String detail, String amount, String extra);
}
