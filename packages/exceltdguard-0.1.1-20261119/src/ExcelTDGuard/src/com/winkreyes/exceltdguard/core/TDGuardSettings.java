package com.winkreyes.exceltdguard.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable settings snapshot (SCOPE.md section 4 config shape),
 * read at enable and at /exceltdguard reload, swapped whole.
 * Every value is clamped, never thrown - a typo degrades to the
 * nearest sane value, in the house settings style.
 *
 * Defaults carry the probe-verified TD world facts
 * (PROBE-RESULT.md section 5.3): exact hub name/key plus the
 * etd_ / minecraft:etd_ prefix rules for session clones.
 */
public record TDGuardSettings(
        Set<String> tdNames,
        Set<String> tdNamePrefixes,
        Set<String> tdKeys,
        Set<String> tdKeyPrefixes,
        Set<String> keepFlightPermissions,
        int sweepPeriodTicks,
        int snapshotMaxAgeDays,
        boolean debug,
        int entryFlightGuardMaxTicks) {

    public static final List<String> DEFAULT_TD_NAMES = List.of("etd_spawn");
    public static final List<String> DEFAULT_TD_NAME_PREFIXES = List.of("etd_");
    public static final List<String> DEFAULT_TD_KEYS = List.of("minecraft:etd_spawn");
    public static final List<String> DEFAULT_TD_KEY_PREFIXES = List.of("minecraft:etd_");
    public static final List<String> DEFAULT_KEEP_FLIGHT_PERMISSIONS =
            List.of("essentials.fly", "exceltdguard.keepflight");
    public static final int DEFAULT_SWEEP_PERIOD_TICKS = 100;
    public static final int DEFAULT_SNAPSHOT_MAX_AGE_DAYS = 30;
    public static final boolean DEFAULT_DEBUG = false;
    /** Entry flight guard window (0.1.1): 200 ticks = 10 s to reach the ground. */
    public static final int DEFAULT_ENTRY_FLIGHT_GUARD_MAX_TICKS = 200;

    public static TDGuardSettings defaults() {
        return of(null, null, null, null, null, null, null, null, null);
    }

    /**
     * Build from raw config values (null list/int/bool = key absent,
     * use default). An explicitly provided list is used as given
     * (normalized: trimmed, blanks dropped, duplicates collapsed) -
     * an explicitly empty list is honored, not second-guessed.
     * Sweep period clamps to [20, 72000] ticks; max age to [0, 3650]
     * days (0 = never purge); entry flight guard window clamps to
     * [20, 1200] ticks.
     */
    public static TDGuardSettings of(List<String> names, List<String> namePrefixes,
                                     List<String> keys, List<String> keyPrefixes,
                                     List<String> keepFlightPermissions,
                                     Integer sweepPeriodTicks, Integer snapshotMaxAgeDays,
                                     Boolean debug, Integer entryFlightGuardMaxTicks) {
        Set<String> n = normalize(names, DEFAULT_TD_NAMES);
        Set<String> np = normalize(namePrefixes, DEFAULT_TD_NAME_PREFIXES);
        Set<String> k = normalize(keys, DEFAULT_TD_KEYS);
        Set<String> kp = normalize(keyPrefixes, DEFAULT_TD_KEY_PREFIXES);
        Set<String> keep = normalize(keepFlightPermissions, DEFAULT_KEEP_FLIGHT_PERMISSIONS);
        int sweep = sweepPeriodTicks == null ? DEFAULT_SWEEP_PERIOD_TICKS
                : Math.max(20, Math.min(72000, sweepPeriodTicks));
        int age = snapshotMaxAgeDays == null ? DEFAULT_SNAPSHOT_MAX_AGE_DAYS
                : Math.max(0, Math.min(3650, snapshotMaxAgeDays));
        boolean dbg = debug != null ? debug : DEFAULT_DEBUG;
        int guard = entryFlightGuardMaxTicks == null ? DEFAULT_ENTRY_FLIGHT_GUARD_MAX_TICKS
                : Math.max(20, Math.min(1200, entryFlightGuardMaxTicks));
        return new TDGuardSettings(Set.copyOf(n), Set.copyOf(np), Set.copyOf(k),
                Set.copyOf(kp), Set.copyOf(keep), sweep, age, dbg, guard);
    }

    private static Set<String> normalize(List<String> raw, List<String> dflt) {
        Set<String> out = new LinkedHashSet<>();
        if (raw == null) {
            out.addAll(dflt);
            return out;
        }
        for (String s : new ArrayList<>(raw)) {
            if (s == null) continue;
            String t = s.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    public TDPredicate predicate() {
        return new TDPredicate(tdNames, tdNamePrefixes, tdKeys, tdKeyPrefixes);
    }
}
