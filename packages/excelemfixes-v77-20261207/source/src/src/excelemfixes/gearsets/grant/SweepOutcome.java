package excelemfixes.gearsets.grant;

/** Outcome of one sweep / grant-line check: pieces verified as
 *  landed synchronously, plus pieces dispatched whose claim
 *  verification is deferred to the poll task (they ledger - or
 *  fail, retryable - inside grant.verify-poll-ms). The /gearsets
 *  sweep reply reports BOTH numbers; reporting only the first
 *  understated deferred-verified routes as 0 (v45 self-test
 *  leg 2, Dec 1, 2026: reply 0, ledger +2 in the same sweep). */
public record SweepOutcome(int routed, int pendingInitiated) {
    public static final SweepOutcome ZERO = new SweepOutcome(0, 0);
    public SweepOutcome plus(SweepOutcome other) {
        return new SweepOutcome(routed + other.routed, pendingInitiated + other.pendingInitiated);
    }
    /** The /gearsets sweep reply line. With nothing pending this
     *  is byte-identical to the pre-fix wording. */
    public String replyText(String playerName) {
        String base = "Gear Sets sweep for " + playerName + ": " + routed + " piece(s) routed to /rewardschest.";
        if (pendingInitiated <= 0) return base;
        return base + " " + pendingInitiated + " piece(s) dispatched, claim verification pending"
                + " - each ledgers as routed when the verify poll sees its claim (log: 'GEAR-SETS grant verify'),"
                + " or fails retryable on the next sweep.";
    }
}
