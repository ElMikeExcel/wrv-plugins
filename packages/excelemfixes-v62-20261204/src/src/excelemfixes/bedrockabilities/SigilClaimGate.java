package excelemfixes.bedrockabilities;

/**
 * The Class Sigil claim gate as a pure decision (unit-testable,
 * no Bukkit): may this player claim a Class Sigil right now?
 *
 * <p>The claim is Mike's Nov 29, 2026 ruling: the sigil (ExcelItems
 * registry ID 8) is a FREE claim in both shops for anyone who has
 * an EliteMobs class. The gate is the whole rule:
 * <ul>
 *   <li>the claim leg is on (owner toggle) and the sigil leg
 *       registered with ExcelItems;</li>
 *   <li>the EliteMobs class system answers (the module's
 *       AcsGateway readiness — the same seam every other leg of
 *       this module stands on);</li>
 *   <li>the player HAS a class — {@code ClassView.hasClass()},
 *       the same determination the gesture and swap legs use,
 *       never a parallel rule;</li>
 *   <li>the player does NOT currently possess a sigil (the
 *       caller scans inventory + armor + offhand + ender chest),
 *       which is what makes a lost sigil re-claimable while
 *       blocking duplicate farming.</li>
 * </ul>
 *
 * <p>The decision is evaluated twice per claim — when the review
 * is armed and again when it is confirmed — so a class dropped
 * or a sigil gained between the two steps is caught at confirm,
 * exactly like the pack's buy flows re-check their gates.
 *
 * <p>There is deliberately no price input: the claim is free,
 * ExcelShops charges nothing for special listings, and this flow
 * never touches an economy.
 */
public final class SigilClaimGate {

    public enum Decision {
        /** Every check passed: the claim may proceed. */
        OK,
        /** The owner turned the claim leg off. */
        DISABLED,
        /** The sigil leg or the class system cannot answer right now. */
        UNAVAILABLE,
        /** The player has no EliteMobs class selected. */
        NO_CLASS,
        /** The player already possesses a Class Sigil. */
        ALREADY_OWNED
    }

    private SigilClaimGate() {}

    public static Decision decide(boolean claimEnabled,
                                  boolean sigilReady,
                                  boolean classSystemReady,
                                  boolean hasClass,
                                  boolean hasSigil) {
        if (!claimEnabled) return Decision.DISABLED;
        if (!sigilReady || !classSystemReady) return Decision.UNAVAILABLE;
        if (!hasClass) return Decision.NO_CLASS;
        if (hasSigil) return Decision.ALREADY_OWNED;
        return Decision.OK;
    }
}
