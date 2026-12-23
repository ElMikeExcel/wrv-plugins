package excelemfixes.classlootwatch;

/**
 * Settings for the class-loot-credit-watch module, read from
 * modules.class-loot-credit-watch in config.yml. Pure Java (no
 * Bukkit types) so the defaults and validation are unit-tested.
 *
 * Every key is optional; a missing key takes the shipped default.
 * A missing SECTION means the module is off: this module is off by
 * default until it has been proven on the mirror, so a server whose
 * config predates it never turns it on by accident.
 */
public record CreditWatchSettings(boolean enabled,
                                  double gateShare,
                                  boolean warnPlayers,
                                  String warnMessage) {

    /** Module toggle default: OFF. */
    public static final boolean DEFAULT_ENABLED = false;
    /** EliteMobs 10.9.29's hardcoded rule in ClassLootCoverage (0.1 = 10%). */
    public static final double DEFAULT_GATE_SHARE = 0.1;
    public static final boolean DEFAULT_WARN_PLAYERS = false;
    /**
     * Placeholders: {player} {boss} {share} {required} {damage}
     * {encounter-max}. '&' color codes are allowed.
     */
    public static final String DEFAULT_WARN_MESSAGE =
            "&eClass loot check: your recorded damage on {boss} was {share} of its total health."
            + " Class loot needs at least {required}, so you did not get a class loot roll from this kill."
            + " The dungeon lockout from this kill still applies.";

    public static CreditWatchSettings defaults() {
        return new CreditWatchSettings(DEFAULT_ENABLED, DEFAULT_GATE_SHARE,
                DEFAULT_WARN_PLAYERS, DEFAULT_WARN_MESSAGE);
    }

    /**
     * Builds settings from raw config values; null = key absent.
     * An invalid gate-share (not a number, &lt;= 0 or &gt; 1) falls back
     * to the default; {@link #gateShareRejected(Double)} lets the
     * caller log that.
     */
    public static CreditWatchSettings of(Boolean enabled, Double gateShare,
                                         Boolean warnPlayers, String warnMessage) {
        return new CreditWatchSettings(
                enabled == null ? DEFAULT_ENABLED : enabled,
                gateShareRejected(gateShare) || gateShare == null ? DEFAULT_GATE_SHARE : gateShare,
                warnPlayers == null ? DEFAULT_WARN_PLAYERS : warnPlayers,
                warnMessage == null || warnMessage.isBlank() ? DEFAULT_WARN_MESSAGE : warnMessage);
    }

    /** True when a configured gate-share is present but unusable. */
    public static boolean gateShareRejected(Double gateShare) {
        if (gateShare == null) return false;
        return gateShare.isNaN() || gateShare.isInfinite() || gateShare <= 0.0 || gateShare > 1.0;
    }
}
