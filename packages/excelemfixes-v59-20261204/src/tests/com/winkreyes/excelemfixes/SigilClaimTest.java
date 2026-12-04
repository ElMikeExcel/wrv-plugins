import excelemfixes.bedrockabilities.SigilClaimGate;
import excelemfixes.bedrockabilities.SigilClaimMachine;

import java.util.UUID;

/**
 * The Class Sigil claim (ExcelEMFixes v38): the gate's truth
 * table and the review ledger's lifecycle. The brief's four
 * cases, at the decision level:
 *  - no class                       -> NO_CLASS (refused)
 *  - class + no sigil               -> OK (claim succeeds)
 *  - class + sigil possessed        -> ALREADY_OWNED (refused)
 *  - class + sigil lost since       -> OK again (re-claimable)
 * plus the owner/system states (toggle off, sigil leg down,
 * class system down) and the arm/confirm window discipline:
 * confirm consumes exactly once, an expired review never
 * delivers, and re-arming replaces the old review.
 */
public final class SigilClaimTest {

    public static void run() {
        System.out.println("== SigilClaimTest ==");
        gateTruthTable();
        reviewLifecycle();
    }

    private static void gateTruthTable() {
        // The brief's four cases.
        Check.eq(SigilClaimGate.Decision.NO_CLASS,
                SigilClaimGate.decide(true, true, true, false, false),
                "no class = refused (NO_CLASS)");
        Check.eq(SigilClaimGate.Decision.OK,
                SigilClaimGate.decide(true, true, true, true, false),
                "class + no sigil = claimable (OK)");
        Check.eq(SigilClaimGate.Decision.ALREADY_OWNED,
                SigilClaimGate.decide(true, true, true, true, true),
                "class + sigil possessed = refused (ALREADY_OWNED)");
        Check.eq(SigilClaimGate.Decision.OK,
                SigilClaimGate.decide(true, true, true, true, false),
                "class + sigil lost = claimable again (OK)");

        // Precedence: no-class is reported before possession, and
        // possession never masks a missing class.
        Check.eq(SigilClaimGate.Decision.NO_CLASS,
                SigilClaimGate.decide(true, true, true, false, true),
                "no class + sigil in a box somewhere = still NO_CLASS");

        // Owner / system states.
        Check.eq(SigilClaimGate.Decision.DISABLED,
                SigilClaimGate.decide(false, true, true, true, false),
                "claim toggle off = DISABLED, ahead of every other check");
        Check.eq(SigilClaimGate.Decision.UNAVAILABLE,
                SigilClaimGate.decide(true, false, true, true, false),
                "sigil leg down = UNAVAILABLE");
        Check.eq(SigilClaimGate.Decision.UNAVAILABLE,
                SigilClaimGate.decide(true, true, false, true, false),
                "class system down = UNAVAILABLE");
        Check.eq(SigilClaimGate.Decision.UNAVAILABLE,
                SigilClaimGate.decide(true, false, false, false, true),
                "everything down = UNAVAILABLE (never a guess)");
    }

    private static void reviewLifecycle() {
        SigilClaimMachine machine = new SigilClaimMachine();
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        long t0 = 1_000_000L;

        Check.eq(SigilClaimMachine.ConfirmState.NOT_ARMED,
                machine.consume(player, t0),
                "confirm with nothing armed = NOT_ARMED");
        Check.ok(!machine.peek(player, t0), "peek: nothing armed");

        machine.arm(player, t0);
        Check.ok(machine.peek(player, t0 + 29_999L),
                "armed review is live inside the window");
        Check.eq(SigilClaimMachine.ConfirmState.READY,
                machine.consume(player, t0 + 30_000L),
                "confirm at the window edge = READY");
        Check.eq(SigilClaimMachine.ConfirmState.NOT_ARMED,
                machine.consume(player, t0 + 30_000L),
                "a review confirms exactly once");

        machine.arm(player, t0);
        Check.eq(SigilClaimMachine.ConfirmState.EXPIRED,
                machine.consume(player, t0 + 30_001L),
                "confirm after the window = EXPIRED, never a delivery");
        Check.ok(!machine.peek(player, t0 + 30_001L),
                "an expired review is dropped on sight");

        // Re-arming replaces: the second arm's clock governs.
        machine.arm(player, t0);
        machine.arm(player, t0 + 20_000L);
        Check.eq(SigilClaimMachine.ConfirmState.READY,
                machine.consume(player, t0 + 45_000L),
                "re-arm replaces the old review (new window governs)");

        // Per-player isolation + forget.
        machine.arm(player, t0);
        Check.eq(SigilClaimMachine.ConfirmState.NOT_ARMED,
                machine.consume(other, t0),
                "one player's review is not another's");
        machine.forget(player);
        Check.eq(SigilClaimMachine.ConfirmState.NOT_ARMED,
                machine.consume(player, t0),
                "forget drops the review");

        // The full claim story, end to end at the decision level:
        // claim -> possess -> refused -> lose -> claim again.
        boolean hasSigil = false;
        Check.eq(SigilClaimGate.Decision.OK,
                SigilClaimGate.decide(true, true, true, true, hasSigil),
                "story: first claim opens");
        machine.arm(player, t0);
        Check.eq(SigilClaimMachine.ConfirmState.READY,
                machine.consume(player, t0 + 1_000L),
                "story: first confirm is READY");
        hasSigil = true; // delivered
        Check.eq(SigilClaimGate.Decision.ALREADY_OWNED,
                SigilClaimGate.decide(true, true, true, true, hasSigil),
                "story: second claim refused while possessed");
        hasSigil = false; // lost it
        Check.eq(SigilClaimGate.Decision.OK,
                SigilClaimGate.decide(true, true, true, true, hasSigil),
                "story: claim opens again after the loss");
    }
}
