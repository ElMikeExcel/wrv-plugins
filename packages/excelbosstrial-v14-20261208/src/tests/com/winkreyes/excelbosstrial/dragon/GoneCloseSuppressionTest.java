/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.dragon;

import com.winkreyes.excelbosstrial.core.EncounterRetention;
import com.winkreyes.excelbosstrial.dragon.ElitePhaseCarry;
import com.winkreyes.excelbosstrial.dragon.TrialStateMachine;
import java.util.HashSet;
import java.util.Set;

/**
 * v14 (Binder fix, C2): the "gone from its loaded area" close is
 * SUPPRESSED for carried encounters. This harness mirrors the exact
 * composition the live code runs:
 *   DragonChapter.reconcile carry branch: transferTo(successor) +
 *     carriedFromUuids.add(oldUuid)   (wasCarriedFrom reads the set)
 *   ExcelBossTrial.maintenance prune:  carriedGone =
 *     ElitePhaseCarry.suppressGoneClose(wasCarriedFrom(id), found,
 *     areaLoaded); a PRUNE with carriedGone evaporates the ledger
 *     WITHOUT snapshotCloseRecord / the gone-close log line.
 *
 * The 4-phase test: the Binder chain has FOUR dragon levels
 * (150 -> 160 -> 170 -> 180, three transformations). At EVERY
 * transformation the replaced dragon, missing in its loaded area
 * at the gone-streak, would have met EncounterRetention's PRUNE -
 * and at every one the suppression must hold, so no transformation
 * ever records a CLOSED_NO_VERDICT gone close.
 */
public final class GoneCloseSuppressionTest {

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

    /** One maintenance pass for a missing boss in a loaded area at
     *  the full gone-streak: the unsuppressed decision is PRUNE. */
    private static boolean wouldPruneGone(boolean found, boolean areaLoaded) {
        return EncounterRetention.decide(found, false, areaLoaded,
                EncounterRetention.GONE_STREAK, 0L, 1_000L,
                EncounterRetention.DEFAULT_TTL_MS)
                == EncounterRetention.Decision.PRUNE;
    }

    public static void main(String[] args) {
        String[] levels = {"uuid-150", "uuid-160", "uuid-170", "uuid-180"};

        // --- the 4-phase chain: suppression at every transformation --
        TrialStateMachine m = new TrialStateMachine();
        Set<String> carriedFrom = new HashSet<>(); // DragonChapter's set
        m.startBattle(levels[0]);
        for (int i = 0; i < levels.length - 1; i++) {
            String oldUuid = m.dragonUuid();
            check(oldUuid.equals(levels[i]), "phase chain: tracking level " + levels[i]);
            // C1 carry composition, as reconcile runs it.
            check(ElitePhaseCarry.shouldCarry(m.hasBattle(), m.tracks(levels[i + 1]), false),
                    "phase chain: carry gate opens " + levels[i] + " -> " + levels[i + 1]);
            m.transferTo(levels[i + 1]);
            carriedFrom.add(oldUuid);
            // The replaced dragon is now missing, its area loaded, at
            // the gone-streak: unsuppressed this PRUNEs as "gone".
            check(wouldPruneGone(false, true),
                    "phase chain: unsuppressed prune WOULD fire for " + levels[i]);
            check(ElitePhaseCarry.suppressGoneClose(
                            carriedFrom.contains(oldUuid), false, true),
                    "phase chain: gone close SUPPRESSED for carried " + levels[i]);
            check(m.hasBattle() && m.tracks(levels[i + 1]),
                    "phase chain: trial lives on under " + levels[i + 1]);
        }
        check(carriedFrom.size() == 3 && carriedFrom.contains("uuid-150")
                        && carriedFrom.contains("uuid-160") && carriedFrom.contains("uuid-170")
                        && !carriedFrom.contains("uuid-180"),
                "phase chain: exactly the three replaced dragons are carried-from");

        // --- every other close shape is untouched -------------------
        check(!ElitePhaseCarry.suppressGoneClose(false, false, true),
                "non-carried missing boss in a loaded area still closes as gone");
        check(wouldPruneGone(false, true),
                "non-carried missing boss still meets the gone PRUNE");
        check(!ElitePhaseCarry.suppressGoneClose(true, true, true),
                "carried but entity FOUND (alive): no suppression");
        check(!ElitePhaseCarry.suppressGoneClose(true, true, false),
                "carried but entity found: no suppression regardless of area");
        // A found DEAD entity prunes through the dead path in the
        // host (carriedGone requires !dead there); the predicate
        // itself keys on found, so a dead (found) entity never
        // suppresses.
        check(EncounterRetention.decide(true, true, true, 0, 0L, 1_000L,
                        EncounterRetention.DEFAULT_TTL_MS)
                        == EncounterRetention.Decision.PRUNE,
                "found dead entity still prunes");
        check(!ElitePhaseCarry.suppressGoneClose(true, false, false),
                "carried, missing, area UNLOADED: no gone suppression (TTL path stands)");
        check(EncounterRetention.decide(false, false, false, 0, 0L,
                        EncounterRetention.DEFAULT_TTL_MS + 1_000L,
                        EncounterRetention.DEFAULT_TTL_MS)
                        == EncounterRetention.Decision.PRUNE,
                "unloaded-area encounter still ends by the TTL close");
        check(!ElitePhaseCarry.suppressGoneClose(false, false, false),
                "nothing carried, nothing found, nothing loaded: no suppression");

        // --- finish clears the carried set (DragonChapter.finishBattle)
        carriedFrom.clear();
        check(!ElitePhaseCarry.suppressGoneClose(carriedFrom.contains("uuid-150"), false, true),
                "after the battle finishes, a stale UUID no longer suppresses");

        System.out.println("GoneCloseSuppressionTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
