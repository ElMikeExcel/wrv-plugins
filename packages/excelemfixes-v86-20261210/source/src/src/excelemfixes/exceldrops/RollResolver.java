package excelemfixes.exceldrops;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Pure-logic WoW group-loot roll resolution for ExcelDrops.
 * No Bukkit dependencies — unit-testable standalone.
 *
 * Rules (DESIGN-SPEC §3):
 *  - Each eligible player casts exactly one of NEED / GREED / PASS.
 *  - Highest NEED roll wins; if no NEED, highest GREED roll wins.
 *  - All PASS (or no rolls) -> no winner (item goes to overflow).
 *  - Ties re-roll among tied players only, up to MAX_REROLLS times;
 *    after that the earliest roller among the tied wins (deterministic).
 *  - A solo eligible set auto-wins without rolling.
 */
public final class RollResolver {

    public enum Choice { NEED, GREED, PASS }

    public static final int MAX_REROLLS = 3;

    /** One player's cast choice, in cast order. */
    public static final class Cast {
        public final String playerId;
        public final Choice choice;
        public Cast(String playerId, Choice choice) {
            this.playerId = playerId;
            this.choice = choice;
        }
    }

    public static final class Result {
        /** Winner playerId, or null when the item goes to overflow. */
        public final String winnerId;
        /** Final winning roll value, or -1 when there is no winner. */
        public final int winningRoll;
        /** Winning tier: "NEED", "GREED", or "NONE". */
        public final String tier;
        /** Every roll made, playerId -> rolls in the order thrown (incl. re-rolls). */
        public final Map<String, List<Integer>> allRolls;
        Result(String winnerId, int winningRoll, String tier, Map<String, List<Integer>> allRolls) {
            this.winnerId = winnerId;
            this.winningRoll = winningRoll;
            this.tier = tier;
            this.allRolls = allRolls;
        }
    }

    private final Random rng;

    public RollResolver(Random rng) {
        this.rng = rng;
    }

    private int roll100() {
        return rng.nextInt(100) + 1;
    }

    /**
     * Resolve one item. {@code casts} is in cast order and contains at
     * most one cast per player (caller's contract; duplicates are
     * ignored after the first, matching "choices are final").
     */
    public Result resolve(List<Cast> casts) {
        Map<String, List<Integer>> allRolls = new LinkedHashMap<>();
        // Dedupe: first cast per player stands.
        List<Cast> unique = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (Cast c : casts) {
            if (!seen.contains(c.playerId)) {
                seen.add(c.playerId);
                unique.add(c);
            }
        }
        // Solo auto-win: a single eligible player who did not PASS wins
        // without a roll (spec §1/§3).
        if (unique.size() == 1 && unique.get(0).choice != Choice.PASS) {
            Cast only = unique.get(0);
            allRolls.put(only.playerId, new ArrayList<>());
            return new Result(only.playerId, -1,
                    only.choice == Choice.NEED ? "NEED" : "GREED", allRolls);
        }
        for (Choice tierChoice : new Choice[]{Choice.NEED, Choice.GREED}) {
            List<Cast> tier = new ArrayList<>();
            for (Cast c : unique) {
                if (c.choice == tierChoice) tier.add(c);
            }
            if (tier.isEmpty()) continue;
            // Roll for the tier, re-rolling ties among tied leaders.
            List<Cast> contenders = tier;
            int best = -1;
            String winner = null;
            for (int round = 0; round <= MAX_REROLLS; round++) {
                best = -1;
                winner = null;
                List<Cast> tied = new ArrayList<>();
                for (Cast c : contenders) {
                    int r = roll100();
                    allRolls.computeIfAbsent(c.playerId, k -> new ArrayList<>()).add(r);
                    if (r > best) {
                        best = r;
                        winner = c.playerId;
                        tied.clear();
                        tied.add(c);
                    } else if (r == best) {
                        tied.add(c);
                    }
                }
                if (tied.size() == 1) {
                    return new Result(winner, best,
                            tierChoice == Choice.NEED ? "NEED" : "GREED", allRolls);
                }
                if (round == MAX_REROLLS) {
                    // Deterministic fallback: earliest caster among tied.
                    for (Cast c : tier) {
                        if (tied.contains(c)) {
                            return new Result(c.playerId, best,
                                    tierChoice == Choice.NEED ? "NEED" : "GREED", allRolls);
                        }
                    }
                }
                contenders = tied;
            }
        }
        return new Result(null, -1, "NONE", allRolls);
    }
}
