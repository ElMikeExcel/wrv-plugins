package excelemfixes.dragondebug;

import java.util.Locale;

/**
 * Pure formatting and scope logic for dragon-vanish-debug. No Bukkit
 * or EliteMobs types, so every line shape and the scope predicate are
 * unit-tested.
 *
 * Absent values print as "-" (a field that does not apply) or "null"
 * (a DragonBattle accessor that returned null), as the brief's line
 * formats specify.
 */
public final class DragonDebugLines {

    public static final String TAG = "[DragonVanishDebug]";
    public static final String DASH = "-";
    public static final String UNAVAILABLE = "unavailable";

    private DragonDebugLines() {}

    /** A block position, or null when unknown. */
    public record Pos(double x, double y, double z) {}

    /** x,y,z with one decimal (Locale.ROOT, so the separator is always '.'). */
    public static String pos(Pos p) {
        if (p == null) return DASH;
        return String.format(Locale.ROOT, "%.1f,%.1f,%.1f", p.x(), p.y(), p.z());
    }

    /** Health with one decimal and no grouping (boss health can be ~6e12). */
    public static String hp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return String.valueOf(v);
        return String.format(Locale.ROOT, "%.1f", v);
    }

    /** "-" for a null or blank value, otherwise the value. */
    public static String orDash(String s) {
        return s == null || s.isBlank() ? DASH : s;
    }

    /** "null" for a null value, otherwise its string form. */
    public static String orNull(Object o) {
        return o == null ? "null" : String.valueOf(o);
    }

    /** DragonBattle summary: "absent" when the world has no battle. */
    public static String battle(boolean present, Pos exit, String respawnPhase,
                                String dragonUuid, boolean previouslyKilled) {
        if (!present) return "absent";
        return "exit=" + (exit == null ? "null" : pos(exit))
                + " respawn=" + orNull(respawnPhase)
                + " dragon=" + orNull(dragonUuid)
                + " prevKilled=" + previouslyKilled;
    }

    public static String watch(String world, String uuid, String phase, String bukkitHp,
                               String bukkitMaxHp, String emHp, Pos pos, String battle) {
        return TAG + " WATCH world=" + orDash(world)
                + " uuid=" + orDash(uuid)
                + " phase=" + orNull(phase)
                + " bukkitHP=" + orDash(bukkitHp) + "/" + orDash(bukkitMaxHp)
                + " emHP=" + (emHp == null ? UNAVAILABLE : emHp)
                + " pos=" + pos(pos)
                + " battle=" + battle;
    }

    public static String emRemove(String reason, String elite, String file, String emHp,
                                  String bukkitHp, Pos pos, String world, String phase) {
        return TAG + " EM_REMOVE reason=" + orNull(reason)
                + " elite=" + orDash(elite)
                + " file=" + orDash(file)
                + " emHP=" + (emHp == null ? UNAVAILABLE : emHp)
                + " bukkitHP=" + orDash(bukkitHp)
                + " pos=" + pos(pos)
                + " world=" + orDash(world)
                + " phase=" + orDash(phase);
    }

    public static String emDeath(String elite, String file, int damagers, String emHp,
                                 Pos pos, String world) {
        return TAG + " EM_DEATH elite=" + orDash(elite)
                + " file=" + orDash(file)
                + " damagers=" + damagers
                + " emHP=" + (emHp == null ? UNAVAILABLE : emHp)
                + " pos=" + pos(pos)
                + " world=" + orDash(world);
    }

    public static String bukkitDeath(String uuid, Pos pos, String world) {
        return TAG + " BUKKIT_DEATH uuid=" + orDash(uuid)
                + " pos=" + pos(pos)
                + " world=" + orDash(world);
    }

    public static String bukkitRemove(String cause, String uuid, Pos pos, String world) {
        return TAG + " BUKKIT_REMOVE cause=" + orNull(cause)
                + " uuid=" + orDash(uuid)
                + " pos=" + pos(pos)
                + " world=" + orDash(world);
    }

    public static String bootLine(int intervalTicks) {
        return TAG + " DEBUG BUILD - mirror-only dragon vanish instrumentation active (watch every "
                + intervalTicks + " ticks)";
    }

    /**
     * Scope for the EliteMobs events: the elite's entity is an
     * EnderDragon, OR its Bukkit entity type is ENDER_DRAGON, OR its
     * custom boss config filename contains the scope fragment
     * (case-insensitive; a blank fragment matches nothing).
     */
    public static boolean inScope(boolean entityIsEnderDragon, String bukkitTypeName,
                                  String configFilename, String scopeFragment) {
        if (entityIsEnderDragon) return true;
        if ("ENDER_DRAGON".equals(bukkitTypeName)) return true;
        if (configFilename == null || scopeFragment == null || scopeFragment.isBlank()) return false;
        return configFilename.toLowerCase(Locale.ROOT).contains(scopeFragment.toLowerCase(Locale.ROOT));
    }
}
