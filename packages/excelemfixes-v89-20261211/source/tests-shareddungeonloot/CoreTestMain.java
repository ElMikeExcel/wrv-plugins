package excelemfixes.shareddungeonloot;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Plain-JVM harness for the pure core (SharedLootCore). No Bukkit, no
 * EliteMobs classes: every suite runs on the bare JDK. Prints one line per
 * check and a final PASS n/n line; exits 1 on any failure.
 *
 * <p>Run via ./run-tests.sh. The reflection seam is NOT covered here (it
 * needs EliteMobs classes); see SeamBindTestMain, which runs with the
 * pinned EliteMobs jar on the classpath.
 */
public final class CoreTestMain {

    private static int passed;
    private static int total;

    public static void main(String[] args) {
        eligibilitySuite();
        rollFilterSuite();
        deliveryPlanSuite();
        voteTablePollSuite();
        voteTablePickSuite();
        System.out.println("CoreTestMain: PASS " + passed + "/" + total);
        if (passed != total) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean condition) {
        total++;
        if (condition) {
            passed++;
            System.out.println("  PASS " + name);
        } else {
            System.out.println("  FAIL " + name);
        }
    }

    private static UUID u(int n) {
        return new UUID(0L, n);
    }

    private static void eligibilitySuite() {
        System.out.println("== eligibility ==");
        // 1. Single damager, no lockout -> eligible.
        check("damager-only eligible",
                SharedLootCore.computeEligible(Set.of(u(1)), List.of(), Set.of(), Set.of(), Set.of())
                        .equals(Set.of(u(1))));
        // 2. Locked-out damager excluded.
        check("locked-out damager excluded",
                SharedLootCore.computeEligible(Set.of(u(1), u(2)), List.of(), Set.of(u(1)),
                        Set.of(), Set.of()).equals(Set.of(u(2))));
        // 3. Shared-credit non-damager included.
        check("shared-credit non-damager included",
                SharedLootCore.computeEligible(Set.of(u(1)), List.of(u(2)), Set.of(), Set.of(),
                        Set.of()).equals(Set.of(u(1), u(2))));
        // 4. NPC-metadata player excluded even if damager.
        check("NPC excluded",
                SharedLootCore.computeEligible(Set.of(u(1), u(2)), List.of(), Set.of(), Set.of(u(2)),
                        Set.of()).equals(Set.of(u(1))));
        // 5. Player with no EliteMobs data in memory excluded.
        check("not-in-memory excluded",
                SharedLootCore.computeEligible(Set.of(u(1)), List.of(u(2)), Set.of(), Set.of(),
                        Set.of(u(2))).equals(Set.of(u(1))));
        // 6. Empty inputs -> empty set.
        check("empty inputs -> empty",
                SharedLootCore.computeEligible(Set.of(), List.of(), Set.of(), Set.of(), Set.of())
                        .isEmpty());
        // 7. Damager also in shared credit -> deduplicated, order kept.
        check("duplicate across sets deduplicated",
                SharedLootCore.computeEligible(Set.of(u(1), u(2)), List.of(u(2), u(3)), Set.of(),
                        Set.of(), Set.of()).equals(Set.of(u(1), u(2), u(3))));
        // 8. Locked-out shared-credit player excluded.
        check("locked-out shared-credit excluded",
                SharedLootCore.computeEligible(Set.of(u(1)), List.of(u(2), u(3)), Set.of(u(2)),
                        Set.of(), Set.of()).equals(Set.of(u(1), u(3))));
        // 9. Null optional sets tolerated.
        check("null sets tolerated",
                SharedLootCore.computeEligible(Set.of(u(1)), null, null, null, null)
                        .equals(Set.of(u(1))));
    }

    private static void rollFilterSuite() {
        System.out.println("== roll filter ==");
        SharedLootCore.EntryDecision equip =
                new SharedLootCore.EntryDecision(true, true, false, true);
        SharedLootCore.EntryDecision nonEquip =
                new SharedLootCore.EntryDecision(true, false, false, true);
        SharedLootCore.EntryDecision classLoot =
                new SharedLootCore.EntryDecision(true, true, true, true);
        SharedLootCore.EntryDecision noDrop =
                new SharedLootCore.EntryDecision(true, true, false, false);
        SharedLootCore.EntryDecision nonElite =
                new SharedLootCore.EntryDecision(false, false, false, true);
        // 1. Equipment elite that will drop -> kept.
        check("equipment elite willDrop kept",
                SharedLootCore.selectRollable(List.of(equip)).equals(List.of(0)));
        // 2. Non-equipment elite (scroll / non-equip custom) -> skipped.
        check("non-equipment skipped",
                SharedLootCore.selectRollable(List.of(nonEquip)).isEmpty());
        // 3. Class loot -> skipped (own roll).
        check("class loot skipped",
                SharedLootCore.selectRollable(List.of(classLoot)).isEmpty());
        // 4. Chance roll failed -> skipped.
        check("willDrop false skipped",
                SharedLootCore.selectRollable(List.of(noDrop)).isEmpty());
        // 5. Non-Elite entry (currency / vanilla) -> skipped (stays personal).
        check("non-Elite entry skipped",
                SharedLootCore.selectRollable(List.of(nonElite)).isEmpty());
        // 6. Mixed table keeps indices in order.
        check("mixed table keeps order",
                SharedLootCore.selectRollable(
                        List.of(nonEquip, equip, classLoot, equip, noDrop, nonElite))
                        .equals(List.of(1, 3)));
        // 7. Null entry tolerated, null list -> empty.
        check("null entry tolerated",
                SharedLootCore.selectRollable(java.util.Arrays.asList(equip, null, equip))
                        .equals(List.of(0, 2)));
        check("null list -> empty",
                SharedLootCore.selectRollable(null).isEmpty());
    }

    private static void voteTablePollSuite() {
        System.out.println("== vote-table poll (v77 fix) ==");
        // 1. First lookup keeps the original +1 tick timing (after the
        //    HIGHEST roll, before any vote can resolve).
        check("first lookup at +1 tick",
                SharedLootCore.voteTableLookupDelayTicks(0) == 1L);
        // 2. Every retry waits exactly one poll interval.
        check("retry delay = poll interval",
                SharedLootCore.voteTableLookupDelayTicks(1)
                        == SharedLootCore.VOTE_TABLE_POLL_INTERVAL_TICKS
                        && SharedLootCore.voteTableLookupDelayTicks(7)
                        == SharedLootCore.VOTE_TABLE_POLL_INTERVAL_TICKS);
        // 3. Retries are owed until the bounded attempt cap is reached,
        //    and never beyond it.
        check("retry owed before cap",
                SharedLootCore.shouldRetryVoteTableLookup(1)
                        && SharedLootCore.shouldRetryVoteTableLookup(
                                SharedLootCore.VOTE_TABLE_POLL_MAX_ATTEMPTS - 1));
        check("no retry at/after cap",
                !SharedLootCore.shouldRetryVoteTableLookup(
                        SharedLootCore.VOTE_TABLE_POLL_MAX_ATTEMPTS)
                        && !SharedLootCore.shouldRetryVoteTableLookup(
                                SharedLootCore.VOTE_TABLE_POLL_MAX_ATTEMPTS + 5));
        // 4. The window covers the worst observed registration lag from
        //    the GAP-4 party proof (~7 s = ~140 ticks after the kill).
        check("window covers observed ~140-tick lag",
                SharedLootCore.voteTablePollWindowTicks() >= 140L);
        // 5. The window stays far inside EliteMobs' +1200-tick vote
        //    distribution, so a late-found table can still be suppressed
        //    before any vote resolves (window at most a quarter of it).
        check("window well inside distribution deadline",
                SharedLootCore.voteTablePollWindowTicks()
                        < SharedLootCore.VOTE_DISTRIBUTION_TICKS / 4);
        // 6. Window math: first delay + (attempts - 1) x interval.
        check("window = 1 + (attempts-1) x interval",
                SharedLootCore.voteTablePollWindowTicks()
                        == 1L + (SharedLootCore.VOTE_TABLE_POLL_MAX_ATTEMPTS - 1L)
                                * SharedLootCore.VOTE_TABLE_POLL_INTERVAL_TICKS);
        // 7. Simulating the listener: a table registered at tick 137
        //    (inside the window) IS found; one at tick 500 is not, and
        //    the poll stops at the cap (bounded, never unbounded).
        long foundAt = -1;
        long tick = 0;
        for (int attempt = 0; attempt < 10_000; attempt++) {
            tick += SharedLootCore.voteTableLookupDelayTicks(attempt);
            if (tick >= 137) {
                foundAt = tick;
                break;
            }
            if (!SharedLootCore.shouldRetryVoteTableLookup(attempt + 1)) {
                break;
            }
        }
        check("table at tick 137 found by poll", foundAt >= 137 && foundAt <= 201);
        int attempts = 0;
        tick = 0;
        while (true) {
            tick += SharedLootCore.voteTableLookupDelayTicks(attempts);
            attempts++;
            if (tick >= 500 || !SharedLootCore.shouldRetryVoteTableLookup(attempts)) {
                break;
            }
        }
        check("poll bounded at cap for late table",
                attempts == SharedLootCore.VOTE_TABLE_POLL_MAX_ATTEMPTS && tick == 201L);
    }

    private static void voteTablePickSuite() {
        System.out.println("== vote-table registry pick (v78 fix) ==");
        UUID elite = u(100);
        UUID otherElite = u(101);
        UUID party = u(200);
        UUID otherParty = u(201);
        // 1. Shared-registry candidate for this elite -> picked.
        check("shared candidate by elite uuid picked",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, elite, null)), elite, party) == 0);
        // 2. Party candidate created by THIS kill (elite matches, party
        //    id set) -> picked.
        check("party candidate by elite uuid picked",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, elite, party)), elite, party) == 0);
        // 3. Party candidate created by an EARLIER kill of the same
        //    party (elite differs, party id matches) -> picked. This is
        //    the GAP-4 attempt-2 case the v77 lookup could never see.
        check("party candidate by party id picked (earlier kill's table)",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, otherElite, party)),
                        elite, party) == 0);
        // 4. Another party's table + another elite -> no match.
        check("foreign party table not picked",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, otherElite, otherParty)),
                        elite, party) == -1);
        // 5. Elite match wins over an earlier party-id match in scan order.
        check("elite match beats party match",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, otherElite, party),
                        new SharedLootCore.VoteTableCandidate(1, elite, otherParty)),
                        elite, party) == 1);
        // 6. No party id readable -> elite-only matching still works,
        //    and a party-only candidate is not picked blind.
        check("null party id: elite match still picked",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, elite, party)), elite, null) == 0);
        check("null party id: party-only candidate not picked",
                SharedLootCore.pickVoteTable(List.of(
                        new SharedLootCore.VoteTableCandidate(0, otherElite, party)),
                        elite, null) == -1);
        // 7. Empty / null candidate lists -> no match.
        check("empty candidates -> no match",
                SharedLootCore.pickVoteTable(List.of(), elite, party) == -1);
        check("null candidates -> no match",
                SharedLootCore.pickVoteTable(null, elite, party) == -1);
    }

    private static void deliveryPlanSuite() {
        System.out.println("== delivery plan ==");
        // 1. 3 items x 2 players = 6 clones, deliverable.
        SharedLootCore.DeliveryPlan p1 = SharedLootCore.planDelivery(3, 2);
        check("3x2 = 6 clones deliverable",
                p1.totalClones() == 6 && p1.deliverable());
        // 2. Zero rolled items -> not deliverable, zero clones.
        SharedLootCore.DeliveryPlan p2 = SharedLootCore.planDelivery(0, 3);
        check("0 rolled -> not deliverable",
                p2.totalClones() == 0 && !p2.deliverable());
        // 3. Zero eligible players -> not deliverable, zero clones.
        SharedLootCore.DeliveryPlan p3 = SharedLootCore.planDelivery(2, 0);
        check("0 eligible -> not deliverable",
                p3.totalClones() == 0 && !p3.deliverable());
        // 4. 1 item x 5 players = 5 clones.
        SharedLootCore.DeliveryPlan p4 = SharedLootCore.planDelivery(1, 5);
        check("1x5 = 5 clones",
                p4.totalClones() == 5 && p4.deliverable());
    }
}
