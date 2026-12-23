package excelemfixes.thornswatch;

import excelemfixes.thornswatch.ThornsWatchSettings.Scope;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.ToIntFunction;

/**
 * Pure formatting, scope, DYING-branch math and thorns arithmetic for
 * thorns-hit-watch. No Bukkit or EliteMobs types, so every line shape
 * and every predicate is unit-tested.
 *
 * Number convention (as in dragon-vanish-debug): Locale.ROOT, no
 * grouping, no exponent. Health values (hp, max, remainingAfter) print
 * with one decimal; damage values print with three decimals so small
 * vanilla-scale thorns hits stay readable.
 *
 * Absent values print as "-" (does not apply) or "unavailable(...)"
 * (could not be read, with the reason).
 */
public final class ThornsWatchLines {

    public static final String TAG = "[ThornsHitWatch]";
    public static final String DASH = "-";
    public static final String UNAVAILABLE = "unavailable";
    public static final String THORNS_CAUSE = "THORNS";
    /** EliteMobs' dragon DYING-branch constant: livingEntity.getHealth() - damage < 1.0. */
    public static final double DYING_MARGIN = 1.0;

    private static final DateTimeFormatter WALL =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.ROOT);

    private ThornsWatchLines() {}

    /**
     * One damage event as read at MONITOR.
     *
     * @param layer       "A" (EliteMobDamagedByPlayerEvent) or "B" (Bukkit damage event)
     * @param cause       DamageCause name, or null when not exposed
     * @param phase       phase number as text, "?" when the phase could not be matched, null when not a phase boss
     * @param damager     printable damager, null when none
     * @param base        layer B: getOriginalDamage(BASE); null when unread / layer A
     * @param damage      the event's damage (layer A: EliteMobDamagedByPlayerEvent.getDamage();
     *                    layer B: EntityDamageEvent.getDamage())
     * @param finalDamage layer B: getFinalDamage(); null when unread / layer A
     * @param hp          tracked HP at the event, or null when unavailable
     * @param hpNote      reason text when hp is null, e.g. "no-living-entity"
     * @param max         EliteEntity.getMaxHealth(), or null when unavailable
     * @param thorns      the damager player's total worn Thorns level, or null when not a player
     * @param crit        layer A: isCriticalStrike(); null for layer B
     * @param classAbilityBonus layer A: getClassAbilityBonusDamage(); null for layer B
     * @param dying       EliteEntity.isDying() at the event, or null when unread
     */
    public record Hit(String layer, long tick, String time, String cause, String elite, String file,
                      String phase, boolean dragon, String damager, Double base, double damage,
                      Double finalDamage, Double hp, String hpNote, Double max, Integer thorns,
                      Boolean crit, Double classAbilityBonus, boolean cancelled, Boolean dying) {}

    // ---- number formats ----

    /** Health: one decimal, no grouping, no exponent (boss health reaches ~1.8e13). */
    public static String hp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return String.valueOf(v);
        return String.format(Locale.ROOT, "%.1f", v);
    }

    /** Damage: three decimals, no grouping, no exponent. */
    public static String dmg(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return String.valueOf(v);
        return String.format(Locale.ROOT, "%.3f", v);
    }

    public static String wallTime(long epochMillis, ZoneId zone) {
        return WALL.format(Instant.ofEpochMilli(epochMillis).atZone(zone));
    }

    public static String orDash(String s) {
        return s == null || s.isBlank() ? DASH : s;
    }

    private static String optDmg(Double v) {
        return v == null ? DASH : dmg(v);
    }

    private static String optHp(Double v) {
        return v == null ? UNAVAILABLE : hp(v);
    }

    private static String optBool(Boolean b) {
        return b == null ? DASH : String.valueOf(b);
    }

    // ---- the DYING-branch condition ----

    /**
     * EliteMobs 10.9.29 EliteMobDamagedByPlayerEventFilter.onEliteMobAttacked,
     * dragon branch: {@code livingEntity.getHealth() - damage < 1.0}.
     * False when the HP is unavailable.
     */
    public static boolean entersDying(Double hp, double damage) {
        if (hp == null || Double.isNaN(hp) || Double.isNaN(damage)) return false;
        return hp - damage < DYING_MARGIN;
    }

    public static String remainingAfter(Double hp, double damage) {
        return hp == null ? UNAVAILABLE : hp(hp - damage);
    }

    // ---- scope ----

    /**
     * Dragons are in scope under every value; phase-bosses adds phase
     * bosses; all-elites takes every elite. THORNS-cause events bypass
     * scope entirely (they are the subject of the investigation).
     */
    public static boolean inScope(Scope scope, boolean dragon, boolean phaseBoss, boolean thornsCause) {
        if (thornsCause || dragon) return true;
        Scope s = scope == null ? ThornsWatchSettings.DEFAULT_SCOPE : scope;
        return switch (s) {
            case ALL_ELITES -> true;
            case PHASE_BOSSES -> phaseBoss;
            case DRAGONS -> false;
        };
    }

    public static boolean isThorns(String cause) {
        return THORNS_CAUSE.equals(cause);
    }

    // ---- thorns total ----

    /** Sum of the Thorns levels over the armor pieces; empty slots and negative levels count 0. */
    public static <T> int totalThorns(T[] armor, ToIntFunction<T> levelOf) {
        if (armor == null) return 0;
        int sum = 0;
        for (T piece : armor) {
            if (piece == null) continue;
            sum += Math.max(0, levelOf.applyAsInt(piece));
        }
        return sum;
    }

    // ---- lines ----

    /** HIT (or THORNS for a THORNS-cause event) line for either layer. */
    public static String hitLine(Hit h) {
        return TAG + " " + (isThorns(h.cause()) ? "THORNS" : "HIT") + " " + body(h);
    }

    /** The loud marker: the event's damage meets the DYING-branch entry condition. */
    public static String dyingEntryLine(Hit h) {
        return TAG + " DYING_ENTRY " + body(h);
    }

    private static String body(Hit h) {
        StringBuilder b = new StringBuilder();
        b.append("layer=").append(orDash(h.layer()))
                .append(" tick=").append(h.tick())
                .append(" time=").append(orDash(h.time()))
                .append(" cause=").append(h.cause() == null ? UNAVAILABLE : h.cause())
                .append(" elite=\"").append(h.elite() == null ? "" : h.elite()).append('"')
                .append(" file=").append(orDash(h.file()))
                .append(" phase=").append(orDash(h.phase()))
                .append(" dragon=").append(h.dragon())
                .append(" damager=").append(orDash(h.damager()));
        boolean layerB = "B".equals(h.layer());
        if (layerB) b.append(" base=").append(optDmg(h.base()));
        b.append(" damage=").append(dmg(h.damage()));
        if (layerB) b.append(" final=").append(optDmg(h.finalDamage()));
        b.append(" hp=").append(h.hp() != null ? hp(h.hp())
                        : UNAVAILABLE + "(" + (h.hpNote() == null ? "unknown" : h.hpNote()) + ")")
                .append(" max=").append(optHp(h.max()))
                .append(" remainingAfter=").append(remainingAfter(h.hp(), h.damage()))
                .append(" thorns=").append(h.thorns() == null ? DASH : String.valueOf(h.thorns()));
        if (!layerB) {
            b.append(" crit=").append(optBool(h.crit()))
                    .append(" classAbilityBonus=").append(optDmg(h.classAbilityBonus()));
        }
        b.append(" cancelled=").append(h.cancelled())
                .append(" dying=").append(optBool(h.dying()));
        return b.toString();
    }

    public static String bootLine(Scope scope) {
        return TAG + " thorns-hit-watch active (scope="
                + (scope == null ? ThornsWatchSettings.DEFAULT_SCOPE : scope).key() + ")";
    }

    public static String inertNoEliteMobsLine() {
        return TAG + " INERT - thorns-hit-watch is enabled but EliteMobs is absent; no listeners registered";
    }
}
