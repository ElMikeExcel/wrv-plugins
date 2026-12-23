package excelemfixes.thornswatch;

import java.util.Locale;

/**
 * Settings for the thorns-hit-watch module, read from
 * modules.thorns-hit-watch in config.yml. Pure Java (no Bukkit types)
 * so the defaults and the scope parsing are unit-tested.
 *
 * A missing SECTION or a missing enabled key means the module is off,
 * so a config that predates it never turns it on. A scope value that is
 * not one of the three known values falls back to the default
 * (all-elites); the module logs one warning line for it.
 */
public record ThornsWatchSettings(boolean enabled, Scope scope) {

    /** Which elites the damage lines cover. THORNS-cause events are logged under every scope. */
    public enum Scope {
        ALL_ELITES("all-elites"),
        PHASE_BOSSES("phase-bosses"),
        DRAGONS("dragons");

        private final String key;

        Scope(String key) {
            this.key = key;
        }

        /** The config spelling, e.g. "all-elites". */
        public String key() {
            return key;
        }
    }

    /** Module toggle default: OFF. */
    public static final boolean DEFAULT_ENABLED = false;
    public static final Scope DEFAULT_SCOPE = Scope.ALL_ELITES;

    public ThornsWatchSettings {
        if (scope == null) scope = DEFAULT_SCOPE;
    }

    public static ThornsWatchSettings defaults() {
        return new ThornsWatchSettings(DEFAULT_ENABLED, DEFAULT_SCOPE);
    }

    /** Builds settings from raw config values; null = key absent. */
    public static ThornsWatchSettings of(Boolean enabled, String scope) {
        Scope parsed = parseScope(scope);
        return new ThornsWatchSettings(enabled == null ? DEFAULT_ENABLED : enabled,
                parsed == null ? DEFAULT_SCOPE : parsed);
    }

    /**
     * The scope for a config value (trimmed, case-insensitive), or null
     * when the value is absent, blank or unknown.
     */
    public static Scope parseScope(String raw) {
        if (raw == null) return null;
        String k = raw.strip().toLowerCase(Locale.ROOT);
        for (Scope s : Scope.values()) {
            if (s.key.equals(k)) return s;
        }
        return null;
    }

    /** True when a present scope value is not one of the known values. */
    public static boolean isBadScope(String raw) {
        return raw != null && parseScope(raw) == null;
    }
}
