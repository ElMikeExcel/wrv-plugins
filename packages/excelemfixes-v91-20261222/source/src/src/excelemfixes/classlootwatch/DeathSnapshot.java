package excelemfixes.classlootwatch;

import java.util.List;
import java.util.UUID;

/**
 * What the EliteMobs reader saw on one boss death, as plain values
 * (no Bukkit or EliteMobs types), so the decision logic is unit-tested
 * headless.
 *
 * @param bossId            the boss config filename (EM's identity), or "" if unknown
 * @param bossName          the boss display name, color codes stripped
 * @param instanced         the boss is an EliteMobs InstancedBossEntity
 * @param bossClassLoot     the dying boss config's classLoot flag
 * @param globalClassLoot   EM's global class-loot switch; null = could not be read
 * @param encounterMax      EM's gate denominator; null = not available
 * @param denominatorSource where encounterMax came from (for the log)
 * @param damagers          EM's recorded damagers for this boss
 */
public record DeathSnapshot(String bossId,
                            String bossName,
                            boolean instanced,
                            boolean bossClassLoot,
                            Boolean globalClassLoot,
                            Double encounterMax,
                            String denominatorSource,
                            List<Damager> damagers) {

    /**
     * Dungeon lockout state of one damager, derived after EliteMobs'
     * own lockout handler (priority LOW) has run on this death.
     */
    public enum Lockout {
        /** EM wrote a fresh lockout for this player on this kill. */
        FRESH,
        /** The player was already locked out before this kill (EM's class loot skips them). */
        ALREADY_LOCKED,
        /** This boss's dungeon writes no lockout. */
        NONE,
        /** Could not be determined from the API. */
        UNKNOWN
    }

    /** One damager: name, id, EM's recorded damage (null = unreadable), lockout state. */
    public record Damager(String name, UUID uuid, Double recordedDamage, Lockout lockout) {}
}
