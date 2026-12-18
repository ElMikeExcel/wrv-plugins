package excelemfixes.gearsets.grant;

import excelemfixes.gearsets.grant.GearSetGrantDef.TriggerMode;

import java.util.List;

/**
 * The shipped line registry for the grant service. Order is the
 * sweep order: Primis first (BRIEF SS6.3 - the only line with
 * live completions today, so the retroactive sweep gets its
 * first use there), then Goblin Kingdom, then Yggdrasil.
 *
 * Quest files and item files verified Dec 1, 2026 against the
 * extracted pack files in ~/workspace/gearsets-scratch-20261130/:
 * - Pontis Mille pieces are the Primis main line's own rewards:
 *   primis_main_quest_.yml pays the chest, _10 the helmet, _11
 *   the boots, _12 the leggings (all chance 1.0).
 * - Kingdom Miner's pieces are Goblin Kingdom CLASS_LOOT files
 *   (dps helmet/chest/leggings + tank boots, per BRIEF SS3.1's
 *   designation); the chain's terminal quests are 7a/7b/7c
 *   (branch variants, so the trigger is ANY). Note the chain
 *   file GoblinKingdom_quest6b.yml carries the lockout
 *   permission of quest6 - terminal checks use 7a/7b/7c only.
 * - Trickster's pieces are the Yggdrasil main quests 1-4 rewards
 *   (helmet/boots/leggings/chestplate at chance 1.0). Its grant
 *   stays OFF while the set itself ships disabled; the mapping
 *   is verified and ready for the enable pass.
 */
public final class GearSetGrantDefaults {

    private GearSetGrantDefaults() {}

    public static List<GearSetGrantDef> all() {
        return List.of(
                new GearSetGrantDef("pontis-mille", "primis-main", true, TriggerMode.ALL,
                        List.of("primis_main_quest_.yml", "primis_main_quest_10.yml",
                                "primis_main_quest_11.yml", "primis_main_quest_12.yml"),
                        List.of("primis_pontis_mille_reward_helmet.yml", "primis_pontis_mille_reward_chest.yml",
                                "primis_pontis_mille_reward_leggings.yml", "primis_pontis_mille_reward_boots.yml"),
                        true),
                new GearSetGrantDef("kingdom-miners", "goblin-kingdom-main", true, TriggerMode.ANY,
                        List.of("GoblinKingdom_quest7a.yml", "GoblinKingdom_quest7b.yml",
                                "GoblinKingdom_quest7c.yml"),
                        List.of("GK_loot_C_dps_helmets.yml", "GK_loot_C_dps_chestplates.yml",
                                "GK_loot_C_dps_leggings.yml", "GK_loot_C_tank_boots.yml"),
                        false),
                new GearSetGrantDef("tricksters", "yggdrasil-main", false, TriggerMode.ALL,
                        List.of("em_yggdrasil_main_quest_1_village_in_trouble.yml",
                                "em_yggdrasil_main_quest_2_tricks_and_pranks.yml",
                                "em_yggdrasil_main_quest_3_wyrm_slayer.yml",
                                "em_yggdrasil_main_quest_4_loki_the_god_of_mischief.yml"),
                        List.of("em_yggdrasil_main_quest_helmet.yml", "em_yggdrasil_main_quest_chestplate.yml",
                                "em_yggdrasil_main_quest_leggings.yml", "em_yggdrasil_main_quest_boots.yml"),
                        false)
        );
    }
}
