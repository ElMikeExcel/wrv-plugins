import excelemfixes.bedrockabilities.BridgeSlot;
import excelemfixes.bedrockabilities.SwapMachine;

import java.util.EnumSet;

/**
 * The hotbar-swap state machine's truth table (ExcelEMFixes
 * v35, bedrock-abilities): engage legality (every section
 * 5.2 refusal plus the happy path), every restore trigger
 * from SWAPPED reaching a restore outcome, fire inputs from
 * NORMAL doing nothing, the two death branches, and
 * double-toggle spam settling in a defined state.
 */
public final class SwapMachineTest {

    private static final SwapMachine.EngageCheck OK = SwapMachine.EngageCheck.OK;

    public static void run() {
        System.out.println("== SwapMachineTest ==");
        engageLegality();
        wandRefusal();
        toggleAndRestorePaths();
        fireInputs();
        deathBranches();
        spamSettles();
    }

    /**
     * v37: a Magic wand in hotbar slots 1-3 refuses the
     * engage - the seam reports WAND_IN_SWAP_SLOTS when
     * WandCheck finds a wand in any of slots 1-3 (the seam
     * scans all three; the machine side is slot-agnostic,
     * one check value covers slots 1, 2 and 3). The refusal
     * must carry the check, leave the machine NORMAL (no
     * vault is ever built on a refusal - the seam builds it
     * only on ENGAGE), name the destination slots 4-9 in
     * its line, and behave identically through the toggle
     * door. A refused player can still engage the moment
     * the wand moves (the seam then reports OK).
     */
    private static void wandRefusal() {
        SwapMachine.EngageCheck wand = SwapMachine.EngageCheck.WAND_IN_SWAP_SLOTS;
        SwapMachine m = new SwapMachine();
        SwapMachine.Outcome o = m.engage(wand);
        Check.eq(SwapMachine.Action.REFUSE, o.action(),
                "wand in slots 1-3 refuses the engage");
        Check.eq(wand, o.check(), "wand refusal carries its check");
        Check.ok(!m.isSwapped(), "still NORMAL after the wand refusal");
        String line = SwapMachine.refusalLine(wand);
        Check.ok(line != null && line.contains("4-9"),
                "wand refusal line names slots 4-9 as the destination");
        Check.ok(line != null && line.toLowerCase().contains("wand"),
                "wand refusal line names the wand");

        SwapMachine t = new SwapMachine();
        Check.eq(SwapMachine.Action.REFUSE, t.toggle(wand).action(),
                "toggle with a wand in slots 1-3 refuses the same way");
        Check.ok(!t.isSwapped(), "toggle refusal leaves the machine NORMAL");
        Check.eq(SwapMachine.Action.ENGAGE, t.engage(OK).action(),
                "engage succeeds once the wand is out of slots 1-3 (OK)");
    }

    private static void engageLegality() {
        for (SwapMachine.EngageCheck check : EnumSet.complementOf(
                EnumSet.of(OK))) {
            SwapMachine m = new SwapMachine();
            SwapMachine.Outcome o = m.engage(check);
            Check.eq(SwapMachine.Action.REFUSE, o.action(),
                    "engage refused for " + check);
            Check.eq(check, o.check(), "refusal carries its check " + check);
            Check.ok(!m.isSwapped(), "still NORMAL after refusal " + check);
            Check.ok(SwapMachine.refusalLine(check) != null
                            && !SwapMachine.refusalLine(check).isBlank(),
                    "a player-readable refusal line exists for " + check);
        }
        Check.eq(null, SwapMachine.refusalLine(OK), "no refusal line for OK");

        SwapMachine m = new SwapMachine();
        Check.eq(SwapMachine.Action.ENGAGE, m.engage(OK).action(),
                "engage OK engages");
        Check.ok(m.isSwapped(), "SWAPPED after engage");
        Check.eq(SwapMachine.Action.NONE, m.engage(OK).action(),
                "a second engage while SWAPPED is a no-op");
    }

    private static void toggleAndRestorePaths() {
        SwapMachine m = new SwapMachine();
        Check.eq(SwapMachine.Action.ENGAGE, m.toggle(OK).action(),
                "toggle from NORMAL engages");
        Check.eq(SwapMachine.Action.RESTORE, m.toggle(OK).action(),
                "toggle from SWAPPED restores");
        Check.ok(!m.isSwapped(), "NORMAL after the toggle-off");

        // Every plain restore trigger from SWAPPED restores.
        SwapMachine m2 = new SwapMachine();
        m2.engage(OK);
        Check.eq(SwapMachine.Action.RESTORE, m2.restore().action(),
                "restore trigger from SWAPPED restores");
        Check.eq(SwapMachine.Action.NONE, m2.restore().action(),
                "restore from NORMAL is a no-op");
        Check.eq(SwapMachine.Action.NONE, m2.disengage().action(),
                "disengage from NORMAL is a no-op");

        SwapMachine m3 = new SwapMachine();
        m3.engage(OK);
        Check.eq(SwapMachine.Action.RESTORE, m3.disengage().action(),
                "disengage from SWAPPED restores");
    }

    private static void fireInputs() {
        SwapMachine m = new SwapMachine();
        Check.eq(SwapMachine.Action.NONE, m.fireAttack(0).action(),
                "fire from NORMAL does nothing (attack)");
        Check.eq(SwapMachine.Action.NONE, m.fireUse(1).action(),
                "fire from NORMAL does nothing (use)");

        m.engage(OK);
        Check.eq(BridgeSlot.SIGNATURE, m.fireAttack(0).slot(),
                "held slot 1 attack fires Signature");
        Check.eq(BridgeSlot.UTILITY, m.fireAttack(1).slot(),
                "held slot 2 attack fires Utility");
        Check.eq(BridgeSlot.MOBILITY, m.fireAttack(2).slot(),
                "held slot 3 attack fires Mobility");
        Check.eq(BridgeSlot.SIGNATURE, m.fireUse(0).slot(),
                "held slot 1 use fires Signature");
        Check.eq(BridgeSlot.UTILITY, m.fireUse(1).slot(),
                "held slot 2 use fires Utility");
        Check.eq(BridgeSlot.MOBILITY, m.fireUse(2).slot(),
                "held slot 3 use fires Mobility");
        for (int slot = 3; slot <= 8; slot++) {
            Check.eq(SwapMachine.Action.NONE, m.fireAttack(slot).action(),
                    "held slot " + (slot + 1) + " is ordinary play");
        }
        Check.ok(m.isSwapped(), "firing never changes the swap state");
    }

    private static void deathBranches() {
        SwapMachine drops = new SwapMachine();
        drops.engage(OK);
        Check.eq(SwapMachine.Action.RESTORE_TO_DROPS,
                drops.death(false).action(),
                "death without keepInventory sends the items to the drops");
        Check.ok(!drops.isSwapped(), "NORMAL after a drops death");
        Check.eq(SwapMachine.Action.NONE, drops.respawn().action(),
                "respawn after a drops death has nothing to restore");

        SwapMachine kept = new SwapMachine();
        kept.engage(OK);
        Check.eq(SwapMachine.Action.KEEP_THROUGH_DEATH,
                kept.death(true).action(),
                "death with keepInventory keeps the vault");
        Check.ok(kept.isSwapped(), "still SWAPPED through a keepInventory death");
        Check.eq(SwapMachine.Action.RESTORE, kept.respawn().action(),
                "respawn after a keepInventory death restores");
        Check.ok(!kept.isSwapped(), "NORMAL after the respawn restore");

        SwapMachine normal = new SwapMachine();
        Check.eq(SwapMachine.Action.NONE, normal.death(false).action(),
                "death while NORMAL is untouched");
        Check.eq(SwapMachine.Action.NONE, normal.death(true).action(),
                "keepInventory death while NORMAL is untouched");
    }

    private static void spamSettles() {
        SwapMachine m = new SwapMachine();
        for (int i = 0; i < 10; i++) {
            m.toggle(OK);
        }
        Check.ok(!m.isSwapped(), "ten toggles settle NORMAL (even count)");
        Check.eq(SwapMachine.Action.ENGAGE, m.toggle(OK).action(),
                "the eleventh toggle engages cleanly");
        Check.ok(m.isSwapped(), "SWAPPED after the odd toggle");
        m.reset();
        Check.ok(!m.isSwapped(), "reset drops all state");
        Check.eq(SwapMachine.Action.NONE, m.restore().action(),
                "no restore is owed after a reset");
    }
}
