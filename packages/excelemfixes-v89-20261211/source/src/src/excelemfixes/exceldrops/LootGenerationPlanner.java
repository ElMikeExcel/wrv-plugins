package excelemfixes.exceldrops;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Pure planning core for ExcelDrops loot GENERATION (Option A, v85;
 * Mike's pick, 2026-12-10). No Bukkit / EliteMobs types, so the
 * whole policy is harness-provable standalone.
 *
 * Why generation exists: for tracked bosses whose loot runs through
 * EliteMobs' own per-player pipeline (dropsVanillaLoot=false), the
 * death event's drop list is empty by design -- EM delivers that
 * loot per-player itself and no EM event carries the generated
 * items, so the v83/v84 capture path produced drops=0 and no chest
 * (proven 2026-12-10 from the EM 10.9.10 jar + mirror E2E). For
 * those bosses the chest instead GENERATES its items from the
 * boss's own loot table (see ExcelDropsLootGenerator for the EM
 * bridge), with the count guaranteed by party size so a kill can
 * never pay zero:
 *   1-2 players -> 1 item, 3-5 -> 2 items, 6+ -> 3 items.
 * Table picks are weighted by each entry's own EM drop chance, so
 * the table's relative rarity is preserved (a 0.25-chance entry is
 * ~12x as likely as a 0.02 one) while the drought structure of
 * independent per-entry rolls is removed.
 */
public final class LootGenerationPlanner {

    private LootGenerationPlanner() { }

    /** Guaranteed chest item count for a party of the given size. */
    public static int guaranteedCount(int partySize) {
        if (partySize <= 0) return 0;
        if (partySize <= 2) return 1;
        if (partySize <= 5) return 2;
        return 3;
    }

    /** One loot-table entry as the planner sees it: its EM chance as weight. */
    public static final class EntryView {
        public final double weight;
        public EntryView(double weight) { this.weight = weight; }
    }

    /**
     * Weighted pick over the pool, excluding indexes in {@code used}
     * while any unused index remains; when every index has been used
     * the used-set is cleared (pool recycles) so a pick is always
     * possible. The caller adds the returned index to {@code used}.
     * Entries with weight <= 0 are never picked while a positive-weight
     * entry is available. Returns -1 only when the pool is empty.
     */
    public static int pickWeighted(List<EntryView> pool, Set<Integer> used, Random rng) {
        if (pool == null || pool.isEmpty()) return -1;
        List<Integer> avail = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) {
            if (used == null || !used.contains(i)) avail.add(i);
        }
        if (avail.isEmpty()) {
            if (used != null) used.clear();
            for (int i = 0; i < pool.size(); i++) avail.add(i);
        }
        double total = 0.0;
        for (int i : avail) total += Math.max(0.0, pool.get(i).weight);
        if (total <= 0.0) return avail.get(rng.nextInt(avail.size()));
        double roll = rng.nextDouble() * total;
        for (int i : avail) {
            roll -= Math.max(0.0, pool.get(i).weight);
            if (roll < 0.0) return i;
        }
        return avail.get(avail.size() - 1);
    }
}
