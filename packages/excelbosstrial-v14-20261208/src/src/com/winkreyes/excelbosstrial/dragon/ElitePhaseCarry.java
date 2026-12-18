/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.dragon;

/**
 * v14 (Binder fix, FO-DROP-1796704453813): pure rules for the
 * ExcelBossTrial x EliteMobs Binder of Worlds interaction.
 *
 * EliteMobs phase transformations (levels 150 -> 160 -> 170 -> 180)
 * REPLACE the boss dragon entity: a new UUID appears in the same
 * dungeon world while the old one vanishes. Three v13 behaviours
 * broke on that shape (live proof 2026-12-07, Binder sanctum):
 *  (1) DragonChapter treated the successor as a brand-new battle:
 *      it finished the old trial and registered a fresh PHASE1
 *      trial, resetting the fight at every transformation.
 *  (2) The generic encounter prune closed the old dragon's ledger
 *      CLOSED_NO_VERDICT ("gone from its loaded area") seconds
 *      after the transformation, and the successor opened a fresh
 *      ledger whose pool was priced off the EliteMobs-scaled
 *      MAX_HEALTH attribute value (1,127,428,915,200 observed) -
 *      a corrupted pool no verdict can ever judge.
 *  (3) The per-event damage cap (45 HP) and the danger judge made
 *      ExcelTestGear proofs impossible: a 992-damage test sword
 *      was trimmed to 45, and the test armor's Thorns 10 was
 *      judged anomalous and ended the trial.
 *
 * Decisions encoded here:
 *  - CARRY, never restart: a successor dragon in the same world
 *    while a battle is live (and its death was NOT seen) IS the
 *    same battle. The trial state machine transfers to the new
 *    UUID with phase, waves and death state intact.
 *  - POOL CLAMP: an encounter pool for a dragon is clamped to
 *    MAX_SANE_POOL. EliteMobs attribute scaling is display/health
 *    machinery, not a BossTrial share denominator.
 *  - TESTER EXEMPTION (v14 D, gated TEST INSTRUMENTATION - not a
 *    player feature): the per-event cap exemption fires ONLY when
 *    ALL THREE conditions hold at once: the config gate
 *    testmode.cap-exempt.enabled is ON (default OFF), the damager
 *    carries the in-game tester scoreboard tag (TESTER_TAG), AND
 *    the damager's account is on the config tester list
 *    testmode.cap-exempt.testers (default EMPTY). Any missing
 *    condition = capped exactly as normal. Test gear is an
 *    operator proof tool, not player damage; capping it makes
 *    staged proofs mathematically impossible, which is the exact
 *    failure the Binder proof hit. Player damage is unchanged.
 */
public final class ElitePhaseCarry {

    /** Highest pool a dragon encounter may open with: 90,000 HP -
     *  MIKE'S CALL (Dec 8, 2026): the highest pool on the card, so
     *  the fight is hard: at the pre-existing 45 HP/hit governor
     *  (untouched by this clamp - no player damage rule changes)
     *  90,000 HP is a floor of 2,000 capped hits to clear. The
     *  clamp only ceilings the health-POOL math, rejecting the
     *  1.1e12-scale corruption an EliteMobs-scaled attribute
     *  value produces on a phase re-registration. */
    public static final double MAX_SANE_POOL = 90_000.0;

    private ElitePhaseCarry() {
    }

    /** True when a successor dragon should inherit the live battle:
     *  a battle is active, the new dragon is a different entity,
     *  and the old dragon's death was never seen. A seen death is
     *  a real end (the caller keeps the finish-then-fresh path). */
    public static boolean shouldCarry(boolean hasBattle, boolean tracksNew,
                                      boolean deathSeen) {
        return hasBattle && !tracksNew && !deathSeen;
    }

    /** v14 (Binder fix, C2): true when the generic encounter prune's
     *  "gone from its loaded area" close must be SUPPRESSED for an
     *  encounter: the encounter's dragon was carried to a successor
     *  by a phase transformation (C1), so the old entity is missing
     *  precisely because it was REPLACED, not because it is gone.
     *  The shape is exact: a carried encounter, its entity not
     *  found, and its last-seen area loaded - the same shape that,
     *  unsuppressed, meets the gone-streak and records a
     *  CLOSED_NO_VERDICT close seconds after a transformation.
     *  Every other close is untouched: a found (dead) entity still
     *  prunes, an unloaded-area encounter still ends by the TTL
     *  close, and a non-carried missing boss in a loaded area still
     *  closes as gone exactly as before. */
    public static boolean suppressGoneClose(boolean carried, boolean entityFound,
                                            boolean areaLoaded) {
        return carried && !entityFound && areaLoaded;
    }

    /** Clamp an encounter opening pool into sane space. Non-finite
     *  or non-positive pools fall back to the fallback pool. */
    public static double clampPool(double pool, double fallback) {
        if (Double.isNaN(pool) || Double.isInfinite(pool) || pool <= 0.0) {
            return fallback;
        }
        return Math.min(pool, MAX_SANE_POOL);
    }

    /** The in-game scoreboard tag a tester account must carry
     *  (alongside the config gate + tester list) for the cap
     *  exemption: /tag <player> add excelbosstrial_tester. */
    public static final String TESTER_TAG = "excelbosstrial_tester";

    /** Tester exemption for the per-event cap (v14 D): gated test
     *  instrumentation ONLY. Exempt iff the config gate is on AND
     *  the damager carries the tester tag AND the damager's
     *  account is listed. Any missing condition = NOT exempt =
     *  capped exactly as normal. */
    public static boolean capExempt(boolean gateEnabled, boolean hasTesterTag,
                                    boolean accountListed) {
        return gateEnabled && hasTesterTag && accountListed;
    }
}
