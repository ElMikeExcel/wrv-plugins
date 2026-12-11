package excelemfixes.exceldrops;

import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.items.ClassLootCoverage;
import com.magmaguy.elitemobs.items.customloottable.CustomLootEntry;
import com.magmaguy.elitemobs.items.customloottable.CustomLootTable;
import com.magmaguy.elitemobs.items.customloottable.EliteCustomLootEntry;
import com.magmaguy.elitemobs.items.customloottable.ItemStackCustomLootEntry;
import com.magmaguy.elitemobs.items.customloottable.VanillaCustomLootEntry;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.logging.Logger;

/**
 * v85 (Option A) EM bridge: generates a group chest's items from a
 * tracked boss's OWN EliteMobs loot table, for bosses whose loot
 * runs through EM's per-player pipeline (dropsVanillaLoot=false),
 * where the death event's drop list is empty by design and capture
 * can never work. Loaded/called ONLY when EliteMobs is present
 * (same guarded pattern as ExcelDropsBossListener); every EM call
 * is wrapped so API drift degrades to fewer items + a loud log
 * line, never to a broken death handler.
 *
 * Per guaranteed slot (count from LootGenerationPlanner, party =
 * the boss's eligible damagers, recipients cycled in order):
 *   1. CLASS FIRST: when class loot applies to this boss
 *      (ClassLootCoverage.enabled), the slot's item is generated
 *      for the slot's recipient through EM's own class-loot engine
 *      (ClassLootCoverage.generate) -- that is EM's candidate +
 *      missing-set-piece-weighted selection, so class loot flows
 *      and pieces the recipient still lacks are preferred.
 *   2. TABLE PICK: otherwise (or when class generation yields
 *      nothing for that recipient), an entry is picked from the
 *      boss's CustomLootTable weighted by its EM chance
 *      (LootGenerationPlanner) and materialized with EM semantics:
 *      EliteCustomLootEntry.generateItemStack(level, recipient,
 *      boss), so the item is scaled/generated for that recipient
 *      at the boss's level (the difficulty band). Class-loot
 *      entries are excluded from the table pool -- they only ever
 *      generate through step 1, for a recipient they belong to,
 *      never as a random wrong-class piece.
 * The boss's per-player EM loot is turned off in its config (the
 * v85 packet's config edits), so the chest REPLACES the personal
 * rolls -- no double loot.
 */
public final class ExcelDropsLootGenerator {

    private final Random rng = new Random();

    /**
     * Generate the chest stacks for one EM-pipeline boss death.
     * Never null; empty only when the boss's table cannot produce
     * (no usable entries and no class candidates) -- the caller
     * logs that loudly and creates no chest.
     */
    public List<ItemStack> generate(EliteEntity elite, CustomBossesConfigFields fields,
                                    List<Player> eligible, Logger log) {
        List<ItemStack> out = new ArrayList<>();
        if (elite == null || fields == null || eligible == null || eligible.isEmpty()) return out;
        int count = LootGenerationPlanner.guaranteedCount(eligible.size());
        if (count <= 0) return out;
        int level = elite.getLevel();

        // Table pool: non-class entries with a positive chance.
        List<CustomLootEntry> pool = new ArrayList<>();
        try {
            CustomLootTable table = fields.getCustomLootTable();
            if (table != null && table.getEntries() != null) {
                for (CustomLootEntry e : table.getEntries()) {
                    if (e == null) continue;
                    if (e instanceof EliteCustomLootEntry eliteEntry && eliteEntry.isClassLoot()) continue;
                    if (e.getChance() <= 0.0) continue;
                    pool.add(e);
                }
            }
        } catch (Throwable t) {
            log.warning("[ExcelDrops] loot table read failed for "
                    + fields.getFilename() + ": " + t.getMessage());
        }
        List<LootGenerationPlanner.EntryView> views = new ArrayList<>();
        for (CustomLootEntry e : pool) views.add(new LootGenerationPlanner.EntryView(e.getChance()));

        boolean classApplies = elite instanceof CustomBossEntity boss && classLootEnabled(boss);
        Set<Integer> used = new HashSet<>();
        for (int slot = 0; slot < count; slot++) {
            Player recipient = eligible.get(slot % eligible.size());
            ItemStack stack = null;
            if (classApplies) {
                try {
                    stack = ClassLootCoverage.generate((CustomBossEntity) elite, level, recipient);
                } catch (Throwable t) {
                    log.warning("[ExcelDrops] class loot generation failed for "
                            + recipient.getName() + ": " + t.getMessage());
                }
                if (stack != null && stack.getType().isAir()) stack = null;
            }
            if (stack == null) {
                for (int attempt = 0; attempt < pool.size(); attempt++) {
                    int idx = LootGenerationPlanner.pickWeighted(views, used, rng);
                    if (idx < 0) break;
                    used.add(idx);
                    stack = materialize(pool.get(idx), level, recipient, elite);
                    if (stack != null) break;
                }
            }
            if (stack != null) {
                out.add(stack);
            } else {
                log.warning("[ExcelDrops] generation slot " + slot + " for "
                        + fields.getFilename() + " produced no item (pool="
                        + pool.size() + ", classApplies=" + classApplies + ")");
            }
        }
        return out;
    }

    private boolean classLootEnabled(CustomBossEntity boss) {
        try {
            return ClassLootCoverage.enabled(boss);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Materialize one table entry with EM's own generation semantics. */
    private ItemStack materialize(CustomLootEntry entry, int level, Player recipient, EliteEntity elite) {
        try {
            ItemStack s;
            if (entry instanceof EliteCustomLootEntry eliteEntry) {
                s = eliteEntry.generateItemStack(level, recipient, elite);
            } else if (entry instanceof ItemStackCustomLootEntry stackEntry) {
                s = stackEntry.generateItemStack();
            } else if (entry instanceof VanillaCustomLootEntry vanillaEntry) {
                s = vanillaEntry.generateItemStack();
            } else {
                s = entry.previewDrop(level, recipient);
            }
            return (s == null || s.getType().isAir()) ? null : s;
        } catch (Throwable t) {
            return null;
        }
    }
}
