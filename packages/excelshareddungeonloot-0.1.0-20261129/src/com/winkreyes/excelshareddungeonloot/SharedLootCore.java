package com.winkreyes.excelshareddungeonloot;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Pure (Bukkit-free) core of ExcelSharedDungeonLoot: eligibility math, the
 * single-roll entry filter, and the delivery fan-out plan.
 *
 * <p>Every method here is deterministic over plain JDK types so the plain-JVM
 * test harness (tests/CoreTestMain) pins the contract without a server.
 * All EliteMobs / Bukkit calls live in the glue classes
 * ({@link DungeonLootListener}, {@link VoteTableSeam}) which feed these
 * methods precomputed inputs (e.g. willDrop booleans already rolled by
 * EliteMobs' own entry objects).
 */
public final class SharedLootCore {

    private SharedLootCore() {
    }

    /**
     * Eligibility (D142): party members in the instance at boss kill.
     *
     * <p>Mirrors EliteMobs' own input set: the boss's damagers plus
     * {@code PartyManager.expandSharedCreditParticipants(damagers, boss)}
     * (party members sharing credit), minus everyone the dungeon lockout
     * already excludes, minus NPC-metadata players and players whose
     * EliteMobs data is not in memory (both exclusions copied from
     * {@code DungeonBossLockoutHandler.processLockouts}).
     *
     * @param damagers     UUIDs that damaged the boss
     * @param sharedCredit UUIDs sharing credit (party members, non-damagers)
     * @param lockedOut    UUIDs locked out for this boss
     * @param npc          UUIDs carrying the NPC metadata flag
     * @param notInMemory  UUIDs with no EliteMobs player data in memory
     * @return the eligible set, in first-seen order, deduplicated
     */
    public static Set<UUID> computeEligible(Set<UUID> damagers,
                                             Collection<UUID> sharedCredit,
                                             Set<UUID> lockedOut,
                                             Set<UUID> npc,
                                             Set<UUID> notInMemory) {
        LinkedHashSet<UUID> eligible = new LinkedHashSet<>();
        if (damagers != null) {
            eligible.addAll(damagers);
        }
        if (sharedCredit != null) {
            eligible.addAll(sharedCredit);
        }
        eligible.removeAll(lockedOut == null ? Set.of() : lockedOut);
        eligible.removeAll(npc == null ? Set.of() : npc);
        eligible.removeAll(notInMemory == null ? Set.of() : notInMemory);
        return eligible;
    }

    /** One loot-table entry as the roll filter sees it. */
    public record EntryDecision(boolean isElite, boolean isEquipment,
                                boolean isClassLoot, boolean willDrop) {
    }

    /**
     * Single-roll filter (D142: one roll, identical copies).
     *
     * <p>Keeps exactly the entries EliteMobs itself would route into the
     * party vote for a dungeon boss: Elite entries that are equipment,
     * are not class loot (class loot has its own roll, see
     * {@code ClassLootCoverage}), and passed their own chance roll
     * ({@code willDrop} already evaluated by the glue against the
     * reference player). Everything else stays with EliteMobs: coins,
     * Elite Scrolls and custom non-equipment items are personal by design
     * and are never voted on, so they are never in this set.
     *
     * @param entries the boss loot-table entries in table order
     * @return indices of entries to roll exactly once
     */
    public static List<Integer> selectRollable(List<EntryDecision> entries) {
        java.util.ArrayList<Integer> keep = new java.util.ArrayList<>();
        if (entries == null) {
            return keep;
        }
        for (int i = 0; i < entries.size(); i++) {
            EntryDecision e = entries.get(i);
            if (e == null) {
                continue;
            }
            if (!e.isElite() || !e.isEquipment() || e.isClassLoot() || !e.willDrop()) {
                continue;
            }
            keep.add(i);
        }
        return keep;
    }

    /** The fan-out plan for one boss kill. */
    public record DeliveryPlan(int rolledItems, int eligiblePlayers,
                               int totalClones, boolean deliverable) {
    }

    /**
     * Fan-out plan: one identical copy of every rolled item per eligible
     * player. Deliverable only when at least one item was rolled and at
     * least one player is eligible; anything else is a stand-down, never
     * a partial delivery.
     */
    public static DeliveryPlan planDelivery(int rolledItems, int eligiblePlayers) {
        boolean deliverable = rolledItems > 0 && eligiblePlayers > 0;
        int total = deliverable ? rolledItems * eligiblePlayers : 0;
        return new DeliveryPlan(rolledItems, eligiblePlayers, total, deliverable);
    }
}
