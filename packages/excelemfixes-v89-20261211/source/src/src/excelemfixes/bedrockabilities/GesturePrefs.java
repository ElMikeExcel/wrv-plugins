package excelemfixes.bedrockabilities;

/**
 * One player's own on/off choices for the v34 gesture inputs
 * (ExcelEMFixes v36, bedrock-abilities): sneak-chord,
 * sneak-hold and the Class Sigil, each independently
 * switchable BY THE PLAYER, for themselves only (Mike's
 * Nov 29, 2026 ruling: players get options and find their
 * own play style; every way stays, and our job is to make
 * each way good).
 *
 * Pure data - no Bukkit, no EliteMobs. The persisted shape
 * lives in GesturePrefsStore; the merge with the server's
 * GestureSettings lives here so the rule is unit-tested:
 *
 *   effective = server toggle AND player toggle,
 *   for each of the three method legs.
 *
 * The server's config toggles stay the MASTER switches: a
 * leg the owner turned off server-wide cannot be enabled
 * by any player. Timings and the third-tap-utility mapping
 * are server choices and pass through untouched - they are
 * not per-player preferences. Defaults are ALL ON, so a
 * player who never opens the settings sees exactly the
 * v34/v35 behavior.
 */
public record GesturePrefs(boolean chord, boolean hold, boolean sigil) {

    /** Every input on - the shipped default and the absent-record default. */
    public static final GesturePrefs DEFAULTS = new GesturePrefs(true, true, true);

    /** The three toggleable legs, named for config keys, menus and commands. */
    public enum Leg {
        CHORD("chord", "Sneak chord"),
        HOLD("hold", "Sneak hold"),
        SIGIL("sigil", "Class Sigil");

        private final String key;
        private final String label;

        Leg(String key, String label) {
            this.key = key;
            this.label = label;
        }

        /** The persistence / command key ("chord", "hold", "sigil"). */
        public String key() {
            return key;
        }

        /** The player-facing name ("Sneak chord"). */
        public String label() {
            return label;
        }

        /** Parses a key case-insensitively; null when it names no leg. */
        public static Leg fromKey(String key) {
            if (key == null) {
                return null;
            }
            for (Leg leg : values()) {
                if (leg.key.equalsIgnoreCase(key.trim())) {
                    return leg;
                }
            }
            return null;
        }
    }

    /** This player's choice for one leg. */
    public boolean on(Leg leg) {
        return switch (leg) {
            case CHORD -> chord;
            case HOLD -> hold;
            case SIGIL -> sigil;
        };
    }

    /** A copy with one leg set - the toggle write path. */
    public GesturePrefs with(Leg leg, boolean on) {
        return switch (leg) {
            case CHORD -> new GesturePrefs(on, hold, sigil);
            case HOLD -> new GesturePrefs(chord, on, sigil);
            case SIGIL -> new GesturePrefs(chord, hold, on);
        };
    }

    /**
     * Merges these choices over the server's settings: each
     * method leg survives only when BOTH the server and the
     * player allow it; timings and the third-tap mapping are
     * the server's and pass through.
     */
    public GestureSettings applyTo(GestureSettings server) {
        if (server == null) {
            return GestureSettings.ALL_OFF;
        }
        return new GestureSettings(
                server.chordEnabled() && chord,
                server.holdEnabled() && hold,
                server.sigilEnabled() && sigil,
                server.thirdTapUtility(),
                server.doubleTapWindowMs(),
                server.openWindowMs(),
                server.reopenCooldownMs());
    }
}
