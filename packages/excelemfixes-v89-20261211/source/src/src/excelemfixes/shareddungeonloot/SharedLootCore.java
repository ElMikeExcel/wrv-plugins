package excelemfixes.shareddungeonloot;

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

    // ---- Vote-table lookup poll policy (v77 fix) ----
    //
    // Defect proven on v71 (GAP-4 party proof, Dec 7, 2026): the MONITOR
    // intercept looked the EliteMobs SharedLootTable up exactly once, at
    // +1 tick, and stood down "no-vote-table" — but EliteMobs registers /
    // announces the party vote table AFTER that lookup (vote prompt seen
    // up to ~7 s after the kill: 10/10 party kills stood down while a
    // vote existed). The lookup therefore POLLS over a bounded window:
    // first attempt at +1 tick, then one retry every
    // VOTE_TABLE_POLL_INTERVAL_TICKS ticks, at most
    // VOTE_TABLE_POLL_MAX_ATTEMPTS attempts in total. The whole window
    // (201 ticks, ~10 s) covers the worst observed registration lag
    // (~140 ticks) with margin, and stays far inside EliteMobs' own
    // +1200-tick vote distribution, so a table found late can still be
    // suppressed before any vote can resolve. Only when the window is
    // exhausted with no table does the intercept stand down
    // "no-vote-table" (the true solo / all-personal case).

    /** Ticks before the first vote-table lookup (the original +1). */
    public static final long VOTE_TABLE_FIRST_LOOKUP_DELAY_TICKS = 1L;

    /** Ticks between vote-table lookup retries. */
    public static final long VOTE_TABLE_POLL_INTERVAL_TICKS = 10L;

    /** Total lookup attempts (first + retries) before standing down. */
    public static final int VOTE_TABLE_POLL_MAX_ATTEMPTS = 21;

    /** EliteMobs schedules vote distribution this many ticks after death. */
    public static final long VOTE_DISTRIBUTION_TICKS = 1200L;

    /**
     * Delay in ticks before lookup attempt {@code attempt} (0-based):
     * attempt 0 waits for EliteMobs' HIGHEST roll (+1 tick); every retry
     * waits one poll interval.
     */
    public static long voteTableLookupDelayTicks(int attempt) {
        return attempt <= 0
                ? VOTE_TABLE_FIRST_LOOKUP_DELAY_TICKS
                : VOTE_TABLE_POLL_INTERVAL_TICKS;
    }

    /**
     * Whether another lookup is owed after {@code attemptsMade} failed
     * lookups. True until the bounded window is exhausted.
     */
    public static boolean shouldRetryVoteTableLookup(int attemptsMade) {
        return attemptsMade < VOTE_TABLE_POLL_MAX_ATTEMPTS;
    }

    /** Tick offset of the LAST lookup attempt, relative to the death event. */
    public static long voteTablePollWindowTicks() {
        return VOTE_TABLE_FIRST_LOOKUP_DELAY_TICKS
                + (long) (VOTE_TABLE_POLL_MAX_ATTEMPTS - 1) * VOTE_TABLE_POLL_INTERVAL_TICKS;
    }

    // ---- Vote-table registry matching (v78 fix) ----
    //
    // ROOT CAUSE of the v77 failure (proven Dec 7, 2026 by CFR
    // decompilation of the pinned EliteMobs 10.9.10 jar, GAP-4 party
    // proof attempt 2: 13/13 kills, 21 lookups each, all misses, while
    // EliteMobs announced a vote exactly once): SharedLootTable keeps
    // TWO registries. sharedLootTables (HashMap<EliteEntity, table>,
    // the only one with a public getter) receives tables created by
    // the dungeon/class-loot paths (new SharedLootTable(elite)).
    // partyLootTables (Map<UUID partyId, table>, NO public getter)
    // receives every table created by SharedLootTable.addPartyLoot.
    // EliteCustomLootEntry.groupDelivery routes a boss-loot entry to
    // the dungeon path ONLY when the entry carries a difficultyid AND
    // the player is in a DungeonInstance; legacy entries without a
    // difficultyid fall through to the party path. Catacombs party
    // kills therefore register in partyLootTables, keyed by PARTY id
    // (and the table persists across kills, announcing only at
    // creation) — a lookup in getSharedLootTables() can NEVER observe
    // them, at any poll timing. EliteEntity does not override
    // equals/hashCode, so identity keying in the shared registry was
    // never the problem.
    //
    // The v78 lookup therefore considers candidates from BOTH
    // registries and matches, in order: (1) a candidate whose elite
    // UUID is this kill's elite UUID (either registry — covers the
    // dungeon path and a party table created by this kill); (2) a
    // candidate whose party id is the kill party's id (covers a party
    // table created by an EARLIER kill of the same party, whose
    // eliteEntity still points at that earlier boss). Anything else
    // is not this kill's vote table.

    /** One vote-table candidate, precomputed by the glue from either registry. */
    public record VoteTableCandidate(int index, UUID eliteUuid, UUID partyId) {
    }

    /**
     * Pick this kill's vote table out of the candidates from both
     * EliteMobs registries.
     *
     * @param candidates every table currently registered, either registry
     * @param eliteUuid  the dead boss's EliteMobs UUID
     * @param partyId    the kill party's id, or null if none could be read
     * @return the matching candidate's {@code index}, or -1 for no match
     */
    public static int pickVoteTable(List<VoteTableCandidate> candidates,
                                    UUID eliteUuid, UUID partyId) {
        if (candidates == null || eliteUuid == null) {
            return -1;
        }
        for (VoteTableCandidate c : candidates) {
            if (c != null && eliteUuid.equals(c.eliteUuid())) {
                return c.index();
            }
        }
        if (partyId != null) {
            for (VoteTableCandidate c : candidates) {
                if (c != null && partyId.equals(c.partyId())) {
                    return c.index();
                }
            }
        }
        return -1;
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
