package excelemfixes.shared;

import excelemfixes.dropguide.DropIndex;
import excelemfixes.dropguide.DropRegeneration;
import excelemfixes.tracker.TrackerRegeneration;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Disk scan of the live EliteMobs data folder for the v67
 * runtime regeneration of the drop index and the tracker
 * catalog (DropRegeneration / TrackerRegeneration). Reads
 * customquests, custombosses and customitems with SnakeYAML
 * (the same loader the index/catalog classes use), so the
 * scan sees exactly what EliteMobs sees. A file that fails
 * to parse is skipped — one bad file never fails the scan,
 * and a failed scan never touches the loaded data (the
 * calling modules keep the loaded index/catalog standing).
 *
 * Boss name cleaning mirrors the offline generator's
 * clean_boss_name in its simple form: a leading "$bossLevel"
 * token is stripped. Level "dynamic" files report their
 * trailing comment-free scalar as-is ("" when non-numeric
 * text follows, matching the generator's str(level)).
 */
public final class EmDiscoveryScan {

    private EmDiscoveryScan() {}

    // ------------------------------------------------------------ quests

    public static List<TrackerRegeneration.DiscoveredQuest> scanQuests(
            File emDataFolder) {
        List<TrackerRegeneration.DiscoveredQuest> out = new ArrayList<>();
        File dir = new File(emDataFolder, "customquests");
        if (!dir.isDirectory()) return out;
        for (Path p : ymlFiles(dir)) {
            Map<String, Object> data = load(p);
            if (data == null) continue;
            String name = str(data.get("name"));
            out.add(new TrackerRegeneration.DiscoveredQuest(
                    p.getFileName().toString(),
                    name.isBlank() ? p.getFileName().toString() : name,
                    !Boolean.FALSE.equals(data.get("isEnabled"))));
        }
        out.sort((a, b) -> a.file().compareTo(b.file()));
        return out;
    }

    // ------------------------------------------------------------ bosses

    /** Bosses for the tracker: file, cleaned name, level, spawn world. */
    public static List<TrackerRegeneration.DiscoveredBoss> scanBosses(
            File emDataFolder) {
        List<TrackerRegeneration.DiscoveredBoss> out = new ArrayList<>();
        for (BossRaw b : rawBosses(emDataFolder)) {
            out.add(new TrackerRegeneration.DiscoveredBoss(b.file(),
                    b.name(), b.level(), b.world(), b.enabled()));
        }
        return out;
    }

    /** Bosses for the drop index, unique-loot drops resolved
     *  against customitems (name/material/lore/enchantments;
     *  chances discarded — the index never carries chances). */
    public static List<DropRegeneration.DiscoveredMob> scanMobs(
            File emDataFolder) {
        Map<String, Map<String, Object>> items = itemsByFile(emDataFolder);
        List<DropRegeneration.DiscoveredMob> out = new ArrayList<>();
        File dir = new File(emDataFolder, "custombosses");
        if (!dir.isDirectory()) return out;
        // Enabled boss files only (the generator excludes disabled
        // files before grouping), keyed by filename.
        Map<String, Map<String, Object>> bosses = new LinkedHashMap<>();
        Map<String, Boolean> enabledByFile = new LinkedHashMap<>();
        for (Path p : ymlFiles(dir)) {
            Map<String, Object> data = load(p);
            if (data == null) continue;
            String file = p.getFileName().toString();
            boolean enabled = !Boolean.FALSE.equals(data.get("isEnabled"));
            enabledByFile.put(file, enabled);
            if (enabled) bosses.put(file, data);
        }
        // Phase merging, mirroring the generator: a boss file's
        // "phases" list names its phase files; phases fold into
        // their root, and a _pN file folds into its base file.
        Map<String, String> phaseOf = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Object>> e : bosses.entrySet()) {
            for (Object ph : listOf(e.getValue().get("phases"))) {
                String target = str(ph).split(":")[0];
                if (bosses.containsKey(target) && !target.equals(e.getKey())) {
                    phaseOf.put(target, e.getKey());
                }
            }
        }
        for (String file : bosses.keySet()) {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(.+)_p\\d+\\.yml").matcher(file);
            if (m.matches() && bosses.containsKey(m.group(1) + ".yml")
                    && !phaseOf.containsKey(file)) {
                phaseOf.put(file, m.group(1) + ".yml");
            }
        }
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String file : bosses.keySet()) {
            String root = file;
            java.util.Set<String> seen = new java.util.HashSet<>();
            while (phaseOf.containsKey(root) && seen.add(root)) {
                root = phaseOf.get(root);
            }
            groups.computeIfAbsent(root, k -> new ArrayList<>()).add(file);
        }
        for (Map.Entry<String, List<String>> group : groups.entrySet()) {
            Map<String, Object> root = bosses.get(group.getKey());
            List<DropIndex.Drop> drops = new ArrayList<>();
            java.util.Set<String> seenItems = new java.util.HashSet<>();
            boolean classLoot = false;
            String classLootRank = "";
            boolean randomLoot = false;
            boolean standardLoot = false;
            for (String member : group.getValue()) {
                Map<String, Object> data = bosses.get(member);
                for (Object raw : listOf(data.get("uniqueLootList"))) {
                    String fn = lootFilename(raw);
                    if (fn == null || !seenItems.add(fn)) continue;
                    Map<String, Object> item = items.get(fn);
                    if (item == null) continue;
                    drops.add(new DropIndex.Drop(str(item.get("name")),
                            str(item.get("material")), "unique",
                            strList(item.get("lore")),
                            strList(item.get("enchantments")), "", ""));
                }
                if (Boolean.TRUE.equals(data.get("classLoot"))) {
                    classLoot = true;
                    classLootRank = str(data.get("classLootRank"));
                }
                randomLoot |= Boolean.TRUE.equals(data.get("dropsRandomLoot"));
                standardLoot |= Boolean.TRUE.equals(
                        data.get("dropsEliteMobsLoot"));
            }
            String file = group.getKey();
            String id = file.endsWith(".yml")
                    ? file.substring(0, file.length() - 4) : file;
            out.add(new DropRegeneration.DiscoveredMob(id,
                    cleanBossName(str(root.get("name"))),
                    str(root.get("level")),
                    str(root.get("entityType")), spawnWorld(root),
                    true, standardLoot, classLoot, classLootRank,
                    randomLoot, drops));
        }
        // Disabled roots surface as skipped-disabled in the report.
        for (Map.Entry<String, Boolean> e : enabledByFile.entrySet()) {
            if (e.getValue()) continue;
            String file = e.getKey();
            String id = file.endsWith(".yml")
                    ? file.substring(0, file.length() - 4) : file;
            out.add(new DropRegeneration.DiscoveredMob(id, id, "", "",
                    "", false, false, false, "", false, List.of()));
        }
        out.sort((a, b) -> a.id().compareTo(b.id()));
        return out;
    }

    // ------------------------------------------------------------ dungeons (v69)

    /**
     * v69 dungeon scan: content_packages (id/name/contentType/
     * world/folder/objective boss filenames) plus phase-merged
     * boss groups with folder/subfolder/worlds, mirroring
     * generate_tracker_catalog.py. Objective entries use the
     * same loot-entry parsing as uniqueLootList.
     */
    public static TrackerRegeneration.DungeonScan scanDungeons(
            File emDataFolder) {
        List<TrackerRegeneration.DiscoveredPackage> pkgs = new ArrayList<>();
        File pdir = new File(emDataFolder, "content_packages");
        if (pdir.isDirectory()) {
            for (Path pth : ymlFiles(pdir)) {
                Map<String, Object> data = load(pth);
                if (data == null) continue;
                List<String> objectives = new ArrayList<>();
                for (Object o : listOf(data.get("dungeonObjectives"))) {
                    String fn = lootFilename(o);
                    if (fn != null) objectives.add(fn);
                }
                pkgs.add(new TrackerRegeneration.DiscoveredPackage(
                        pth.getFileName().toString(),
                        str(data.get("name")),
                        str(data.get("contentType")),
                        str(data.get("worldName")),
                        str(data.get("dungeonConfigFolderName")),
                        objectives,
                        !Boolean.FALSE.equals(data.get("isEnabled"))));
            }
        }
        pkgs.sort((a, b) -> a.file().compareTo(b.file()));
        // Boss groups: enabled files only, phases fold into roots.
        List<TrackerRegeneration.DiscoveredBossGroup> groups = new ArrayList<>();
        File bdir = new File(emDataFolder, "custombosses");
        if (bdir.isDirectory()) {
            Map<String, Map<String, Object>> bosses = new LinkedHashMap<>();
            Map<String, Path> paths = new LinkedHashMap<>();
            for (Path pth : ymlFiles(bdir)) {
                Map<String, Object> data = load(pth);
                if (data == null) continue;
                if (Boolean.FALSE.equals(data.get("isEnabled"))) continue;
                bosses.put(pth.getFileName().toString(), data);
                paths.put(pth.getFileName().toString(), pth);
            }
            Map<String, String> phaseOf = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Object>> e : bosses.entrySet()) {
                for (Object ph : listOf(e.getValue().get("phases"))) {
                    String target = str(ph).split(":")[0];
                    if (bosses.containsKey(target)
                            && !target.equals(e.getKey())) {
                        phaseOf.put(target, e.getKey());
                    }
                }
            }
            for (String file : bosses.keySet()) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("(.+)_p\\d+\\.yml").matcher(file);
                if (m.matches() && bosses.containsKey(m.group(1) + ".yml")
                        && !phaseOf.containsKey(file)) {
                    phaseOf.put(file, m.group(1) + ".yml");
                }
            }
            Map<String, List<String>> byRoot = new LinkedHashMap<>();
            for (String file : bosses.keySet()) {
                String r = file;
                java.util.Set<String> seen = new java.util.HashSet<>();
                while (phaseOf.containsKey(r) && seen.add(r)) r = phaseOf.get(r);
                byRoot.computeIfAbsent(r, k -> new ArrayList<>()).add(file);
            }
            for (Map.Entry<String, List<String>> e : byRoot.entrySet()) {
                Map<String, Object> data = bosses.get(e.getKey());
                Path rel = bdir.toPath().relativize(paths.get(e.getKey()));
                String folder = rel.getNameCount() > 1
                        ? rel.getName(0).toString() : "";
                String subfolder = rel.getNameCount() > 2
                        ? rel.getName(rel.getNameCount() - 2).toString() : "";
                List<String> worlds = new ArrayList<>();
                for (Object loc : listOf(data.get("spawnLocations"))) {
                    String w = spawnWorld(data);
                    if (!w.isBlank()) { worlds.add(w); break; }
                }
                groups.add(new TrackerRegeneration.DiscoveredBossGroup(
                        e.getKey(), cleanDungeonBossName(str(data.get("name"))),
                        e.getValue(), folder, subfolder, worlds));
            }
        }
        groups.sort((a, b) -> a.rootFile().compareTo(b.rootFile()));
        return new TrackerRegeneration.DungeonScan(pkgs, groups);
    }

    /** Generator clean_boss_name: strip every $var token. */
    public static String cleanDungeonBossName(String name) {
        String n = name == null ? "" : name;
        n = n.replaceAll("\\$[A-Za-z]+", "").trim();
        return n.replaceAll("\\s+", " ");
    }

    // ------------------------------------------------------------- internals

    private record BossRaw(String file, String name, String level,
                           String world, boolean enabled) {}

    private static List<BossRaw> rawBosses(File emDataFolder) {
        List<BossRaw> out = new ArrayList<>();
        File dir = new File(emDataFolder, "custombosses");
        if (!dir.isDirectory()) return out;
        for (Path p : ymlFiles(dir)) {
            Map<String, Object> data = load(p);
            if (data == null) continue;
            out.add(new BossRaw(p.getFileName().toString(),
                    cleanBossName(str(data.get("name"))),
                    str(data.get("level")), spawnWorld(data),
                    !Boolean.FALSE.equals(data.get("isEnabled"))));
        }
        out.sort((a, b) -> a.file().compareTo(b.file()));
        return out;
    }

    private static Map<String, Map<String, Object>> itemsByFile(
            File emDataFolder) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        File dir = new File(emDataFolder, "customitems");
        if (!dir.isDirectory()) return out;
        for (Path p : ymlFiles(dir)) {
            Map<String, Object> data = load(p);
            if (data == null) continue;
            if (Boolean.FALSE.equals(data.get("isEnabled"))) continue;
            out.putIfAbsent(p.getFileName().toString(), data);
        }
        return out;
    }

    /** First spawn location's world token ("world,x,y,z,..."). */
    private static String spawnWorld(Map<String, Object> boss) {
        for (Object loc : listOf(boss.get("spawnLocations"))) {
            String s = str(loc);
            int comma = s.indexOf(',');
            return comma > 0 ? s.substring(0, comma) : s;
        }
        return "";
    }

    /** uniqueLootList entry -> item filename (chance discarded). */
    public static String lootFilename(Object entry) {
        if (entry instanceof Map<?, ?> map) {
            Object fn = map.get("filename");
            return fn == null ? null : String.valueOf(fn);
        }
        if (entry instanceof String s) {
            if (s.contains("=")) {
                for (String part : s.split(":")) {
                    if (part.startsWith("filename=")) {
                        return part.substring("filename=".length());
                    }
                }
                return null;
            }
            int colon = s.lastIndexOf(':');
            if (colon > 0) {
                try {
                    Double.parseDouble(s.substring(colon + 1));
                    return s.substring(0, colon);
                } catch (NumberFormatException e) {
                    return s;
                }
            }
            return s;
        }
        return null;
    }

    public static String cleanBossName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.startsWith("$bossLevel")) {
            n = n.substring("$bossLevel".length()).trim();
        }
        return n;
    }

    private static List<Path> ymlFiles(File dir) {
        List<Path> out = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(dir.toPath())) {
            for (Path p : walk.filter(p -> p.toString().endsWith(".yml"))
                    .filter(p -> !p.getFileName().toString().contains(".bak"))
                    .toList()) {
                out.add(p);
            }
        } catch (Exception e) {
            return out;
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> load(Path p) {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            Object root = new Yaml().load(r);
            return root instanceof Map ? (Map<String, Object>) root : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static List<?> listOf(Object o) {
        return o instanceof List<?> l ? l : List.of();
    }

    private static List<String> strList(Object o) {
        List<String> out = new ArrayList<>();
        for (Object e : listOf(o)) out.add(str(e));
        return out;
    }
}
