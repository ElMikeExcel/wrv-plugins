/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.dragon;

import com.winkreyes.excelbosstrial.dragon.BattlePhase;
import com.winkreyes.excelbosstrial.dragon.ElitePhaseCarry;
import com.winkreyes.excelbosstrial.dragon.TrialStateMachine;

/**
 * v14 (Binder fix, C1): a simulated EliteMobs entity swap — the
 * exact composition DragonChapter.reconcile now runs
 * (ElitePhaseCarry.shouldCarry gate + TrialStateMachine.transferTo)
 * — keeps ONE trial identity across the swap: same phase, same
 * fired waves, same death state, only the tracked UUID changes.
 * The pre-fix path (finishBattle + startBattle) reset the fight to
 * a fresh PHASE1 trial at every transformation (150->160->170->180).
 */
public final class PhaseCarrySwapTest {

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

    /** A battle well into phase 2 on dragon "uuid-A": flipped out of
     *  phase 1, transition completed, waves 1+2 already fired. */
    private static TrialStateMachine phase2Battle() {
        TrialStateMachine m = new TrialStateMachine();
        m.startBattle("uuid-A");
        check(m.onDamage(250, 250) == TrialStateMachine.Verdict.FLIP,
                "setup: phase-1 lethal blow flips");
        m.completeTransition();
        m.commitWaves(0b011);
        return m;
    }

    public static void main(String[] args) {
        // --- the swap: successor inherits the SAME trial -----------
        TrialStateMachine m = phase2Battle();
        check(m.phase() == BattlePhase.PHASE2 && m.tracks("uuid-A"),
                "setup: phase 2 battle on uuid-A");

        // Reconcile sees uuid-B, does not track it, death never seen.
        check(ElitePhaseCarry.shouldCarry(m.hasBattle(), m.tracks("uuid-B"), false),
                "carry gate opens for a live battle, unseen death, untracked successor");
        m.transferTo("uuid-B");

        check(m.hasBattle(), "swap: battle still live after transfer");
        check(m.tracks("uuid-B") && !m.tracks("uuid-A"),
                "swap: machine now tracks the successor only");
        check("uuid-B".equals(m.dragonUuid()), "swap: tracked UUID is the successor");
        check(m.phase() == BattlePhase.PHASE2,
                "swap: phase 2 survives (NOT reset to phase 1)");
        check(m.wavesFiredMask() == 0b011, "swap: fired waves survive the swap");
        check(m.pendingWaveMask(0.10) == 0b100,
                "swap: only wave 3 still owed after the swap");
        check(!m.deathConsumed(), "swap: death state untouched by the swap");

        // The carried trial can still reach its ONE real death: a
        // phase-2 lethal blow is ALLOW_DEATH, where a fresh phase-1
        // trial would have answered FLIP instead.
        check(m.onDamage(100, 100) == TrialStateMachine.Verdict.ALLOW_DEATH,
                "swap: carried trial's lethal blow is the real death, not a flip");
        check(m.deathConsumed(), "swap: the one death is now consumed");

        // --- chained swaps: 150 -> 160 -> 170 -> 180 ----------------
        TrialStateMachine chain = new TrialStateMachine();
        chain.startBattle("uuid-150");
        chain.transferTo("uuid-160");
        chain.transferTo("uuid-170");
        chain.transferTo("uuid-180");
        check(chain.tracks("uuid-180") && chain.phase() == BattlePhase.PHASE1
                        && chain.hasBattle(),
                "chain: three swaps still one phase-1 trial on the final successor");

        // --- the gate stays shut where a fresh trial is correct -----
        check(!ElitePhaseCarry.shouldCarry(true, false, true),
                "gate: a SEEN death never carries (finish-then-fresh path stands)");
        check(!ElitePhaseCarry.shouldCarry(false, false, false),
                "gate: no live battle, nothing to carry");
        check(!ElitePhaseCarry.shouldCarry(true, true, false),
                "gate: the already-tracked dragon is not a successor");

        // --- transferTo guards ---------------------------------------
        TrialStateMachine idle = new TrialStateMachine();
        idle.transferTo("uuid-X");
        check(!idle.hasBattle() && idle.dragonUuid() == null,
                "transferTo on an idle machine is a no-op");
        TrialStateMachine same = phase2Battle();
        same.transferTo("uuid-A");
        check(same.tracks("uuid-A") && same.phase() == BattlePhase.PHASE2,
                "transferTo to the same UUID is a no-op");

        System.out.println("PhaseCarrySwapTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
