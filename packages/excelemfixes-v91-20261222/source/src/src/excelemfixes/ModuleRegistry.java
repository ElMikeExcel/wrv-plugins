package excelemfixes;

import excelemfixes.enderman.EndermanResistanceModule;
import excelemfixes.dropguide.DropGuideModule;
import excelemfixes.foodheal.FoodHealModule;
import excelemfixes.jobsdummy.JobsDummyGateModule;
import excelemfixes.leash.LeashModule;
import excelemfixes.fallreturn.FallReturnModule;
import excelemfixes.seal.SealRestoreModule;
import excelemfixes.questdest.QuestDestinationModule;
import excelemfixes.tracker.TrackerModule;
import excelemfixes.fieldmedic.FieldMedicModule;
import excelemfixes.meleepremium.MeleePremiumModule;
import excelemfixes.meleemitigation.MeleeMitigationModule;
import excelemfixes.skillnudge.SkillNudgeModule;
import excelemfixes.respawngrace.RespawnGraceModule;
import excelemfixes.mount.SummonMountModule;
import excelemfixes.mcmmo.McMMOXpConnectorModule;
import excelemfixes.questbeacon.QuestBeaconModule;
import excelemfixes.questglow.QuestGlowModule;
import excelemfixes.clarity.ClarityMenusModule;
import excelemfixes.skillsmenu.SkillsMenuModule;
import excelemfixes.foodstack.FoodStackNormalizeModule;
import excelemfixes.questchain.QuestChainClarityModule;
import excelemfixes.casterxp.CasterXpModule;
import excelemfixes.questxp.QuestXpModule;
import excelemfixes.questclassrewards.QuestClassRewardsModule;
import excelemfixes.witherskulls.WitherSkullsModule;
import excelemfixes.partydrops.PartyDropsModule;
import excelemfixes.exceldrops.ExcelDropsFixModule;
import excelemfixes.bedrockabilities.BedrockAbilitiesModule;
import excelemfixes.sigilregistry.SigilRegistryModule;
import excelemfixes.timedevents.TimedEventGuideModule;
import excelemfixes.gearsets.GearSetsModule;
import excelemfixes.arenacheckpoints.ArenaCheckpointsModule;
import excelemfixes.expansions.ExpansionsModule;
import excelemfixes.eliteladder.EliteLadderModule;
import excelemfixes.shareddungeonloot.SharedDungeonLootModule;
import excelemfixes.rewardguard.RewardGuardModule;
import excelemfixes.seallog.SealLogModule;
import excelemfixes.sealalerts.SealAlertsModule;
import excelemfixes.guildgate.GuildGateModule;
import excelemfixes.rewardsinbox.RewardsInboxModule;
import excelemfixes.classlootwatch.ClassLootCreditWatchModule;
import excelemfixes.dragondebug.DragonVanishDebugModule;
import excelemfixes.thornswatch.ThornsHitWatchModule;

import java.util.List;

/**
 * THE module list. Adding a fix to ExcelEMFixes = write its
 * package, implement FixModule, and add one line here. The core
 * enables each listed module whose config toggle
 * (modules.<id>.enabled) is on; everything else about a module
 * lives inside its own package.
 */
public final class ModuleRegistry {

    private ModuleRegistry() {}

    public static List<FixModule> all() {
        return List.of(
                new QuestDestinationModule(),
                new DropGuideModule(),
                new TrackerModule(),
                new FoodHealModule(),
                new LeashModule(),
                new FallReturnModule(),
                new SealRestoreModule(),
                new JobsDummyGateModule(),
                new EndermanResistanceModule(),
                new FieldMedicModule(),
                new MeleePremiumModule(),
                new MeleeMitigationModule(),
                new GearSetsModule(),
                new SkillNudgeModule(),
                new RespawnGraceModule(),
                new SummonMountModule(),
                new McMMOXpConnectorModule(),
                new QuestBeaconModule(),
                new QuestGlowModule(),
                new ClarityMenusModule(),
                new FoodStackNormalizeModule(),
                new SkillsMenuModule(),
                new QuestChainClarityModule(),
                new CasterXpModule(),
                new QuestXpModule(),
                new QuestClassRewardsModule(),
                new WitherSkullsModule(),
                new PartyDropsModule(),
                new ExcelDropsFixModule(),
                new SigilRegistryModule(),
                new BedrockAbilitiesModule(),
                new TimedEventGuideModule(),
                new ArenaCheckpointsModule(),
                new ExpansionsModule(),
                new EliteLadderModule(),
                new SharedDungeonLootModule(),
                new RewardGuardModule(),
                new SealLogModule(),
                new SealAlertsModule(),
                new GuildGateModule(),
                new RewardsInboxModule(),
                new ClassLootCreditWatchModule(),
                new DragonVanishDebugModule(),
                new ThornsHitWatchModule()
        );
    }
}
