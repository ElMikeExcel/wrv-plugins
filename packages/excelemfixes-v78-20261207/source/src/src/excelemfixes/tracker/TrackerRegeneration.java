package excelemfixes.tracker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runtime regeneration for the tracker catalog (v67,
 * P-COMPAT-CENSUS-EMFIXES-ENUMERATED-DATA-20261204 follow-on).
 *
 * <p>Before v67 the catalog was produced ONLY offline by
 * tools/generate_tracker_catalog.py and the bundled
 * tracker-catalog.yml is an empty stub, so a new pack's
 * quests and bosses were silently missing from every
 * /progress denominator until a hand regeneration. This
 * class is the runtime counterpart, following the v65
 * QuestDiscovery pattern: the module scans the EliteMobs
 * data folder on disk (customquests + custombosses) at
 * every load and merges what the loaded catalog lacks.
 *
 * <p>Rules (same as v65 and the offline generator):
 * hand/generated data always wins — a quest file, boss file
 * or place already in the catalog is never modified. Every
 * generated entry is reported so the module can log it by
 * name. Disabled quests/bosses and dev artifacts
 * (test_quest.yml, test_&#47;dev_* files) never register.
 * A discovered primis_main_quest file missing from the
 * main chain is inserted in chain order (prologue first,
 * then numeric) — the generator's chain rule. A discovered
 * boss goes to the catalog place whose world matches its
 * spawn world (or whose id is that world); when none
 * matches, a new place is created keyed by that world.
 *
 * <p>v69: the dungeons list is now also derived at runtime
 * from content_packages (see regenerate overload taking
 * DiscoveredPackage + DiscoveredBossGroup): enabled
 * INSTANCED_DUNGEON / DYNAMIC_DUNGEON packages missing from
 * the loaded catalog merge in, following the offline
 * generator (generate_tracker_catalog.py) assignment rules.
 * The no-package overload keeps the loaded dungeons standing.
 *
 * <p>Pure logic — no Bukkit, no file IO; the module
 * supplies the disk scan (shared/EmDiscoveryScan).
 */
public final class TrackerRegeneration {

    /** One quest file as discovered on disk. */
    public record DiscoveredQuest(String file, String name,
                                  boolean enabled) {}

    /** One boss file as discovered on disk. */
    public record DiscoveredBoss(String file, String name, String level,
                                 String world, boolean enabled) {}

    /** One content_packages file as discovered on disk (v69). */
    public record DiscoveredPackage(String file, String name,
                                    String contentType, String world,
                                    String folder,
                                    List<String> objectiveFiles,
                                    boolean enabled) {
        public DiscoveredPackage {
            objectiveFiles = List.copyOf(objectiveFiles);
        }
    }

    /** One phase-merged boss group (v69): root file + cleaned
     *  root name, every member file, the root's folder and
     *  subfolder under custombosses, and its spawn worlds. */
    public record DiscoveredBossGroup(String rootFile, String rootName,
                                      List<String> memberFiles,
                                      String folder, String subfolder,
                                      List<String> worlds) {
        public DiscoveredBossGroup {
            memberFiles = List.copyOf(memberFiles);
            worlds = List.copyOf(worlds);
        }
    }

    /** The dungeon scan bundle (v69). */
    public record DungeonScan(List<DiscoveredPackage> packages,
                              List<DiscoveredBossGroup> groups) {
        public DungeonScan {
            packages = List.copyOf(packages);
            groups = List.copyOf(groups);
        }
    }

    /** The outcome of one regeneration pass. */
    public record Report(TrackerCatalog catalog,
                         List<String> addedQuests,
                         List<String> addedChainFiles,
                         List<String> addedBosses,
                         List<String> addedPlaces,
                         List<String> addedDungeons,
                         List<String> skippedDisabled,
                         List<String> skippedDevArtifact) {
        public Report {
            addedQuests = List.copyOf(addedQuests);
            addedChainFiles = List.copyOf(addedChainFiles);
            addedBosses = List.copyOf(addedBosses);
            addedPlaces = List.copyOf(addedPlaces);
            addedDungeons = List.copyOf(addedDungeons);
            skippedDisabled = List.copyOf(skippedDisabled);
            skippedDevArtifact = List.copyOf(skippedDevArtifact);
        }
    }

    private static final Pattern CHAIN_NUM =
            Pattern.compile("primis_main_quest_(\\d+)\\.yml");

    private TrackerRegeneration() {}

    static boolean isDevArtifact(String file) {
        String lower = file.toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("test_") || lower.startsWith("dev_")
                || lower.equals("test.yml");
    }

    /** Chain order key: prologue (0,0), numbered (1,n), other (2,0). */
    static long[] chainKey(String file) {
        if (file.equals("primis_main_quest_.yml")) return new long[]{0, 0};
        Matcher m = CHAIN_NUM.matcher(file);
        if (m.matches()) return new long[]{1, Long.parseLong(m.group(1))};
        return new long[]{2, 0};
    }

    public static Report regenerate(TrackerCatalog base,
                                    List<DiscoveredQuest> quests,
                                    List<DiscoveredBoss> bosses) {
        return regenerate(base, quests, bosses, null);
    }

    /** v69 overload: when scan is non-null, dungeons are also
     *  derived from content packages (hand dungeons win). */
    public static Report regenerate(TrackerCatalog base,
                                    List<DiscoveredQuest> quests,
                                    List<DiscoveredBoss> bosses,
                                    DungeonScan scan) {
        Map<String, TrackerCatalog.QuestInfo> byFile =
                new LinkedHashMap<>(base.questsByFile());
        List<String> chain = new ArrayList<>(base.mainChain());
        List<String> addedQuests = new ArrayList<>();
        List<String> addedChain = new ArrayList<>();
        List<String> disabled = new ArrayList<>();
        List<String> dev = new ArrayList<>();
        for (DiscoveredQuest q : quests) {
            if (!q.enabled()) {
                disabled.add(q.file());
                continue;
            }
            if (isDevArtifact(q.file())) {
                dev.add(q.file());
                continue;
            }
            if (!byFile.containsKey(q.file())) {
                byFile.put(q.file(), new TrackerCatalog.QuestInfo(q.file(),
                        q.name() == null || q.name().isBlank()
                                ? q.file() : q.name()));
                addedQuests.add(q.file());
            }
            if (q.file().startsWith("primis_main_quest")
                    && !chain.contains(q.file())) {
                chain.add(q.file());
                addedChain.add(q.file());
            }
        }
        chain.sort((a, b) -> {
            long[] ka = chainKey(a), kb = chainKey(b);
            int c = Long.compare(ka[0], kb[0]);
            return c != 0 ? c : Long.compare(ka[1], kb[1]);
        });

        Map<String, TrackerCatalog.PlaceInfo> places = new LinkedHashMap<>();
        java.util.Set<String> knownBossFiles = new java.util.HashSet<>();
        for (TrackerCatalog.PlaceInfo p : base.places()) {
            places.put(p.id(), p);
            for (TrackerCatalog.BossInfo b : p.bosses()) {
                knownBossFiles.add(b.file());
            }
        }
        List<String> addedBosses = new ArrayList<>();
        List<String> addedPlaces = new ArrayList<>();
        Map<String, List<TrackerCatalog.BossInfo>> pending =
                new LinkedHashMap<>();
        for (DiscoveredBoss b : bosses) {
            if (!b.enabled()) {
                disabled.add(b.file());
                continue;
            }
            if (isDevArtifact(b.file())) {
                dev.add(b.file());
                continue;
            }
            if (knownBossFiles.contains(b.file())) continue;
            String world = b.world() == null ? "" : b.world();
            TrackerCatalog.PlaceInfo target = null;
            for (TrackerCatalog.PlaceInfo p : places.values()) {
                if (p.world().equals(world) || p.id().equals(world)) {
                    target = p;
                    break;
                }
            }
            String key = target != null ? target.id()
                    : (world.isBlank() ? "discovered" : world);
            pending.computeIfAbsent(key, k -> new ArrayList<>())
                    .add(new TrackerCatalog.BossInfo(
                            b.name() == null || b.name().isBlank()
                                    ? b.file() : b.name(),
                            b.level() == null ? "" : b.level(), b.file()));
            knownBossFiles.add(b.file());
            addedBosses.add(b.file());
        }
        for (Map.Entry<String, List<TrackerCatalog.BossInfo>> e
                : pending.entrySet()) {
            TrackerCatalog.PlaceInfo existing = places.get(e.getKey());
            if (existing != null) {
                List<TrackerCatalog.BossInfo> all =
                        new ArrayList<>(existing.bosses());
                all.addAll(e.getValue());
                places.put(existing.id(), new TrackerCatalog.PlaceInfo(
                        existing.id(), existing.name(), existing.world(),
                        all));
            } else {
                places.put(e.getKey(), new TrackerCatalog.PlaceInfo(
                        e.getKey(), e.getKey(), e.getKey(), e.getValue()));
                addedPlaces.add(e.getKey());
            }
        }
        List<TrackerCatalog.DungeonInfo> dungeons =
                new ArrayList<>(base.dungeons());
        List<String> addedDungeons = new ArrayList<>();
        if (scan != null) {
            deriveDungeons(scan, dungeons, addedDungeons, disabled);
        }
        TrackerCatalog merged = TrackerCatalog.fromParts(byFile, chain,
                dungeons, new ArrayList<>(places.values()));
        return new Report(merged, addedQuests, addedChain, addedBosses,
                addedPlaces, addedDungeons, disabled, dev);
    }

    /** Generator slug: strip colour codes, lowercase, runs of
     *  non-alphanumerics become one underscore, trimmed. */
    public static String slug(String stem) {
        String s = stem.replaceAll("(?i)&[0-9a-fk-orx]", "")
                .replaceAll("\u00a7.", "").trim().toLowerCase(
                        java.util.Locale.ROOT);
        s = s.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isBlank() ? "x" : s;
    }

    private static void deriveDungeons(DungeonScan scan,
            List<TrackerCatalog.DungeonInfo> dungeons,
            List<String> addedDungeons, List<String> disabled) {
        java.util.Set<String> knownIds = new java.util.HashSet<>();
        for (TrackerCatalog.DungeonInfo d : dungeons) knownIds.add(d.id());
        Map<String, DiscoveredPackage> bySubfolder = new LinkedHashMap<>();
        Map<String, DiscoveredPackage> byObjective = new LinkedHashMap<>();
        Map<String, DiscoveredPackage> byWorld = new LinkedHashMap<>();
        Map<String, DiscoveredPackage> byFolder = new LinkedHashMap<>();
        Map<String, DiscoveredPackage> byStem = new LinkedHashMap<>();
        List<DiscoveredPackage> dungeonPkgs = new ArrayList<>();
        for (DiscoveredPackage pkg : scan.packages()) {
            if (!pkg.enabled()) { disabled.add(pkg.file()); continue; }
            if (!pkg.folder().isBlank()) {
                bySubfolder.putIfAbsent(pkg.folder(), pkg);
                byFolder.putIfAbsent(pkg.folder(), pkg);
            }
            for (String obj : pkg.objectiveFiles()) {
                byObjective.putIfAbsent(obj, pkg);
            }
            if (!pkg.world().isBlank()) byWorld.putIfAbsent(pkg.world(), pkg);
            String stem = pkg.file().endsWith(".yml")
                    ? pkg.file().substring(0, pkg.file().length() - 4)
                    : pkg.file();
            byStem.putIfAbsent(stem, pkg);
            String ct = pkg.contentType() == null ? ""
                    : pkg.contentType().toUpperCase(java.util.Locale.ROOT);
            if (ct.equals("INSTANCED_DUNGEON")
                    || ct.equals("DYNAMIC_DUNGEON")) {
                dungeonPkgs.add(pkg);
            }
        }
        Map<String, DiscoveredBossGroup> groupByMember = new HashMap<>();
        for (DiscoveredBossGroup g : scan.groups()) {
            for (String m : g.memberFiles()) groupByMember.put(m, g);
        }
        // Assign each boss group to a package, generator order:
        // subfolder, objective, world, folder/stem.
        Map<DiscoveredPackage, List<DiscoveredBossGroup>> assigned =
                new LinkedHashMap<>();
        for (DiscoveredBossGroup g : scan.groups()) {
            DiscoveredPackage pkg = null;
            if (!g.subfolder().isBlank()) pkg = bySubfolder.get(g.subfolder());
            if (pkg == null) {
                for (String m : g.memberFiles()) {
                    if (byObjective.containsKey(m)) {
                        pkg = byObjective.get(m); break;
                    }
                }
            }
            if (pkg == null) {
                for (String w : g.worlds()) {
                    if (byWorld.containsKey(w)) { pkg = byWorld.get(w); break; }
                }
            }
            if (pkg == null && !g.folder().isBlank()) {
                pkg = byFolder.get(g.folder());
                if (pkg == null) pkg = byStem.get(g.folder());
            }
            if (pkg != null) {
                assigned.computeIfAbsent(pkg, k -> new ArrayList<>()).add(g);
            }
        }
        for (DiscoveredPackage pkg : dungeonPkgs) {
            String stem = pkg.file().endsWith(".yml")
                    ? pkg.file().substring(0, pkg.file().length() - 4)
                    : pkg.file();
            String id = slug(stem);
            if (knownIds.contains(id)) continue; // hand data wins
            java.util.Set<String> objNames = new java.util.TreeSet<>();
            for (String fn : pkg.objectiveFiles()) {
                DiscoveredBossGroup g = groupByMember.get(fn);
                if (g != null) objNames.add(g.rootName() == null
                        || g.rootName().isBlank() ? stemOf(g.rootFile())
                        : g.rootName());
            }
            java.util.Set<String> bossNames = new java.util.TreeSet<>();
            java.util.Set<String> bossFiles = new java.util.TreeSet<>();
            for (DiscoveredBossGroup g
                    : assigned.getOrDefault(pkg, List.of())) {
                bossNames.add(g.rootName() == null || g.rootName().isBlank()
                        ? stemOf(g.rootFile()) : g.rootName());
                bossFiles.add(g.rootFile());
            }
            dungeons.add(new TrackerCatalog.DungeonInfo(id,
                    pkg.name() == null || pkg.name().isBlank()
                            ? stem : pkg.name(),
                    pkg.world() == null ? "" : pkg.world(),
                    new ArrayList<>(objNames), new ArrayList<>(bossNames),
                    new ArrayList<>(bossFiles)));
            knownIds.add(id);
            addedDungeons.add(id);
        }
        dungeons.sort((a, b) -> a.id().compareTo(b.id()));
    }

    private static String stemOf(String file) {
        return file.endsWith(".yml")
                ? file.substring(0, file.length() - 4) : file;
    }
}
