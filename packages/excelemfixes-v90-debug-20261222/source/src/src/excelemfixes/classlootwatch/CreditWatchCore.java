package excelemfixes.classlootwatch;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The decision logic of class-loot-credit-watch, free of Bukkit and
 * EliteMobs types. Given the settings and (lazily) a snapshot of one
 * boss death, it returns the log lines to write and the player
 * warnings to send. It never touches loot, damage, lockouts or the
 * event: its only outputs are text.
 */
public final class CreditWatchCore {

    public static final String TAG = "[ClassLootCreditWatch]";

    /** A warning to send to one player. */
    public record Warning(UUID uuid, String playerName, String message) {}

    /** Everything one death produces. */
    public record Outcome(List<String> logLines, List<Warning> warnings) {
        public static final Outcome NONE = new Outcome(List.of(), List.of());
        public boolean isEmpty() {
            return logLines.isEmpty() && warnings.isEmpty();
        }
    }

    private CreditWatchCore() {}

    /**
     * @param settings the live settings
     * @param snapshot read only when the module is on, so a toggled-off
     *                 module never even reads the boss
     */
    public static Outcome evaluate(CreditWatchSettings settings, Supplier<DeathSnapshot> snapshot) {
        if (settings == null || !settings.enabled()) return Outcome.NONE;
        DeathSnapshot s = snapshot.get();
        if (s == null) return Outcome.NONE;
        if (!s.instanced()) return Outcome.NONE;
        if (!s.bossClassLoot()) return Outcome.NONE;
        // Global switch: skip only when EM positively says class loot is off.
        if (Boolean.FALSE.equals(s.globalClassLoot())) return Outcome.NONE;
        if (s.damagers() == null || s.damagers().isEmpty()) return Outcome.NONE;

        List<String> lines = new ArrayList<>();
        List<Warning> warnings = new ArrayList<>();
        String required = ShareMath.percent(settings.gateShare());
        for (DeathSnapshot.Damager d : s.damagers()) {
            if (d == null) continue;
            ShareMath.Result r = ShareMath.evaluate(d.recordedDamage(), s.encounterMax(),
                    settings.gateShare());
            lines.add(line(s, d, r, required));
            if (settings.warnPlayers() && shouldWarn(r, d.lockout())) {
                warnings.add(new Warning(d.uuid(), d.name(),
                        message(settings.warnMessage(), s, d, r, required)));
            }
        }
        return new Outcome(List.copyOf(lines), List.copyOf(warnings));
    }

    /**
     * Warn a player who FAILED the gate and was freshly locked out by
     * this kill. When the lockout state cannot be read, warn anyway
     * (the brief's approximation: every under-gate damager). An
     * UNKNOWN verdict is never warned: there is no exact share to state.
     */
    static boolean shouldWarn(ShareMath.Result r, DeathSnapshot.Lockout lockout) {
        if (r.verdict() != ShareMath.Verdict.FAIL) return false;
        return lockout == DeathSnapshot.Lockout.FRESH || lockout == DeathSnapshot.Lockout.UNKNOWN
                || lockout == null;
    }

    static String line(DeathSnapshot s, DeathSnapshot.Damager d, ShareMath.Result r, String required) {
        return TAG
                + " boss=" + nz(s.bossId())
                + " name=\"" + nz(s.bossName()) + "\""
                + " player=" + nz(d.name())
                + " damage=" + ShareMath.amount(d.recordedDamage())
                + " encounterMax=" + ShareMath.amount(s.encounterMax())
                + " denominator=" + nz(s.denominatorSource())
                + " share=" + ShareMath.percent(r.share())
                + " gate=" + required
                + " verdict=" + r.verdict()
                + " lockout=" + (d.lockout() == null ? DeathSnapshot.Lockout.UNKNOWN : d.lockout());
    }

    static String message(String template, DeathSnapshot s, DeathSnapshot.Damager d,
                          ShareMath.Result r, String required) {
        String bossLabel = s.bossName() == null || s.bossName().isBlank() ? nz(s.bossId()) : s.bossName();
        return template
                .replace("{player}", nz(d.name()))
                .replace("{boss}", bossLabel)
                .replace("{share}", ShareMath.percent(r.share()))
                .replace("{required}", required)
                .replace("{damage}", ShareMath.amount(d.recordedDamage()))
                .replace("{encounter-max}", ShareMath.amount(s.encounterMax()));
    }

    private static String nz(String v) {
        return v == null || v.isEmpty() ? "?" : v;
    }
}
