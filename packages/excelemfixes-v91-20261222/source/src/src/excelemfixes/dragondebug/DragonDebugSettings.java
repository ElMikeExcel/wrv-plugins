package excelemfixes.dragondebug;

/**
 * Settings for the dragon-vanish-debug module, read from
 * modules.dragon-vanish-debug in config.yml. Pure Java (no Bukkit
 * types) so the defaults and the clamp are unit-tested.
 *
 * A missing SECTION means the module is off. This is mirror-only
 * debug instrumentation, so a config that predates it must never
 * turn it on.
 */
public record DragonDebugSettings(boolean enabled,
                                  int watchIntervalTicks,
                                  String scopeFilenameContains) {

    /** Module toggle default: OFF. */
    public static final boolean DEFAULT_ENABLED = false;
    /** One watch line per dragon per second at 20 TPS. */
    public static final int DEFAULT_WATCH_INTERVAL_TICKS = 20;
    /** The boss family under test (EliteMobs custom boss config filename fragment). */
    public static final String DEFAULT_SCOPE_FILENAME_CONTAINS = "binder_of_worlds";

    public static DragonDebugSettings defaults() {
        return new DragonDebugSettings(DEFAULT_ENABLED, DEFAULT_WATCH_INTERVAL_TICKS,
                DEFAULT_SCOPE_FILENAME_CONTAINS);
    }

    /**
     * Builds settings from raw config values; null = key absent.
     * The watch interval is clamped to at least 1 tick.
     */
    public static DragonDebugSettings of(Boolean enabled, Integer watchIntervalTicks,
                                         String scopeFilenameContains) {
        return new DragonDebugSettings(
                enabled == null ? DEFAULT_ENABLED : enabled,
                clampInterval(watchIntervalTicks),
                scopeFilenameContains == null ? DEFAULT_SCOPE_FILENAME_CONTAINS : scopeFilenameContains.strip());
    }

    /** Null means the default (20); anything below 1 becomes 1. */
    public static int clampInterval(Integer ticks) {
        if (ticks == null) return DEFAULT_WATCH_INTERVAL_TICKS;
        return Math.max(1, ticks);
    }
}
