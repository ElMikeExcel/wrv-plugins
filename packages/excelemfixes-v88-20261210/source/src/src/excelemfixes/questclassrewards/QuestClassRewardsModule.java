package excelemfixes.questclassrewards;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Logger;

/**
 * Module quest-class-rewards: EliteMobs pays every quest's
 * authored weapon rewards identically to every class, and its
 * reward format has no class branching at all (desk census,
 * Dec 6, 2026: of 56 guaranteed quest weapon rewards, 34 are
 * melee, 13 ranged, 7 trident and only 2 — both in the level-8
 * Adventurer's Guild starter bundle — are caster weapons; no
 * quest outside that bundle ever rewards a wand or staff).
 * Class loot exists only on boss kills. This module closes
 * the gap at turn-in: when a completed quest's weapon reward
 * does not match the completer's class weapon families, the
 * paid weapon is exchanged for a class equivalent of the same
 * level (EliteMobs' own class-loot generation preferred,
 * authored equivalents as fallback), exactly once per
 * (player, quest, reward), with armor, shields, currency and
 * books untouched. The module idles when EliteMobs is absent.
 */
public final class QuestClassRewardsModule implements FixModule {

    private JavaPlugin plugin;
    private QuestClassRewardsListener listener;
    private RewardChoiceMenu choiceMenu;
    private PendingChoiceStore choiceStore;

    @Override
    public String id() {
        return "quest-class-rewards";
    }

    @Override
    public String displayName() {
        return "Quest Class Rewards";
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.plugin = ctx.plugin();
        Logger logger = ctx.logger();
        if (Bukkit.getPluginManager().getPlugin("EliteMobs") == null) {
            logger.info("Quest Class Rewards: EliteMobs not present — module idles.");
            return;
        }
        try {
            File dataDir = new File(plugin.getDataFolder(), "quest-class-rewards");
            SwapLedger ledger = new SwapLedger(new File(dataDir, "swap-ledger.txt").toPath());
            org.bukkit.configuration.ConfigurationSection cfg = ctx.moduleConfig();
            boolean choiceEnabled = cfg == null || cfg.getBoolean("choice-enabled", true);
            String choiceMode = cfg == null ? "mismatch" : cfg.getString("choice-mode", "mismatch");
            PendingChoiceStore choiceStore = new PendingChoiceStore(
                    new File(dataDir, "pending-choices.txt").toPath());
            ChoicePrefs choicePrefs = new ChoicePrefs(
                    new File(dataDir, "choice-prefs.txt").toPath());
            this.listener = new QuestClassRewardsListener(plugin, ledger, choiceStore,
                    choicePrefs, choiceEnabled, choiceMode, logger);
            Bukkit.getPluginManager().registerEvents(listener, plugin);
            if (choiceEnabled) {
                this.choiceStore = choiceStore;
                this.choiceMenu = new RewardChoiceMenu(plugin, choiceStore, choicePrefs, logger);
                Bukkit.getPluginManager().registerEvents(choiceMenu, plugin);
                ctx.registerCommand("rewardchoice", java.util.List.of(),
                        "/rewardchoice", choiceMenu);
            }
            logger.info("Quest Class Rewards ready — " + ledger.size()
                    + " past swap(s) on record, " + choiceStore.pendingCount()
                    + " pending choice(s), choice-enabled=" + choiceEnabled
                    + ", choice-mode=" + choiceMode + ".");
        } catch (Throwable t) {
            logger.severe("Quest Class Rewards FAILED to enable: " + t);
            this.listener = null;
        }
    }

    @Override
    public void onDisable() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        if (choiceMenu != null) {
            HandlerList.unregisterAll(choiceMenu);
            choiceMenu = null;
        }
        choiceStore = null;
    }

    /** v87 (Rewards Inbox): the pending weapon picks, or null when
     *  picks are off or the module idles. Read-only use. */
    public PendingChoiceStore choiceStore() {
        return choiceStore;
    }

    /** v87 (Rewards Inbox): the existing /rewardchoice pick screen,
     *  or null when picks are off or the module idles. */
    public RewardChoiceMenu choiceMenu() {
        return choiceMenu;
    }
}
