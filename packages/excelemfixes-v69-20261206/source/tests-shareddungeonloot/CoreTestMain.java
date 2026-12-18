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
