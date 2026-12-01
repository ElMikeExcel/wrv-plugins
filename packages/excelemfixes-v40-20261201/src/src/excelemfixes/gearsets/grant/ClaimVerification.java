package excelemfixes.gearsets.grant;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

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
