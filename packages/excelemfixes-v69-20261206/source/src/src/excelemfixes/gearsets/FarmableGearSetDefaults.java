package excelemfixes.gearsets;

import excelemfixes.gearsets.GearSetDef.ProcKind;

import java.util.List;

/**
 * The FARMABLE set registry (Mike's program, Dec 3, 2026):
 * the armour families the ladder packs' bosses already drop,
 * registered as sets in this module. GENERATED from the
 * verified pack census (farmable-sets-build-20261203/
 * farmable-census.json - 188 item files re-read from the raw
 * pack YAML); regenerate with gen_farmable.py, do not
 * hand-edit piece names or files here.
 *
 * GAP-5 (Dec 4, 2026): the 4 Catacombs (M-03) class-loot sets
 * (Crypt/Rattler tank+dps) join the registry - the GAP-5 census
 * found them fully wired in the live pack (both bosses'
 * uniqueLootLists, chance 1.0), so they carry no grant defs.
 *
 * Every def ships ENABLED with farmable=true; whether a set
 * is ACTIVE is the auto-register verdict on its pack (see
 * PackBindings) - definitions register themselves when
 * their pack releases at its ladder gate. Pieces come only
 * from drops, the unwired-slot grants, and the Vault: no
 * milestone grants, no retroactive sweep.
 *
 * Bonus law: BRIEF SS7 - one themed axis at the +5% line at
 * most, types 1-2 only. Regalia / Gift / Wrath / Cursed
 * bonuses are SPEC-designed (farmable sets SPEC, Dec 3,
 * 2026); the survey packs' bonuses follow the same table's
 * patterns at the same magnitude (the SPEC deferred their
 * design to release passes - the build brief ships them
 * now; flagged in the build record).
 */
public final class FarmableGearSetDefaults {

    private FarmableGearSetDefaults() {}

    public static List<GearSetDef> all() {
        return List.of(
                new GearSetDef("sewers-drowned-king", "Drowned King's (The Sewers)", true,
                        List.of("Drowned King's Crown", "Drowned King's Chestplate", "Drowned King's Leggings", "Drowned King's Boots"),
                        0.0, 0.0, ProcKind.DAMAGE_MARK, 0.05, 100, 200,
                        "Full set: your strikes mark targets, and marked targets take extra damage.",
                        true, "Drowned King", List.of("sewer_drowned_kings_crown_normal.yml", "sewer_drowned_kings_chestplate_normal.yml", "sewer_drowned_kings_leggings_normal.yml", "sewer_drowned_kings_boots_normal.yml")),
                new GearSetDef("sewers-sewer-spelunker", "Sewer Spelunker's (The Sewers)", true,
                        List.of("Sewer Spelunker's Helmet", "Sewer Spelunker's Chestplate", "Sewer Spelunker's Leggings", "Sewer Spelunker's Boots"),
                        0.0, 0.0, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: spelunker's pace - bursts of speed as you strike.",
                        true, "", List.of("sewer_spelunkers_helmet_normal.yml", "sewer_spelunkers_chestplate_normal.yml", "sewer_spelunkers_leggings_normal.yml", "sewer_spelunkers_boots_normal.yml")),
                new GearSetDef("invasion-quality-tinfoil", "Quality Tinfoil (The Invasion)", true,
                        List.of("Quality Tinfoil Hat", "Quality Tinfoil Chestpiece", "Quality Tinfoil Pants", "Low Grade Tinfoil Shoes"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: your hits land harder.",
                        true, "Green Man", List.of("invasion_quality_tinfoil_hat.yml", "invasion_quality_tinfoil_chestplate.yml", "invasion_quality_tinfoil_leggings.yml", "invasion_quality_tinfoil_boots.yml")),
                new GearSetDef("steamworks-clkwrx702", "CLK-WRx702 (Steamworks)", true,
                        List.of("Reinforced Netherite Plate", "Reinforced Netherite Plate", "Netherite Plate Pipes", "Melted Flamethrowers"),
                        0.03, 0.03, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: reinforced plating - your hits land harder and hits on you land softer.",
                        true, "CLK-WRx702", List.of("the_steamworks_boss_drop_helmet_dps_normal.yml", "the_steamworks_boss_drop_chestplate_tank_normal.yml", "the_steamworks_boss_drop_leggings_tank_normal.yml", "the_steamworks_boss_drop_boots_dps_normal.yml")),
                new GearSetDef("knights-castle-charlemagnes-regalia", "Charlemagne's Regalia (Knight's Castle)", true,
                        List.of("Fine Helmet", "Ordained Armor", "Damaged Leggings", "Knight's Striders"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "The court's blessing - your blows carry the weight of the crown.",
                        true, "Charlemagne", List.of("charlemagne_boss_drop_helmet.yml", "charlemagne_boss_drop_chestplate.yml", "charlemagne_boss_drop_leggings.yml", "charlemagne_boss_drop_boots.yml")),
                new GearSetDef("bone-monastery-himiko-gift", "Himiko's Gift (Bone Monastery)", true,
                        List.of("Skulltector", "Himikos Gift", "Charred Leggings", "Hardened Steel Boots"),
                        0.0, 0.0, ProcKind.HEAL_ECHO, 1.0, 0, 200,
                        "The Saint's mercy - your prayers answer themselves.",
                        true, "Bone Saint Himiko", List.of("himiko_boss_drop_helmet_tank_normal.yml", "himiko_boss_drop_chestplate_tank_normal.yml", "himiko_boss_drop_leggings_tank_normal.yml", "himiko_boss_drop_boots_tank_normal.yml")),
                new GearSetDef("bone-monastery-himiko-wrath", "Himiko's Wrath (Bone Monastery)", true,
                        List.of("Bunicorn Helm", "Himikos Wrath", "Leghancers", "Warriors Boots"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "The Saint's wrath - grief, sharpened.",
                        true, "Bone Saint Himiko", List.of("himiko_boss_drop_helmet_dps_normal.yml", "himiko_boss_drop_chestplate_dps_normal.yml", "himiko_boss_drop_leggings_dps_normal.yml", "himiko_boss_drop_boots_dps_normal.yml")),
                new GearSetDef("dark-cathedral-cursed", "Cursed (Dark Cathedral)", true,
                        List.of("Cursed Helmet", "Cursed Chestplate", "Cursed Leggings", "Cursed Boots"),
                        0.0, 0.0, ProcKind.DAMAGE_MARK, 0.05, 100, 200,
                        "The deep has marked them - and it does not forget.",
                        true, "Cultist of Cthulhu", List.of("dark_cathedral_boss_drop_helmet_normal.yml", "dark_cathedral_boss_drop_chestplate_normal.yml", "dark_cathedral_boss_drop_leggings_normal.yml", "dark_cathedral_boss_drop_boots_normal.yml")),
                new GearSetDef("under-grove-rotroot", "Rotroot (Under Grove)", true,
                        List.of("Rotroot Helm", "Rotroot Thorn Armor", "Rotroot Leg Weaves", "Rotroot Walkers"),
                        0.0, 0.0, ProcKind.DAMAGE_MARK, 0.05, 100, 220,
                        "Full set: your strikes mark targets, and marked targets take extra damage.",
                        true, "Rotroot Dryad", List.of("the_under_grove_boss_drop_helmet_dps_normal.yml", "the_under_grove_boss_drop_chestplate_tank_normal.yml", "the_under_grove_boss_drop_leggings_dps_normal.yml", "the_under_grove_boss_drop_boots_tank_normal.yml")),
                new GearSetDef("frost-palace-blizzard", "Blizzard (Frost Palace)", true,
                        List.of("Blizzard Antlers", "Blizzard Armor", "Blizzard Walkers", "Blizzard Talons"),
                        0.0, 0.0, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: blizzard swiftness - bursts of speed as you strike.",
                        true, "Frost Queen", List.of("frost_palace_helmet_dps_normal.yml", "frost_palace_chestplate_dps_normal.yml", "frost_palace_leggings_dps_normal.yml", "frost_palace_boots_dps_normal.yml")),
                new GearSetDef("frost-palace-frost", "Frost (Frost Palace)", true,
                        List.of("Frost Helm", "Frost Armor", "Frost Leg Guards", "Frost Devils"),
                        0.0, 0.05, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: the palace's chill turns aside blows - hits on you land softer.",
                        true, "Frost Queen", List.of("frost_palace_helmet_tank_normal.yml", "frost_palace_chestplate_tank_normal.yml", "frost_palace_leggings_tank_normal.yml", "frost_palace_boots_tank_normal.yml")),
                new GearSetDef("dark-spire-arzags-war", "Arzag's War (Dark Spire)", true,
                        List.of("Arzag's War Helmet", "Arzag's War Chestplate", "Arzag's War Leggings", "Arzag's War Boots"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: your hits land harder.",
                        true, "Arzag the Beast", List.of("darkspire_arzags_helmet.yml", "darkspire_arzags_chestplate.yml", "darkspire_arzags_leggings.yml", "darkspire_arzags_boots.yml")),
                new GearSetDef("pirate-ship-tier35-pirate", "Pirate (Pirate Ship)", true,
                        List.of("Pirate eyepatch", "Pirate straps", "Pirate greaves", "Pirate boots"),
                        0.0, 0.0, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: a pirate's pace - bursts of speed as you strike.",
                        true, "Captain Blackbeard", List.of("pirate_ship_tier_35_helmet_normal.yml", "pirate_ship_tier_35_chestplate_normal.yml", "pirate_ship_tier_35_leggings_normal.yml", "pirate_ship_tier_35_boots_normal.yml")),
                new GearSetDef("airship-captain-davey", "Captain Davey's (Airship)", true,
                        List.of("Captain Davey's Skull-helm", "Captain Davey's Chestplate", "Captain Davey's Leggings", "Captain Davey's Hoppers"),
                        0.0, 0.0, ProcKind.DAMAGE_MARK, 0.05, 100, 220,
                        "Full set: your strikes mark targets, and marked targets take extra damage.",
                        true, "Captain Davey", List.of("em_the_airship_davey_drop_helmet.yml", "em_the_airship_davey_drop_chestplate.yml", "em_the_airship_davey_drop_leggings.yml", "em_the_airship_davey_drop_boots.yml")),
                new GearSetDef("craftenmines-lab-tank", "Craftenmine Tank (Craftenmine's Laboratory)", true,
                        List.of("Tempered Pumpkin", "Force Feeder", "Pantalooneys", "Blood Boots"),
                        0.0, 0.0, ProcKind.HEAL_ECHO, 1.0, 0, 220,
                        "Full set: your strikes echo with healing.",
                        true, "Dr. Craftenmine", List.of("craftenmine_drop_helmet_tank_normal.yml", "craftenmine_drop_chestplate_tank_normal.yml", "craftenmine_drop_leggings_tank_normal.yml", "craftenmine_drop_boots_tank_normal.yml")),
                new GearSetDef("craftenmines-lab-dps", "Craftenmine DPS (Craftenmine's Laboratory)", true,
                        List.of("Enlarged Skull", "Lucky Skin", "Smack Slacks", "Murder Crocs"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: your hits land harder.",
                        true, "Dr. Craftenmine", List.of("craftenmine_drop_helmet_dps_normal.yml", "craftenmine_drop_chestplate_dps_normal.yml", "craftenmine_drop_leggings_dps_normal.yml", "craftenmine_drop_boots_dps_normal.yml")),
                new GearSetDef("vampire-manor-fanged", "Fanged (Vampire Manor)", true,
                        List.of("Fanged Helm", "Fanged Plate", "Fanged Leggings", "Fanged Boots"),
                        0.0, 0.0, ProcKind.DAMAGE_MARK, 0.05, 100, 200,
                        "Full set: your strikes mark targets, and marked targets take extra damage.",
                        true, "Vampire King", List.of("vampire_manor_drop_boss_helmet_normal.yml", "vampire_manor_drop_boss_chestplate_normal.yml", "vampire_manor_drop_boss_leggings_normal.yml", "vampire_manor_drop_boss_boots_normal.yml")),
                new GearSetDef("hallosseum-dullahan-tank", "Dullahan's Tank (Hallosseum)", true,
                        List.of("Empty Saddle Crown", "Churchyard Bulwark", "Pallbearer Guards", "Last Watch Greaves"),
                        0.0, 0.05, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: the Dullahan's guard - hits on you land softer.",
                        true, "Dullahan", List.of("cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml", "cl_hallosseum_dullahan_tank_chestplates_20442f51.yml", "cl_hallosseum_dullahan_tank_leggings_0fa73f31.yml", "cl_hallosseum_dullahan_tank_boots_6dc00438.yml"), List.of("cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml", "cl_hallosseum_dullahan_tank_chestplates_20442f51.yml", "cl_hallosseum_dullahan_tank_leggings_0fa73f31.yml", "cl_hallosseum_dullahan_tank_boots_6dc00438.yml")),
                new GearSetDef("hallosseum-dullahan-dps", "Dullahan's DPS (Hallosseum)", true,
                        List.of("Riderless Visor", "Wakecoat", "Gravebound Strides", "Midnight Spurs"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: your hits land harder.",
                        true, "Dullahan", List.of("cl_hallosseum_dullahan_dps_helmets_5cb5315c.yml", "cl_hallosseum_dullahan_dps_chestplates_c68ddcbe.yml", "cl_hallosseum_dullahan_dps_leggings_f96e9301.yml", "cl_hallosseum_dullahan_dps_boots_a2312025.yml"), List.of("cl_hallosseum_dullahan_dps_helmets_5cb5315c.yml", "cl_hallosseum_dullahan_dps_chestplates_c68ddcbe.yml", "cl_hallosseum_dullahan_dps_leggings_f96e9301.yml", "cl_hallosseum_dullahan_dps_boots_a2312025.yml")),
                new GearSetDef("beasts-sanctuary-beast-tank", "The Beast's Tank (Beasts Sanctuary)", true,
                        List.of("Watchkeeper Crown", "Altarward Harness", "Vigilant Kneeguards", "Threshold Sentinels"),
                        0.0, 0.0, ProcKind.HEAL_ECHO, 1.0, 0, 220,
                        "Full set: your strikes echo with healing.",
                        true, "The Beast", List.of("cl_the_beasts_sanctuary_beast_tank_helmets_23c0e2ec.yml", "cl_the_beasts_sanctuary_beast_tank_chestplates_0dbdc5e6.yml", "cl_the_beasts_sanctuary_beast_tank_leggings_e54ec10a.yml", "cl_the_beasts_sanctuary_beast_tank_boots_d2cca273.yml"), List.of("cl_the_beasts_sanctuary_beast_tank_helmets_23c0e2ec.yml", "cl_the_beasts_sanctuary_beast_tank_chestplates_0dbdc5e6.yml", "cl_the_beasts_sanctuary_beast_tank_leggings_e54ec10a.yml", "cl_the_beasts_sanctuary_beast_tank_boots_d2cca273.yml")),
                new GearSetDef("beasts-sanctuary-beast-dps", "The Beast's DPS (Beasts Sanctuary)", true,
                        List.of("Last Witness", "Profaned Vestment", "Ashen Ascent", "Sanctuary Treads"),
                        0.0, 0.0, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: a beast's pace - bursts of speed as you strike.",
                        true, "The Beast", List.of("cl_the_beasts_sanctuary_beast_dps_helmets_f05f63ae.yml", "cl_the_beasts_sanctuary_beast_dps_chestplates_53f398a0.yml", "cl_the_beasts_sanctuary_beast_dps_leggings_511efa30.yml", "cl_the_beasts_sanctuary_beast_dps_boots_295992ef.yml"), List.of("cl_the_beasts_sanctuary_beast_dps_helmets_f05f63ae.yml", "cl_the_beasts_sanctuary_beast_dps_chestplates_53f398a0.yml", "cl_the_beasts_sanctuary_beast_dps_leggings_511efa30.yml", "cl_the_beasts_sanctuary_beast_dps_boots_295992ef.yml")),
                new GearSetDef("catacombs-crypt-tank", "Crypt Tank (The Catacombs)", true,
                        List.of("Vaultwarden Helm", "Sarcophagus Plate", "Crypt Door Greaves", "Sepulcher Watch"),
                        0.0, 0.05, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: the crypt's guard - hits on you land softer.",
                        true, "The Forgotten", List.of("cl_the_catacombs_crypt_tank_helmets_d86ea6d9.yml", "cl_the_catacombs_crypt_tank_chestplates_c0e73d5c.yml", "cl_the_catacombs_crypt_tank_leggings_31659a8d.yml", "cl_the_catacombs_crypt_tank_boots_e1ab4fd1.yml"), List.of("cl_the_catacombs_crypt_tank_helmets_d86ea6d9.yml", "cl_the_catacombs_crypt_tank_chestplates_c0e73d5c.yml", "cl_the_catacombs_crypt_tank_leggings_31659a8d.yml", "cl_the_catacombs_crypt_tank_boots_e1ab4fd1.yml")),
                new GearSetDef("catacombs-crypt-dps", "Crypt DPS (The Catacombs)", true,
                        List.of("Crypt Scout's Crown", "Bonewalker's Vest", "Gravepath Striders", "Ossuary Steps"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: your hits land harder.",
                        true, "The Forgotten", List.of("cl_the_catacombs_crypt_dps_helmets_15bb9488.yml", "cl_the_catacombs_crypt_dps_chestplates_4063f148.yml", "cl_the_catacombs_crypt_dps_leggings_3764d1bc.yml", "cl_the_catacombs_crypt_dps_boots_ab7bfcf1.yml"), List.of("cl_the_catacombs_crypt_dps_helmets_15bb9488.yml", "cl_the_catacombs_crypt_dps_chestplates_4063f148.yml", "cl_the_catacombs_crypt_dps_leggings_3764d1bc.yml", "cl_the_catacombs_crypt_dps_boots_ab7bfcf1.yml")),
                new GearSetDef("catacombs-rattler-tank", "Rattler Tank (The Catacombs)", true,
                        List.of("Calcium Crown", "Breastbone Barricade", "Unbroken Knees", "Ankle Anchors"),
                        0.0, 0.05, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: the Rattler's guard - hits on you land softer.",
                        true, "The Rattler", List.of("cl_the_catacombs_rattler_tank_helmets_18c89b2d.yml", "cl_the_catacombs_rattler_tank_chestplates_241df4cc.yml", "cl_the_catacombs_rattler_tank_leggings_795462df.yml", "cl_the_catacombs_rattler_tank_boots_93e46e80.yml"), List.of("cl_the_catacombs_rattler_tank_helmets_18c89b2d.yml", "cl_the_catacombs_rattler_tank_chestplates_241df4cc.yml", "cl_the_catacombs_rattler_tank_leggings_795462df.yml", "cl_the_catacombs_rattler_tank_boots_93e46e80.yml")),
                new GearSetDef("catacombs-rattler-dps", "Rattler DPS (The Catacombs)", true,
                        List.of("Skull Rattler", "Ribcage Racket", "Kneebone Chorus", "Heel Clicker"),
                        0.05, 0.0, ProcKind.NONE, 0.0, 0, 200,
                        "Full set: your hits land harder.",
                        true, "The Rattler", List.of("cl_the_catacombs_rattler_dps_helmets_3ef0cdb8.yml", "cl_the_catacombs_rattler_dps_chestplates_1a1d54c0.yml", "cl_the_catacombs_rattler_dps_leggings_f0082199.yml", "cl_the_catacombs_rattler_dps_boots_3f2d89e5.yml"), List.of("cl_the_catacombs_rattler_dps_helmets_3ef0cdb8.yml", "cl_the_catacombs_rattler_dps_chestplates_1a1d54c0.yml", "cl_the_catacombs_rattler_dps_leggings_f0082199.yml", "cl_the_catacombs_rattler_dps_boots_3f2d89e5.yml"))
        );
    }
}
