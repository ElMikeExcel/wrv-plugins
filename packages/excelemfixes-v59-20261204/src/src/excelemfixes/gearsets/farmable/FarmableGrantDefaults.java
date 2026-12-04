package excelemfixes.gearsets.farmable;

import java.util.List;

/**
 * The shipped unwired-slot grant registry (Mike's Decision
 * 1, Dec 3, 2026). GENERATED from the verified census by
 * gen_farmable.py - wired/grant slot splits are the census's
 * boss-file wiring verdicts:
 * - Bone Monastery (both lines): chestplates + leggings drop
 *   at 5%; helmets + boots are referenced by nothing.
 * - Frost Palace: Blizzard helmet and both Frost helmet +
 *   chestplate never drop; the rest is wired at 10%.
 * - Craftenmine's Lab (both lines): only the chestplates
 *   are wired (10%); helmets, leggings, boots never drop.
 * - Steamworks: chest/legs/boots drop on hard/mythic; the
 *   helmet is referenced by zero boss files at any
 *   difficulty (the SPEC understated this as normal-only -
 *   census-corrected, flagged in the build record).
 * Item files are the NORMAL difficulty variants.
 */
public final class FarmableGrantDefaults {

    private FarmableGrantDefaults() {}

    public static List<FarmableGrantDef> all() {
        return List.of(
                new FarmableGrantDef("bone-monastery-himiko-gift", true,
                        List.of(1, 2), List.of(0, 3),
                        List.of("himiko_boss_drop_helmet_tank_normal.yml", "himiko_boss_drop_chestplate_tank_normal.yml", "himiko_boss_drop_leggings_tank_normal.yml", "himiko_boss_drop_boots_tank_normal.yml")),
                new FarmableGrantDef("bone-monastery-himiko-wrath", true,
                        List.of(1, 2), List.of(0, 3),
                        List.of("himiko_boss_drop_helmet_dps_normal.yml", "himiko_boss_drop_chestplate_dps_normal.yml", "himiko_boss_drop_leggings_dps_normal.yml", "himiko_boss_drop_boots_dps_normal.yml")),
                new FarmableGrantDef("frost-palace-blizzard", true,
                        List.of(1, 2, 3), List.of(0),
                        List.of("frost_palace_helmet_dps_normal.yml", "frost_palace_chestplate_dps_normal.yml", "frost_palace_leggings_dps_normal.yml", "frost_palace_boots_dps_normal.yml")),
                new FarmableGrantDef("frost-palace-frost", true,
                        List.of(2, 3), List.of(0, 1),
                        List.of("frost_palace_helmet_tank_normal.yml", "frost_palace_chestplate_tank_normal.yml", "frost_palace_leggings_tank_normal.yml", "frost_palace_boots_tank_normal.yml")),
                new FarmableGrantDef("craftenmines-lab-tank", true,
                        List.of(1), List.of(0, 2, 3),
                        List.of("craftenmine_drop_helmet_tank_normal.yml", "craftenmine_drop_chestplate_tank_normal.yml", "craftenmine_drop_leggings_tank_normal.yml", "craftenmine_drop_boots_tank_normal.yml")),
                new FarmableGrantDef("craftenmines-lab-dps", true,
                        List.of(1), List.of(0, 2, 3),
                        List.of("craftenmine_drop_helmet_dps_normal.yml", "craftenmine_drop_chestplate_dps_normal.yml", "craftenmine_drop_leggings_dps_normal.yml", "craftenmine_drop_boots_dps_normal.yml")),
                new FarmableGrantDef("steamworks-clkwrx702", true,
                        List.of(1, 2, 3), List.of(0),
                        List.of("the_steamworks_boss_drop_helmet_dps_normal.yml", "the_steamworks_boss_drop_chestplate_tank_normal.yml", "the_steamworks_boss_drop_leggings_tank_normal.yml", "the_steamworks_boss_drop_boots_dps_normal.yml"))
        );
    }
}
