/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.dragon;

import com.winkreyes.excelbosstrial.dragon.ElitePhaseCarry;

/**
 * v14 (Binder fix, B): the pool clamp on the EXACT overflow value
 * observed live in the Binder sanctum on Dec 7, 2026 -
 * 1,127,428,915,200.0, priced off a phase successor's
 * EliteMobs-scaled MAX_HEALTH attribute on re-registration.
 * Mike's call (Dec 8, 2026): the pool ceiling is 90,000 HP -
 * 2,000 capped hits at the pre-existing 45 HP/hit governor
 * (the governor itself is untouched by this row; no player
 * damage rule changes). The clamped result must equal 90,000.
 */
public final class PoolClampOverflowTest {

    private static int passed;
    private static int failed;

    private static void check(boolean cond, String label) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + label);
        }
    }

    /** The observed live overflow (Binder sanctum, Dec 7, 2026). */
    private static final double OBSERVED_OVERFLOW = 1127428915200.0;

    public static void main(String[] args) {
        // --- the headline case: observed overflow -> Mike's pool --
        check(ElitePhaseCarry.MAX_SANE_POOL == 90_000.0,
                "ceiling is Mike's number: 90,000 HP");
        check(ElitePhaseCarry.clampPool(OBSERVED_OVERFLOW, 250.0) == 90_000.0,
                "observed overflow 1127428915200.0 clamps to exactly 90,000");
        check(ElitePhaseCarry.clampPool(OBSERVED_OVERFLOW, 90_000.0) == 90_000.0,
                "observed overflow clamps to 90,000 with the phase-pool fallback too");
        check(90_000.0 / 45.0 == 2_000.0,
                "90,000 HP at the 45/hit governor is a 2,000-hit floor");

        // --- sane pools pass through untouched ----------------------
        check(ElitePhaseCarry.clampPool(90_000.0, 250.0) == 90_000.0,
                "a pool exactly at the ceiling is unchanged");
        check(ElitePhaseCarry.clampPool(45_000.0, 250.0) == 45_000.0,
                "a pool under the ceiling is unchanged");
        check(ElitePhaseCarry.clampPool(250.0, 250.0) == 250.0,
                "the vanilla-scale phase pool is unchanged");

        // --- corrupted inputs fall back, never price a ledger -------
        check(ElitePhaseCarry.clampPool(Double.NaN, 250.0) == 250.0,
                "NaN pool falls back to the fallback pool");
        check(ElitePhaseCarry.clampPool(Double.POSITIVE_INFINITY, 250.0) == 250.0,
                "infinite pool falls back to the fallback pool");
        check(ElitePhaseCarry.clampPool(0.0, 250.0) == 250.0,
                "zero pool falls back to the fallback pool");
        check(ElitePhaseCarry.clampPool(-1.0, 250.0) == 250.0,
                "negative pool falls back to the fallback pool");

        System.out.println("PoolClampOverflowTest: " + passed + " passed, "
                + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
