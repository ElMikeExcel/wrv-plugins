package excelemfixes.exceldrops;

import com.magmaguy.elitemobs.api.EliteMobDeathEvent;
import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.InstancedBossEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v83 CALLER for ExcelDropsModule.onTrackedBossDeath — the wiring v82 lacked.
 * Loaded/registered ONLY when EliteMobs is present (guarded in
 * ExcelDropsFixModule.onEnable, same pattern as PartyDropsListener).
 * Scope: instanced bosses (InstancedBossEntity) OR bosses whose config
 * filename (CustomBossesConfigFields.getFilename) or name matches the
 * configured tracked-bosses list. Eligible rollers are the boss's
 * damagers (EliteEntity.getDamagers — the same credit list EM itself
 * pays loot to; fallback: killer + players within 50 blocks).
 *
 * v84 fix (2026-12-10, mirror E2E FO-DROP-1796892892128-B): the v83
 * trigger matched only the DISPLAY name against the tracked list —
 * a boss's display name ("Terragog") never equals its config filename
 * ("catacombs_tier_10_miniboss"), so tracked non-instanced bosses never
 * matched, and every early return was silent, so the failure left no
 * trace in the log. v84 matches the config filename first and logs
 * every tracked/instanced death it sees (identity + drop count); an
 * empty drop list on a tracked boss is a loud warning, never a
 * silent skip.
 *
 * v85 (Option A, Mike's pick 2026-12-10): two item sources, chosen by
 * the boss's own config flag.
 *   - dropsVanillaLoot=false (EM-pipeline bosses, 181 of the 202
 *     tracked): the death event's drop list is empty BY DESIGN — EM
 *     delivers that loot per-player itself and no EM event carries
 *     the generated items, so capture yields drops=0 forever. The
 *     chest instead GENERATES a guaranteed party-scaled item count
 *     from the boss's own loot table (ExcelDropsLootGenerator via
 *     ExcelDropsFixModule.generateChestLoot). The boss's per-player
 *     EM loot is turned off in its config (v85 packet), so the chest
 *     replaces the personal rolls — no double loot.
 *   - dropsVanillaLoot=true (the other 21): the v83/v84 capture path,
 *     unchanged — the death event's vanilla drop list is moved into
 *     the group chest (cloned, then cleared so it does not also
 *     scatter on the ground).
 */
public final class ExcelDropsBossListener implements Listener {

    private final ExcelDropsFixModule module;

    public ExcelDropsBossListener(ExcelDropsFixModule module) { this.module = module; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEliteMobDeath(EliteMobDeathEvent event) {
        EliteEntity elite = event.getEliteEntity();
        if (elite == null) return;
        boolean instanced = elite instanceof InstancedBossEntity;
        String bossName = elite.getName() == null ? "" : elite.getName();
        String fileId = "";
        CustomBossesConfigFields fields = null;
        try {
            if (elite instanceof CustomBossEntity customBoss) {
                fields = customBoss.getCustomBossesConfigFields();
                if (fields != null && fields.getFilename() != null) fileId = fields.getFilename();
            }
        } catch (Throwable ignored) {
            // Any EM API drift: the display-name match below still applies.
        }
        // v86: automatic coverage — a census-covered boss needs no hand list entry.
        boolean covered = module.isCoveredBoss(fileId);
        if (!instanced && !covered && !module.isTrackedFileId(fileId) && !module.isTrackedBoss(bossName)) return;
        EntityDeathEvent death = event.getEntityDeathEvent();
        if (death == null) return;
        // v86 death guard (Duet Q4): one chest per entity UUID, never on removal.
        try { if (!module.tryFireDeath(death.getEntity().getUniqueId())) return; } catch (Throwable ignored) { }

        // Eligible rollers: the boss's damagers (Player objects kept —
        // generation needs a recipient player per item). Fallback:
        // killer + nearby online players at the death location.
        List<Player> eligiblePlayers = new ArrayList<>();
        try {
            if (elite.getDamagers() != null) {
                for (Map.Entry<Player, Double> e : elite.getDamagers().entrySet()) {
                    if (e.getKey() != null) eligiblePlayers.add(e.getKey());
                }
            }
        } catch (Throwable ignored) {
            // Fall through to the killer/nearby fallback.
        }
        if (eligiblePlayers.isEmpty()) {
            if (death.getEntity().getKiller() != null) eligiblePlayers.add(death.getEntity().getKiller());
            for (Player p : death.getEntity().getWorld().getPlayers()) {
                if (!eligiblePlayers.contains(p)
                        && p.getLocation().distanceSquared(death.getEntity().getLocation()) <= 50.0 * 50.0) {
                    eligiblePlayers.add(p);
                }
            }
        }
        if (eligiblePlayers.isEmpty()) return;
        List<UUID> eligible = new ArrayList<>();
        for (Player p : eligiblePlayers) eligible.add(p.getUniqueId());

        String idForInstance = fileId.isEmpty() ? bossName : fileId;
        String instanceId = instanced ? "instanced:" + idForInstance : "tracked:" + idForInstance;

        // v85 Option A generation path: EM-pipeline bosses generate
        // from their own loot table; the death drop list is not the
        // source (EM empties / never fills it for these bosses).
        if (fields != null && !fields.isDropsVanillaLoot()) {
            List<ItemStack> generated = module.generateChestLoot(elite, fields, eligiblePlayers);
            module.logGenerationTrigger(fileId, bossName, instanced, generated.size());
            if (generated.isEmpty()) return;
            module.handleTrackedBossDeath(instanceId, eligible, generated,
                    death.getEntity().getLocation());
            return;
        }

        // Capture path (dropsVanillaLoot=true): the death event's
        // vanilla drop list moves into the chest.
        int dropCount = death.getDrops() == null ? -1 : death.getDrops().size();
        module.logDeathTrigger(fileId, bossName, instanced, dropCount);
        if (death.getDrops() == null || death.getDrops().isEmpty()) return;

        List<ItemStack> drops = new ArrayList<>();
        for (ItemStack s : death.getDrops()) if (s != null && !s.getType().isAir()) drops.add(s.clone());
        if (drops.isEmpty()) return;

        // THE CALLER-INTEGRATION POINT (v83): previously zero callers existed.
        ChestState chest = module.handleTrackedBossDeath(instanceId, eligible, drops,
                death.getEntity().getLocation());
        if (chest != null) {
            death.getDrops().clear(); // loot now lives in the chest, not on the ground
        }
    }
}
