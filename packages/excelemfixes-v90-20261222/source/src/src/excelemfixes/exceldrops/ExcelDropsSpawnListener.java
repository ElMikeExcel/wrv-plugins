package excelemfixes.exceldrops;

import com.magmaguy.elitemobs.api.EliteMobRemoveEvent;
import com.magmaguy.elitemobs.api.EliteMobSpawnEvent;
import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfig;
import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * v86 glue (FO-DROP-1796927327939): per-INSTANCE suppression at spawn
 * + boot/post-reload census + hash watch. Loaded ONLY when EliteMobs
 * is present (guarded in ExcelDropsFixModule.onEnable).
 *
 * Mechanism (Duet verdict 2026-12-10 + parent-seat jar verification
 * against EliteMobs 10.9.23): at spawn of a COVERED boss —
 *   1. snapshot its uniqueLootList into AutoCoverage (keyed by config
 *      filename; the snapshot is also the chest-generation source);
 *   2. setUniqueLootList(empty) on the live fields object, so
 *      CustomBossDeath.doLoot returns early (its unique rolls have
 *      NO dropsEliteMobsLoot gate — the v85 config flips could never
 *      stop them, which is why v86 supersedes that packet);
 *   3. entity.setEliteLoot(false) — gates EM's generated loot;
 *   4. fields.setClassLoot(false) — gates ClassLootCoverage drops.
 *      (Chest class-item creation calls ClassLootCoverage.generate
 *      directly and does not consult that flag.)
 * On disable, every snapshotted list is restored. The shared config
 * TEMPLATE is never edited and no boss file is ever written, so EM
 * write-back cannot resurrect loot; the hash watch still runs
 * (boot / shutdown / census refresh) and alarms on any boss-file
 * change ExcelDrops did not write.
 */
public final class ExcelDropsSpawnListener implements Listener {

    private final ExcelDropsFixModule module;
    private final Logger log;

    public ExcelDropsSpawnListener(ExcelDropsFixModule module, Logger log) {
        this.module = module;
        this.log = log;
    }

    // ---------------------------------------------------------------
    // Census (boot + post-reload reference scan, Duet Q1)
    // ---------------------------------------------------------------

    /** Recompute the census from the live EM registry + disk scans. */
    public AutoCoverage.Census runCensus() {
        List<AutoCoverage.BossView> views = new ArrayList<>();
        try {
            Map<String, ? extends CustomBossesConfigFields> all = CustomBossesConfig.getCustomBosses();
            if (all == null) all = Map.of();
            // Reference scan: every boss's powers, as text, once.
            Map<String, String> powersByFile = new HashMap<>();
            for (CustomBossesConfigFields f : all.values()) {
                if (f == null || f.getFilename() == null) continue;
                StringBuilder sb = new StringBuilder();
                try {
                    if (f.getPowers() != null) for (Object p : f.getPowers()) sb.append(p).append('\n');
                } catch (Throwable ignored) { }
                powersByFile.put(AutoCoverage.normalize(f.getFilename()), sb.toString().toLowerCase(Locale.ROOT));
            }
            String arenaText = scanFolderText("customarenas");
            String questText = scanFolderText("customquests");
            Map<String, CustomBossesConfigFields> regional = Map.of();
            try {
                Map<String, CustomBossesConfigFields> r = CustomBossesConfigFields.getRegionalElites();
                if (r != null) regional = r;
            } catch (Throwable ignored) { }

            for (CustomBossesConfigFields f : all.values()) {
                if (f == null || f.getFilename() == null) continue;
                String file = f.getFilename();
                String norm = AutoCoverage.normalize(file);
                AutoCoverage.BossView v = new AutoCoverage.BossView(file);
                try {
                    v.hasLoot = (f.getUniqueLootList() != null && !f.getUniqueLootList().isEmpty())
                            || (f.getCustomLootTable() != null && f.getCustomLootTable().getEntries() != null
                                && !f.getCustomLootTable().getEntries().isEmpty());
                } catch (Throwable ignored) { v.hasLoot = false; }
                // Summoned adds / reinforcements: referenced by ANOTHER boss's powers.
                for (Map.Entry<String, String> e : powersByFile.entrySet()) {
                    if (e.getKey().equals(norm)) continue;
                    if (e.getValue().contains(norm) || e.getValue().contains(norm + ".yml")) {
                        v.referencedByPower = true; break;
                    }
                }
                try { if (f.isReinforcement()) v.referencedByPower = true; } catch (Throwable ignored) { }
                v.arenaReferenced = arenaText.contains(norm) || arenaText.contains(norm + ".yml");
                v.questTarget = questText.contains(norm) || questText.contains(norm + ".yml");
                if (v.questTarget) {
                    try {
                        if (f.getUniqueLootList() != null) for (Object o : f.getUniqueLootList()) {
                            String s = String.valueOf(o).toLowerCase(Locale.ROOT);
                            if (s.contains("quest") || s.contains("key")) { v.lootHasQuestItem = true; break; }
                        }
                    } catch (Throwable ignored) { }
                }
                v.hasLuaPower = powersByFile.getOrDefault(norm, "").contains(".lua");
                v.eventRegional = regional.containsKey(file) || regional.containsKey(norm)
                        || norm.contains("event") || norm.contains("regional");
                v.optOut = module.isOptOutBoss(file);
                views.add(v);
            }
        } catch (Throwable t) {
            log.warning("[ExcelDrops] v86 census failed: " + t.getMessage());
        }
        AutoCoverage.Census census = AutoCoverage.census(views);
        module.setCensus(census);
        Map<AutoCoverage.Category, Integer> counts = census.counts();
        log.info("[ExcelDrops] v86 census: covered=" + counts.get(AutoCoverage.Category.COVERED)
                + " covered-event=" + counts.get(AutoCoverage.Category.COVERED_EVENT)
                + " optout=" + counts.get(AutoCoverage.Category.EXCLUDED_OPTOUT)
                + " lua-review=" + counts.get(AutoCoverage.Category.REVIEW_LUA)
                + " summoned=" + counts.get(AutoCoverage.Category.EXCLUDED_SUMMONED)
                + " arena=" + counts.get(AutoCoverage.Category.EXCLUDED_ARENA)
                + " quest-item=" + counts.get(AutoCoverage.Category.EXCLUDED_QUEST_ITEM)
                + " empty=" + counts.get(AutoCoverage.Category.SKIPPED_EMPTY)
                + (census.questItemExcluded.isEmpty() ? ""
                    : " quest-item-excluded=" + census.questItemExcluded)
                + (census.reviewLua.isEmpty() ? "" : " lua-review=" + census.reviewLua));
        hashWatch("census");
        return census;
    }

    private String scanFolderText(String folder) {
        StringBuilder sb = new StringBuilder();
        try {
            File dir = new File(module.eliteMobsDataFolder(), folder);
            if (!dir.isDirectory()) return "";
            try (var stream = Files.walk(dir.toPath())) {
                for (Path p : stream.filter(p -> p.toString().endsWith(".yml")).toList()) {
                    try { sb.append(Files.readString(p).toLowerCase(Locale.ROOT)).append('\n'); }
                    catch (Exception ignored) { }
                }
            }
        } catch (Throwable ignored) { }
        return sb.toString();
    }

    // ---------------------------------------------------------------
    // Hash watch (write-back guard): boot / shutdown / census refresh
    // ---------------------------------------------------------------

    public void hashWatch(String when) {
        try {
            File dir = new File(module.eliteMobsDataFolder(), "custombosses");
            if (!dir.isDirectory()) return;
            Map<String, String> fresh = new HashMap<>();
            File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
            if (files == null) return;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (File f : files) {
                byte[] digest = md.digest(Files.readAllBytes(f.toPath()));
                StringBuilder hex = new StringBuilder();
                for (byte b : digest) hex.append(String.format("%02x", b));
                fresh.put(f.getName(), hex.toString());
            }
            List<String> foreign = module.autoCoverage().hashScan(fresh);
            for (String file : foreign) {
                log.warning("[ExcelDrops] v86 hash-watch (" + when + "): boss file changed "
                        + "outside ExcelDrops: " + file + " — suppression is per-instance and "
                        + "unaffected; if EM reloaded from this file, the census refresh re-covers it.");
            }
        } catch (Throwable t) {
            log.warning("[ExcelDrops] v86 hash-watch (" + when + ") failed: " + t.getMessage());
        }
    }

    // ---------------------------------------------------------------
    // Spawn suppression + removal guard
    // ---------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpawn(EliteMobSpawnEvent event) {
        EliteEntity elite = event.getEliteMobEntity();
        if (elite == null || !(elite instanceof CustomBossEntity customBoss)) return;
        CustomBossesConfigFields fields = null;
        try { fields = customBoss.getCustomBossesConfigFields(); } catch (Throwable ignored) { }
        if (fields == null || fields.getFilename() == null) return;
        String file = fields.getFilename();
        if (!module.isCoveredBoss(file)) return;
        try {
            List<Object> unique = fields.getUniqueLootList();
            if (unique != null && !unique.isEmpty()) {
                module.autoCoverage().snapshot(file, unique);
                fields.setUniqueLootList(new ArrayList<>());
            }
            elite.setEliteLoot(false);
            try { fields.setClassLoot(false); } catch (Throwable ignored) { }
            log.info("[ExcelDrops] v86 suppressed per-instance loot for " + file
                    + " (snapshot items=" + module.autoCoverage().snapshotFor(file).size() + ")");
        } catch (Throwable t) {
            log.warning("[ExcelDrops] v86 suppression failed for " + file + ": " + t.getMessage());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EliteMobRemoveEvent event) {
        try {
            if (event.getEntity() != null) {
                module.autoCoverage().markRemoved(event.getEntity().getUniqueId());
            }
        } catch (Throwable ignored) { }
    }

    /** Disable path: restore every snapshotted uniqueLootList to its live fields object. */
    public void restoreSnapshots() {
        Map<String, List<Object>> all = module.autoCoverage().restoreAll();
        if (all.isEmpty()) return;
        try {
            Map<String, ? extends CustomBossesConfigFields> bosses = CustomBossesConfig.getCustomBosses();
            if (bosses != null) {
                for (CustomBossesConfigFields f : bosses.values()) {
                    if (f == null || f.getFilename() == null) continue;
                    List<Object> snap = all.get(AutoCoverage.normalize(f.getFilename()));
                    if (snap != null) {
                        try { f.setUniqueLootList(new ArrayList<>(snap)); } catch (Throwable ignored) { }
                    }
                }
            }
        } catch (Throwable t) {
            log.warning("[ExcelDrops] v86 snapshot restore failed: " + t.getMessage());
        }
        log.info("[ExcelDrops] v86 restored " + all.size() + " snapshotted uniqueLootList(s) on disable.");
        hashWatch("shutdown");
    }
}
