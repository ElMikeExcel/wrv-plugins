package excelemfixes.mount.core;

import java.util.List;

/**
 * The overworld mount rule's player-facing words, as pure data
 * (unit-testable): what a player is told when a summon is refused
 * in the overworld and when a ride-in mount is dismissed there.
 *
 * <p>The rule is Mike's Nov 29, 2026 ruling: mounts are EliteMobs
 * world content — summoning in the main overworld is blocked,
 * every other world stays allowed. His follow-up the same day:
 * players must SEE why, in the moment, so nobody files a
 * confused "my mount is broken" report. The refusal therefore
 * names where mounts DO work, and the dismissal says what
 * happened instead of despawning silently.
 *
 * <p>Which worlds count as "the overworld" for these messages
 * is config (MountSettings' {@code worlds.overworld-names},
 * default {@code world} — the near-universal Bukkit name of the
 * main overworld). Block membership itself stays WorldRules'
 * job (blocked names + prefixes); this class only decides
 * whether a blocked world gets the Overworld explanation or
 * keeps the older generic refusal, and whether a world-change
 * dismissal is announced. Name-exact, like WorldRules' names:
 * {@code world_nether} is not the overworld.
 */
public final class MountWorldMessages {

    /** Chat + action bar line for a summon refused in the overworld. */
    public static final String SUMMON_REFUSAL =
            "Mounts can't be called in the Overworld. "
                    + "They work in EliteMobs worlds.";

    /** Chat + action bar line for a mount dismissed on overworld entry. */
    public static final String ENTRY_DISMISSAL =
            "Your mount was dismissed. "
                    + "Mounts can't be in the Overworld.";

    private MountWorldMessages() {}

    /** True when this world is one of the configured overworld names. */
    public static boolean isOverworld(String worldName,
                                      List<String> overworldNames) {
        if (worldName == null || overworldNames == null) return false;
        for (String name : overworldNames) {
            if (name != null && name.equals(worldName)) return true;
        }
        return false;
    }
}
