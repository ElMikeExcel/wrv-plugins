package excelemfixes.dropguide;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runtime regeneration for the drop index (v67,
 * P-COMPAT-CENSUS-EMFIXES-ENUMERATED-DATA-20261204 follow-on).
 *
 * <p>Before v67 the drop index was produced ONLY offline, at
 * build time, by tools/generate_index.py from a pull of the
 * live EliteMobs configs, and the bundled drops-index.yml is
 * an empty stub. A content pack installed after the last
 * regeneration was silently absent from /drops until someone
 * re-ran the generator by hand. This class is the runtime
 * counterpart, following the v65 QuestDiscovery pattern: the
 * module scans the EliteMobs data folder actually on disk
 * (custombosses + customitems) at every load and merges in
 * every enabled boss the loaded index does not already cover.
 *
 * <p>Rules (same as v65): hand/generated data always wins —
 * a mob id already present in ANY place of the loaded index
 * is never touched, including its drop list. Every generated
 * mob is reported so the module can log it by name. A
 * discovered mob goes to the place whose id is its spawn
 * world; when no such place exists a new place is created
 * with that world as its id/name (kind "zone") — the offline
 * generator's content-package grouping is NOT reproduced at
 * runtime, so a regenerated place is a plain world grouping
 * until the next offline regeneration refines it. Loot
 * entries mirror the generator's derivable rules: the boss's
 * uniqueLootList items (name/material from customitems,
 * chances discarded — the index never carries chances), a
 * generic class-loot entry when the boss has classLoot but
 * no unique items, and a random-loot entry when the boss
 * drops random loot. A mob with no derivable drops at all is
 * still registered (with an empty drop list) when it drops
 * standard EliteMobs loot, and skipped otherwise — exactly
 * the generator's mobs_no_drops exclusion.
 *
 * <p>Pure logic — no Bukkit, no file IO; the module supplies
 * the disk scan (shared/EmDiscoveryScan).
 */
public final class DropRegeneration {

    /** One boss file as discovered on disk, drops pre-resolved. */
    public record DiscoveredMob(String id, String name, String level,
                                  String entity, String world,
                                  boolean enabled, boolean standardLoot,
                                  boolean classLoot, String classLootRank,
                                  boolean randomLoot,
                                  List<DropIndex.Drop> uniqueDrops) {
        public DiscoveredMob {
            uniqueDrops = uniqueDrops == null ? List.of()
                    : List.copyOf(uniqueDrops);
        }
    }

    /** The outcome of one regeneration pass. */
    public record Report(DropIndex index,
                         List<String> addedMobs,
                         List<String> addedPlaces,
                         List<String> alreadyPresent,
                         List<String> skippedDisabled,
                         List<String> skippedNoDrops) {
        public Report {
            addedMobs = List.copyOf(addedMobs);
            addedPlaces = List.copyOf(addedPlaces);
            alreadyPresent = List.copyOf(alreadyPresent);
            skippedDisabled = List.copyOf(skippedDisabled);
            skippedNoDrops = List.copyOf(skippedNoDrops);
        }
    }

    private DropRegeneration() {}

    public static Report regenerate(DropIndex base,
                                    List<DiscoveredMob> discovered) {
        Map<String, DropIndex.Place> places = new LinkedHashMap<>();
        java.util.Set<String> knownMobs = new java.util.HashSet<>();
        for (DropIndex.Place p : base.places()) {
            places.put(p.id(), p);
            for (DropIndex.Mob m : p.mobs()) knownMobs.add(m.id());
        }
        List<String> addedMobs = new ArrayList<>();
        List<String> addedPlaces = new ArrayList<>();
        List<String> already = new ArrayList<>();
        List<String> disabled = new ArrayList<>();
        List<String> noDrops = new ArrayList<>();
        // New mobs grouped by target place id, in discovery order.
        Map<String, List<DropIndex.Mob>> pending = new LinkedHashMap<>();
        Map<String, String> pendingWorld = new LinkedHashMap<>();
        for (DiscoveredMob d : discovered) {
            if (!d.enabled()) {
                disabled.add(d.id());
                continue;
            }
            if (knownMobs.contains(d.id())) {
                already.add(d.id());
                continue;
            }
            List<DropIndex.Drop> drops = new ArrayList<>(d.uniqueDrops());
            boolean hasClassloot = drops.stream()
                    .anyMatch(x -> "classloot".equals(x.kind()));
            if (d.classLoot() && !hasClassloot) {
                drops.add(new DropIndex.Drop("&fClass Loot", "CHEST",
                        "classloot-generic", List.of(), List.of(), "",
                        d.classLootRank() == null || d.classLootRank().isBlank()
                                ? "BOSS" : d.classLootRank()));
            }
            if (d.randomLoot()) {
                drops.add(new DropIndex.Drop("&fRandom Loot", "CHEST",
                        "random", List.of(), List.of(), "", ""));
            }
            if (drops.isEmpty() && !d.standardLoot()) {
                noDrops.add(d.id());
                continue;
            }
            String icon = d.entity() == null || d.entity().isBlank()
                    ? "" : d.entity() + "_SPAWN_EGG";
            DropIndex.Mob mob = new DropIndex.Mob(d.id(),
                    d.name() == null || d.name().isBlank() ? d.id() : d.name(),
                    d.level() == null ? "" : d.level(),
                    d.entity() == null ? "" : d.entity(), icon,
                    d.standardLoot(), drops);
            String placeId = d.world() == null || d.world().isBlank()
                    ? "discovered" : d.world();
            pending.computeIfAbsent(placeId, k -> new ArrayList<>()).add(mob);
            pendingWorld.putIfAbsent(placeId, placeId);
            knownMobs.add(d.id());
            addedMobs.add(d.id());
        }
        for (Map.Entry<String, List<DropIndex.Mob>> e : pending.entrySet()) {
            DropIndex.Place existing = places.get(e.getKey());
            if (existing != null) {
                List<DropIndex.Mob> mobs = new ArrayList<>(existing.mobs());
                mobs.addAll(e.getValue());
                places.put(existing.id(), new DropIndex.Place(existing.id(),
                        existing.name(), existing.kind(), existing.icon(),
                        existing.parent(), mobs));
            } else {
                places.put(e.getKey(), new DropIndex.Place(e.getKey(),
                        e.getKey(), "zone", "", "", e.getValue()));
                addedPlaces.add(e.getKey());
            }
        }
        DropIndex merged = DropIndex.fromPlaces(
                new ArrayList<>(places.values()));
        return new Report(merged, addedMobs, addedPlaces, already,
                disabled, noDrops);
    }
}
