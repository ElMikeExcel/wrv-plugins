import excelemfixes.dropguide.DropIndex;
import excelemfixes.dropguide.DropRegeneration;
import excelemfixes.shared.EmDiscoveryScan;
import excelemfixes.tracker.TrackerCatalog;
import excelemfixes.tracker.TrackerRegeneration;

import java.io.StringReader;
import java.util.List;

/**
 * v67 runtime regeneration (DropRegeneration +
 * TrackerRegeneration): a new pack's mobs/quests/bosses
 * merge into the loaded index/catalog, hand data wins,
 * disabled/dev entries never register, generated entries
 * are all reported for logging.
 */
public final class IndexRegenerationTest {

    public static void run() {
        System.out.println("IndexRegenerationTest");
        dropRegen();
        trackerRegen();
        dungeonDerivation();
        scanHelpers();
    }

    private static void dropRegen() {
        DropIndex base = DropIndex.load(new StringReader("""
                places:
                - id: em_old_world
                  name: Old Place
                  kind: dungeon
                  icon: STONE_BRICKS
                  mobs:
                  - id: old_boss
                    name: Old Boss
                    level: '5'
                    entity: ZOMBIE
                    icon: ZOMBIE_SPAWN_EGG
                    standardLoot: true
                    drops:
                    - name: Hand Sword
                      material: IRON_SWORD
                      kind: unique
                """));
        DropRegeneration.Report r = DropRegeneration.regenerate(base, List.of(
                // already present: hand data must win untouched
                new DropRegeneration.DiscoveredMob("old_boss", "Changed", "9",
                        "SKELETON", "em_old_world", true, false, false, "",
                        false, List.of()),
                // new mob in an existing place (by spawn world id)
                new DropRegeneration.DiscoveredMob("new_boss", "New Boss", "12",
                        "SKELETON", "em_old_world", true, true, false, "",
                        false, List.of(new DropIndex.Drop("New Bow", "BOW",
                                "unique", List.of(), List.of(), "", ""))),
                // new mob in a new world: creates a place; classLoot
                // with no unique items yields the generic entry
                new DropRegeneration.DiscoveredMob("fresh_boss", "Fresh", "20",
                        "ZOMBIE", "em_new_world", true, false, true, "BOSS",
                        true, List.of()),
                // disabled: skipped
                new DropRegeneration.DiscoveredMob("off_boss", "Off", "1",
                        "ZOMBIE", "em_new_world", false, true, false, "",
                        false, List.of()),
                // no drops, no standard loot: skipped like the generator
                new DropRegeneration.DiscoveredMob("empty_boss", "Empty", "1",
                        "ZOMBIE", "em_new_world", true, false, false, "",
                        false, List.of())));
        Check.eq(2, r.addedMobs().size(), "regen: 2 mobs added");
        Check.eq(1, r.addedPlaces().size(), "regen: 1 place created");
        Check.eq(1, r.alreadyPresent().size(), "regen: hand mob counted present");
        Check.eq(1, r.skippedDisabled().size(), "regen: disabled skipped");
        Check.eq(1, r.skippedNoDrops().size(), "regen: no-drop mob skipped");
        DropIndex.Place old = r.index().placeById("em_old_world");
        Check.ok(old != null && old.mobs().size() == 2,
                "regen: new mob joined existing place");
        Check.eq("Old Boss", old.mobById("old_boss").name(),
                "regen: hand mob name untouched");
        Check.eq(1, old.mobById("old_boss").drops().size(),
                "regen: hand mob drops untouched");
        Check.eq(1, old.mobById("new_boss").drops().size(),
                "regen: new mob carries its unique drop");
        DropIndex.Place fresh = r.index().placeById("em_new_world");
        Check.ok(fresh != null, "regen: new place exists");
        if (fresh != null) {
            Check.eq(2, fresh.mobById("fresh_boss").drops().size(),
                    "regen: classloot-generic + random entries generated");
            Check.eq("classloot-generic",
                    fresh.mobById("fresh_boss").drops().get(0).kind(),
                    "regen: generic class loot kind");
        }
        // Idempotent: a second pass over the merged index adds nothing.
        DropRegeneration.Report r2 = DropRegeneration.regenerate(r.index(),
                List.of(new DropRegeneration.DiscoveredMob("new_boss", "N",
                        "1", "ZOMBIE", "em_old_world", true, true, false, "",
                        false, List.of())));
        Check.eq(0, r2.addedMobs().size(), "regen: second pass is a no-op");
    }

    private static void trackerRegen() {
        TrackerCatalog base = TrackerCatalog.load(new StringReader("""
                quests:
                - file: primis_main_quest_.yml
                  name: Prologue
                mainChain:
                - primis_main_quest_.yml
                - primis_main_quest_2.yml
                dungeons:
                - id: primis_sewers
                  name: Sewers
                  world: em_id_primis_sewers
                places:
                - id: catacombs
                  name: Catacombs
                  world: em_the_catacombs
                  bosses:
                  - name: Old Boss
                    level: '10'
                    file: catacombs_old.yml
                """));
        TrackerRegeneration.Report r = TrackerRegeneration.regenerate(base,
                List.of(
                        new TrackerRegeneration.DiscoveredQuest(
                                "primis_main_quest_.yml", "Renamed", true),
                        new TrackerRegeneration.DiscoveredQuest(
                                "primis_main_quest_1.yml", "One", true),
                        new TrackerRegeneration.DiscoveredQuest(
                                "new_pack_quest.yml", "New Pack Quest", true),
                        new TrackerRegeneration.DiscoveredQuest(
                                "off_quest.yml", "Off", false),
                        new TrackerRegeneration.DiscoveredQuest(
                                "test_quest.yml", "Test", true)),
                List.of(
                        new TrackerRegeneration.DiscoveredBoss(
                                "catacombs_old.yml", "Old Boss", "10",
                                "em_the_catacombs", true),
                        new TrackerRegeneration.DiscoveredBoss(
                                "catacombs_new.yml", "The Rattler", "15",
                                "em_the_catacombs", true),
                        new TrackerRegeneration.DiscoveredBoss(
                                "fresh_boss.yml", "Fresh", "20",
                                "em_fresh", true)));
        Check.eq(2, r.addedQuests().size(), "tracker regen: 2 quests added");
        Check.eq(3, r.catalog().questTotal(),
                "tracker regen: hand quest kept, total 3");
        Check.eq("Prologue", r.catalog().quest("primis_main_quest_.yml").name(),
                "tracker regen: hand quest name wins");
        Check.eq(List.of("primis_main_quest_.yml", "primis_main_quest_1.yml",
                        "primis_main_quest_2.yml"), r.catalog().mainChain(),
                "tracker regen: chain insert keeps prologue-first numeric order");
        Check.eq(1, r.addedChainFiles().size(),
                "tracker regen: 1 chain file added");
        Check.eq(1, r.catalog().dungeons().size(),
                "tracker regen: dungeons stand untouched");
        Check.eq(2, r.addedBosses().size(), "tracker regen: 2 bosses added");
        Check.eq(1, r.addedPlaces().size(), "tracker regen: 1 place created");
        Check.eq(2, r.catalog().placeById("catacombs").bosses().size(),
                "tracker regen: boss joined place by world");
        Check.ok(r.catalog().placeById("em_fresh") != null,
                "tracker regen: new place keyed by world");
        Check.eq(1, r.skippedDisabled().size(),
                "tracker regen: disabled quest skipped");
        Check.eq(1, r.skippedDevArtifact().size(),
                "tracker regen: test quest excluded");
    }

    private static void dungeonDerivation() {
        TrackerCatalog base = TrackerCatalog.load(new StringReader("""
                quests: []
                mainChain: []
                dungeons:
                - id: primis_sewers
                  name: Hand Sewers
                  world: em_id_primis_sewers
                places: []
                """));
        TrackerRegeneration.DungeonScan scan =
                new TrackerRegeneration.DungeonScan(List.of(
                        // hand-listed id: must win untouched
                        new TrackerRegeneration.DiscoveredPackage(
                                "primis_sewers.yml", "Generated Sewers",
                                "INSTANCED_DUNGEON", "em_id_primis_sewers",
                                "em_id_primis_sewers",
                                List.of("shredder_p1.yml"), true),
                        // new dynamic dungeon, boss assigned by objective
                        new TrackerRegeneration.DiscoveredPackage(
                                "new_lair.yml", "New Lair", "DYNAMIC_DUNGEON",
                                "em_id_new_lair", "",
                                List.of("lair_boss_p2.yml"), true),
                        // non-dungeon package: never a dungeon
                        new TrackerRegeneration.DiscoveredPackage(
                                "hub.yml", "Hub", "ADVENTURE", "em_hub",
                                "", List.of(), true),
                        // disabled dungeon package: skipped
                        new TrackerRegeneration.DiscoveredPackage(
                                "off_lair.yml", "Off", "INSTANCED_DUNGEON",
                                "em_off", "", List.of(), false)),
                        List.of(
                                new TrackerRegeneration.DiscoveredBossGroup(
                                        "shredder_p1.yml", "The Shredder",
                                        List.of("shredder_p1.yml"), "", "",
                                        List.of("em_id_primis_sewers")),
                                new TrackerRegeneration.DiscoveredBossGroup(
                                        "lair_boss_p1.yml", "Lair Lord",
                                        List.of("lair_boss_p1.yml",
                                                "lair_boss_p2.yml"),
                                        "", "", List.of("em_id_new_lair"))));
        TrackerRegeneration.Report r = TrackerRegeneration.regenerate(base,
                List.of(), List.of(), scan);
        Check.eq(1, r.addedDungeons().size(),
                "dungeons: 1 new dungeon derived");
        Check.eq(2, r.catalog().dungeons().size(),
                "dungeons: hand + derived total 2");
        TrackerCatalog.DungeonInfo hand = r.catalog().dungeons().stream()
                .filter(d -> d.id().equals("primis_sewers")).findFirst()
                .orElse(null);
        Check.ok(hand != null && hand.name().equals("Hand Sewers")
                        && hand.bossFiles().isEmpty(),
                "dungeons: hand dungeon wins untouched");
        TrackerCatalog.DungeonInfo lair = r.catalog().dungeons().stream()
                .filter(d -> d.id().equals("new_lair")).findFirst()
                .orElse(null);
        Check.ok(lair != null, "dungeons: derived dungeon exists");
        if (lair != null) {
            Check.eq("em_id_new_lair", lair.world(),
                    "dungeons: derived world from package");
            Check.eq(List.of("Lair Lord"), lair.objectives(),
                    "dungeons: objective resolves via phase group root");
            Check.eq(List.of("lair_boss_p1.yml"), lair.bossFiles(),
                    "dungeons: bossFiles carry group roots only");
        }
        Check.eq(1, r.skippedDisabled().size(),
                "dungeons: disabled package skipped");
        // Idempotent: second pass adds nothing.
        TrackerRegeneration.Report r2 = TrackerRegeneration.regenerate(
                r.catalog(), List.of(), List.of(), scan);
        Check.eq(0, r2.addedDungeons().size(),
                "dungeons: second pass is a no-op");
        Check.eq("primis_sewers", TrackerRegeneration.slug("Primis Sewers!"),
                "dungeons: slug matches generator shape");
    }

    private static void scanHelpers() {
        Check.eq("item.yml", EmDiscoveryScan.lootFilename("item.yml:0.3"),
                "scan: plain loot entry strips chance");
        Check.eq("item.yml", EmDiscoveryScan.lootFilename(
                java.util.Map.of("filename", "item.yml")),
                "scan: map loot entry reads filename");
        Check.eq("The Rattler", EmDiscoveryScan.cleanBossName(
                "$bossLevel &6The Rattler".replace("&6", "")),
                "scan: boss name strips $bossLevel");
    }
}
