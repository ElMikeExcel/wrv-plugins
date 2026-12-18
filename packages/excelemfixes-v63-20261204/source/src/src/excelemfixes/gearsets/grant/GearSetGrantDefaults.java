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
 * Milestone rework (Dec 1, 2026): each def also carries the
 * line's FULL ordered quest list for milestone spacing -
 * Primis main = the 31 files primis_main_quest_.yml + _1.._30
 * (thresholds 8/16/24/31 for 4 pieces); Goblin Kingdom = its
 * 12 chain files incl. branch variants (thresholds 3/6/9/12;
 * branch paths are covered by MilestonePolicy's milestone-
 * quest clause). Trickster's line is its 4 main quests, so its
 * list equals its triggers.
 * - Trickster's pieces are the Yggdrasil main quests 1-4 rewards
 *   (helmet/boots/leggings/chestplate at chance 1.0). Its grant
 *   stays OFF (the pack pays the pieces itself); registration is
 *   automatic since v46 - the def rides along and the set
 *   activates when the Yggdrasil pack goes live.
 *
 * AUTO-REGISTER (v46, Dec 1, 2026): Eternity (Story Mode) and
 * the five Oasis sets are native-pay lines - their packs pay
 * every piece at chance 1.0 (SS6.3: "nothing changes in the
 * packs") - so they carry NO grant defs here: this registry is
 * the grant service's, and a grant-off def would be dead data.
 * Their auto-registration is the bonus engine's: PackBindings
 * binds all nine sets, and GearSetsModule activates each from
 * its pack's live state. The grant lines below (the only lines
 * whose spacing can ever be computed) get their milestone
 * spacing from the LOADED quest count via PackState.loadedLine.
 * (An earlier draft of this note claimed Eternity/Oasis line
 * defs had been added here; they had not - corrected in the
 * v46 carrier completion, Dec 1, 2026.)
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
                        true,
                        List.of(
                                "primis_main_quest_.yml", "primis_main_quest_1.yml",
                                "primis_main_quest_2.yml", "primis_main_quest_3.yml",
                                "primis_main_quest_4.yml", "primis_main_quest_5.yml",
                                "primis_main_quest_6.yml", "primis_main_quest_7.yml",
                                "primis_main_quest_8.yml", "primis_main_quest_9.yml",
                                "primis_main_quest_10.yml", "primis_main_quest_11.yml",
                                "primis_main_quest_12.yml", "primis_main_quest_13.yml",
                                "primis_main_quest_14.yml", "primis_main_quest_15.yml",
                                "primis_main_quest_16.yml", "primis_main_quest_17.yml",
                                "primis_main_quest_18.yml", "primis_main_quest_19.yml",
                                "primis_main_quest_20.yml", "primis_main_quest_21.yml",
                                "primis_main_quest_22.yml", "primis_main_quest_23.yml",
                                "primis_main_quest_24.yml", "primis_main_quest_25.yml",
                                "primis_main_quest_26.yml", "primis_main_quest_27.yml",
                                "primis_main_quest_28.yml", "primis_main_quest_29.yml",
                                "primis_main_quest_30.yml")),
                new GearSetGrantDef("kingdom-miners", "goblin-kingdom-main", true, TriggerMode.ANY,
                        List.of("GoblinKingdom_quest7a.yml", "GoblinKingdom_quest7b.yml",
                                "GoblinKingdom_quest7c.yml"),
                        List.of("GK_loot_C_dps_helmets.yml", "GK_loot_C_dps_chestplates.yml",
                                "GK_loot_C_dps_leggings.yml", "GK_loot_C_tank_boots.yml"),
                        false,
                        List.of(
                                "GoblinKingdom_quest1.yml", "GoblinKingdom_quest2.yml",
                                "GoblinKingdom_quest3.yml", "GoblinKingdom_quest3b.yml",
                                "GoblinKingdom_quest4.yml", "GoblinKingdom_quest4b.yml",
                                "GoblinKingdom_quest5.yml", "GoblinKingdom_quest6a.yml",
                                "GoblinKingdom_quest6b.yml", "GoblinKingdom_quest7a.yml",
                                "GoblinKingdom_quest7b.yml", "GoblinKingdom_quest7c.yml")),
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
