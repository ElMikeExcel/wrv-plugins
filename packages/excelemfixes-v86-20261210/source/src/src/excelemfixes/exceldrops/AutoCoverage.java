package excelemfixes.exceldrops;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ExcelDrops v86 (FO-DROP-1796927327939, Mike directive 2026-12-10):
 * AUTOMATIC coverage for future packs — no hand-kept boss list.
 *
 * Pure-Java core (harness-proven, no Bukkit/EM types):
 *  - Census classification (Duet Q1): every custom boss is classified
 *    at boot and after every EM reload by a reference scan, never by
 *    a hand list. Default = COVERED when its loot table is non-empty.
 *    Exclusions, in precedence order: explicit opt-out (present-wrap
 *    dummies + the Christmas bosses until the present-transform spike
 *    lands) > .lua powers (REVIEW — neither covered nor excluded
 *    silently) > summoned adds/reinforcements referenced by other
 *    bosses' powers > arena-referenced wave mobs > quest targets
 *    whose loot holds quest items/keys (excluded AND named) >
 *    empty loot table (skipped). Event/regional bosses are covered
 *    and counted separately.
 *  - Snapshot store: at a covered boss's spawn, its uniqueLootList is
 *    snapshotted here keyed by config filename (first snapshot wins —
 *    it is the original, pre-suppression list, and the chest
 *    generation source); the glue then empties the live list. On
 *    disable, restoreAll() hands every snapshot back.
 *  - Death guard (Duet Q4): a chest fires ONCE per entity UUID, and
 *    never for an entity recorded as removed (not a real death).
 *  - Hash watch (write-back guard): boot/shutdown/post-reload hashes
 *    of the EliteMobs boss files; a change ExcelDrops did not write
 *    itself is reported so the glue can alarm + restore.
 */
public final class AutoCoverage {

    public enum Category {
        COVERED, COVERED_EVENT, EXCLUDED_OPTOUT, REVIEW_LUA,
        EXCLUDED_SUMMONED, EXCLUDED_ARENA, EXCLUDED_QUEST_ITEM, SKIPPED_EMPTY
    }

    /** One boss as the reference scan sees it (all signals computed by the glue scan). */
    public static final class BossView {
        public String filename = "";
        public boolean hasLoot;
        public boolean referencedByPower;
        public boolean arenaReferenced;
        public boolean questTarget;
        public boolean lootHasQuestItem;
        public boolean hasLuaPower;
        public boolean eventRegional;
        public boolean optOut;
        public BossView(String filename) { this.filename = filename == null ? "" : filename; }
    }

    public static Category classify(BossView v) {
        if (v == null) return Category.SKIPPED_EMPTY;
        if (v.optOut) return Category.EXCLUDED_OPTOUT;
        if (v.hasLuaPower) return Category.REVIEW_LUA;
        if (v.referencedByPower) return Category.EXCLUDED_SUMMONED;
        if (v.arenaReferenced) return Category.EXCLUDED_ARENA;
        if (v.questTarget && v.lootHasQuestItem) return Category.EXCLUDED_QUEST_ITEM;
        if (!v.hasLoot) return Category.SKIPPED_EMPTY;
        return v.eventRegional ? Category.COVERED_EVENT : Category.COVERED;
    }

    public static boolean isCovered(Category c) {
        return c == Category.COVERED || c == Category.COVERED_EVENT;
    }

    /** Census result: filename (normalized, no .yml) -> category, plus per-category counts. */
    public static final class Census {
        public final Map<String, Category> byFile = new LinkedHashMap<>();
        public final List<String> questItemExcluded = new ArrayList<>();
        public final List<String> reviewLua = new ArrayList<>();
        public Map<Category, Integer> counts() {
            Map<Category, Integer> out = new LinkedHashMap<>();
            for (Category c : Category.values()) out.put(c, 0);
            for (Category c : byFile.values()) out.put(c, out.get(c) + 1);
            return out;
        }
    }

    public static Census census(List<BossView> views) {
        Census out = new Census();
        if (views == null) return out;
        for (BossView v : views) {
            if (v == null) continue;
            Category c = classify(v);
            out.byFile.put(normalize(v.filename), c);
            if (c == Category.EXCLUDED_QUEST_ITEM) out.questItemExcluded.add(normalize(v.filename));
            if (c == Category.REVIEW_LUA) out.reviewLua.add(normalize(v.filename));
        }
        return out;
    }

    public static String normalize(String filename) {
        if (filename == null) return "";
        String s = filename.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.endsWith(".yml")) s = s.substring(0, s.length() - 4);
        return s;
    }

    // ---------------------------------------------------------------
    // Snapshot store (uniqueLootList originals, keyed by filename)
    // ---------------------------------------------------------------
    private final Map<String, List<Object>> snapshots = new LinkedHashMap<>();

    /** First snapshot wins (the pre-suppression original). Returns true when stored. */
    public synchronized boolean snapshot(String filename, List<Object> uniqueLootList) {
        String key = normalize(filename);
        if (key.isEmpty() || uniqueLootList == null) return false;
        if (snapshots.containsKey(key)) return false;
        snapshots.put(key, Collections.unmodifiableList(new ArrayList<>(uniqueLootList)));
        return true;
    }

    public synchronized List<Object> snapshotFor(String filename) {
        List<Object> s = snapshots.get(normalize(filename));
        return s == null ? List.of() : s;
    }

    public synchronized boolean hasSnapshot(String filename) {
        return snapshots.containsKey(normalize(filename));
    }

    public synchronized int snapshotCount() { return snapshots.size(); }

    /** Disable path: hand every snapshot back for restoration, then clear. */
    public synchronized Map<String, List<Object>> restoreAll() {
        Map<String, List<Object>> out = new LinkedHashMap<>(snapshots);
        snapshots.clear();
        return out;
    }

    // ---------------------------------------------------------------
    // Death guard (Duet Q4): once per entity UUID, never on removal
    // ---------------------------------------------------------------
    private final Set<UUID> fired = new HashSet<>();
    private final Set<UUID> removed = new HashSet<>();

    public synchronized void markRemoved(UUID entityId) {
        if (entityId != null) removed.add(entityId);
    }

    public synchronized boolean wasRemoved(UUID entityId) {
        return entityId != null && removed.contains(entityId);
    }

    /** True exactly once per UUID, and never after a removal was recorded first. */
    public synchronized boolean tryFire(UUID entityId) {
        if (entityId == null || removed.contains(entityId)) return false;
        return fired.add(entityId);
    }

    // ---------------------------------------------------------------
    // Hash watch (write-back guard)
    // ---------------------------------------------------------------
    private final Map<String, String> fileHashes = new HashMap<>();
    private final Set<String> ownWrites = new HashSet<>();

    public synchronized void noteOwnWrite(String filename) { ownWrites.add(normalize(filename)); }

    /**
     * Compare a fresh hash scan against the standing one. Returns the
     * filenames whose hash changed without ExcelDrops writing them.
     * The first scan only establishes the baseline (empty result).
     */
    public synchronized List<String> hashScan(Map<String, String> fresh) {
        List<String> foreign = new ArrayList<>();
        if (fresh == null) return foreign;
        if (!fileHashes.isEmpty()) {
            for (Map.Entry<String, String> e : fresh.entrySet()) {
                String key = normalize(e.getKey());
                String before = fileHashes.get(key);
                if (before != null && !before.equals(e.getValue()) && !ownWrites.contains(key)) {
                    foreign.add(key);
                }
            }
        }
        fileHashes.clear();
        for (Map.Entry<String, String> e : fresh.entrySet()) {
            fileHashes.put(normalize(e.getKey()), e.getValue());
        }
        ownWrites.clear();
        return foreign;
    }
}
