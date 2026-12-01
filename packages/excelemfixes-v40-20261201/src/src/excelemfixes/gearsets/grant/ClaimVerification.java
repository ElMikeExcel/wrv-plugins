package excelemfixes.gearsets.grant;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.IntSupplier;

/**
 * Pure read-back verification against ExcelBossTrial's claims
 * storage (team-rewards.dat), added Dec 1, 2026 after the rig
 * proof (RIG-PROOF.md) showed the grant service ledgering
 * phantom grants: BossTrial's command handler returns true from
 * Bukkit.dispatchCommand even when it rejects the emloot form
 * with a usage line, so the dispatch boolean alone proves
 * nothing.
 *
 * What the storage actually is (verified from the 0.5.7 jar's
 * wrv.rewards.TeamRewardLedger and a real team-rewards.dat
 * capture, seal-audit 2026-10-31): a binary "TRW1" file whose
 * strings are length-prefixed UTF. Every stored claim carries a
 * claim id of the form "<encounterId>/<playerUuid>" exactly
 * once, in state OWED until claimed and DELIVERED afterwards -
 * delivered claims stay in the file, so the count is a lifetime
 * count of claims ever stored for that player. A console
 * grantclaim (encounter "console-grant:<ts>-<n>") follows the
 * same shape. The item payload inside a claim is the built
 * item's NBT, not the loot filename, so per-piece identity is
 * NOT recoverable from the file - verification is therefore
 * count-based, which is exactly what the defect needs:
 *
 *  - LANDING: a grant counts as landed only when the player's
 *    claim-record count in team-rewards.dat is strictly higher
 *    after the dispatch than before it. A rejected dispatch
 *    (missing/disabled emloot form) writes nothing, the count
 *    does not move, and the piece is NOT ledgered.
 *  - RECONCILE: if a player's ledger total exceeds their
 *    claim-record count, the excess entries cannot correspond
 *    to any stored claim and are phantom entries (the rig
 *    case: 4 ledgered, 0 claims, no file at all). Only the
 *    excess is ever removed, newest first, so a player with
 *    genuine claims from boss fights can never lose a ledger
 *    entry that a real claim could account for. Limitation,
 *    stated plainly: phantoms are masked when the player holds
 *    at least as many unrelated claims as phantom entries;
 *    reconcile is a floor, not a per-piece audit.
 *
 * Fail-closed throughout: an unreadable/absent claims file
 * reads as zero records, so nothing ledgers against a route
 * that cannot prove it stored anything.
 *
 * POLLING (Dec 1, 2026, RIG-PROOF-058.md): the immediate
 * read-back is NOT always the post-state. On a COLD claims
 * file BossTrial's emloot persist lags the dispatch - the
 * file was absent at the immediate check and present with 4
 * claims moments later - so landed grants were read as
 * FAILED, left unledgered, and re-granted next boot (12
 * claims against a 4-entry ledger). awaitLanded() therefore
 * re-reads the count at short intervals inside a bounded
 * window before a dispatch may be declared failed. The
 * window is a SHARED budget per grant line (see
 * GearSetGrantService): the cold-file lag is a one-time
 * persist delay, so the first lagging piece consumes the
 * window and later pieces read a warm file immediately;
 * a fully refused line stalls at most one window, never
 * one window per piece.
 */
public final class ClaimVerification {

    private ClaimVerification() {}

    /** Claim records stored for one player: occurrences of "/<uuid>" in the raw file. */
    public static int countClaimRecords(byte[] claimsFileBytes, UUID uuid) {
        if (claimsFileBytes == null || claimsFileBytes.length == 0 || uuid == null) return 0;
        byte[] needle = ("/" + uuid).getBytes(StandardCharsets.US_ASCII);
        int count = 0;
        int from = 0;
        while (true) {
            int at = indexOf(claimsFileBytes, needle, from);
            if (at < 0) return count;
            count++;
            from = at + needle.length;
        }
    }

    /** True only when the dispatch demonstrably stored a new claim for this player. */
    public static boolean landed(byte[] before, byte[] after, UUID uuid) {
        return countClaimRecords(after, uuid) > countClaimRecords(before, uuid);
    }

    /** Sleep hook for the polling loop (Thread::sleep in production, a no-op counter in tests). */
    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    /** Outcome of a polling wait: whether the count rose, and how many polls it consumed. */
    public record PollOutcome(boolean landed, int pollsUsed) {}

    /** Poll interval used by the grant service, in milliseconds. */
    public static final long DEFAULT_POLL_INTERVAL_MS = 250L;
    /** Default total polling window per grant line, in milliseconds (config grant.verify-poll-ms). */
    public static final long DEFAULT_VERIFY_POLL_MS = 4000L;

    /** Number of polls a window of {@code pollMs} buys at {@code intervalMs} (never negative). */
    public static int maxPolls(long pollMs, long intervalMs) {
        if (pollMs <= 0 || intervalMs <= 0) return 0;
        return (int) Math.min(Integer.MAX_VALUE, pollMs / intervalMs);
    }

    /**
     * Poll {@code countSource} until it reports strictly more
     * than {@code beforeCount}, sleeping {@code intervalMs}
     * between reads, for at most {@code maxPolls} polls. The
     * caller performs the immediate (pre-poll) read itself;
     * this loop is only the lag window after that read missed.
     * A count that never rises returns landed=false after the
     * full window - the caller then logs the plain failure
     * line and ledgers nothing, so the piece stays retryable.
     * NOTE: this sleeping form is for plain-JVM callers/tests
     * only - the Bukkit service must NEVER sleep on the main
     * thread (BossTrial's grant/persist completes on a later
     * main-thread pass, so sleeping starves the very work
     * being waited for; proven on the rig, see PollTracker).
     */
    public static PollOutcome awaitLanded(IntSupplier countSource, int beforeCount,
                                          int maxPolls, long intervalMs, Sleeper sleeper) {
        if (countSource == null || maxPolls <= 0) return new PollOutcome(false, 0);
        PollTracker tracker = new PollTracker(beforeCount, maxPolls);
        for (int poll = 1; poll <= maxPolls; poll++) {
            try {
                sleeper.sleep(Math.max(0L, intervalMs));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new PollOutcome(false, poll);
            }
            PollState state = tracker.onPoll(countSource.getAsInt());
            if (state == PollState.LANDED) return new PollOutcome(true, tracker.pollsUsed());
            if (state == PollState.FAILED) return new PollOutcome(false, tracker.pollsUsed());
        }
        return new PollOutcome(false, tracker.pollsUsed());
    }

    /** One pending verification's state after a poll read. */
    public enum PollState { WAITING, LANDED, FAILED }

    /**
     * The polling window as a state machine, driven one read
     * at a time. The grant service drives it from a Bukkit
     * scheduler task (every 5 ticks, ~250 ms) instead of sleeping:
     * BossTrial's emloot grant/persist completes on a later
     * main-thread pass after dispatchCommand returns, so the
     * verifier must yield the main thread between reads or
     * the claim it waits for can never be written (rig-proven
     * Dec 1, 2026: a Thread.sleep window expired while the
     * granted claim sat queued behind it, then landed
     * unledgered the moment the sweep returned).
     */
    public static final class PollTracker {
        private final int beforeCount;
        private final int maxPolls;
        private int pollsUsed;

        public PollTracker(int beforeCount, int maxPolls) {
            this.beforeCount = beforeCount;
            this.maxPolls = Math.max(0, maxPolls);
        }

        /** Feed one re-read of the player's claim-record count. */
        public PollState onPoll(int currentCount) {
            pollsUsed++;
            if (currentCount > beforeCount) return PollState.LANDED;
            return pollsUsed >= maxPolls ? PollState.FAILED : PollState.WAITING;
        }

        public int pollsUsed() { return pollsUsed; }
        public int beforeCount() { return beforeCount; }
    }

    /** Ledger entries that no stored claim can account for (never negative). */
    public static int phantomExcess(int ledgerTotalForPlayer, int claimRecordsForPlayer) {
        return Math.max(0, ledgerTotalForPlayer - Math.max(0, claimRecordsForPlayer));
    }

    static int indexOf(byte[] haystack, byte[] needle, int from) {
        if (needle.length == 0) return -1;
        outer:
        for (int i = Math.max(0, from); i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
