package excelemfixes.rewardsinbox;

import excelemfixes.ExcelEMFixes;
import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import excelemfixes.shared.TextUtil;
import excelemfixes.shared.Views;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * The rewards-inbox module (v87): ONE place a player collects
 * everything saved for them — /rewards. Mike's call Dec 10, 2026:
 * "Build it — one inbox over both boxes", plus "Make sure it's
 * future proof."
 *
 * Before v87 a player had two separate claim spots and no reminder
 * for either: the rewards chest (/rewardschest — gear-set grants,
 * Vault picks, boss rewards; quest weapon picks are announced as
 * saved there too) and the ExcelDrops pending pouch (/exceldrops
 * claim — boss-chest overflow, no screen, no notice), so overflow
 * items could sit unseen forever.
 *
 * Display merge only. Storage stays exactly where it was and every
 * claim goes through the source's existing path: the inbox reads a
 * {@link RewardRegistry} of {@link RewardProvider}s (the list is
 * {@link RewardProviders}) and each provider wraps its source's own
 * claim path. The inbox screen, the login reminder, the arrival
 * notice and the Excel menu count (PlaceholderAPI,
 * %excelrewards_waiting%) all read the registry, so a future
 * source is one provider class plus one line in RewardProviders.
 *
 * Surfaces:
 *  - /rewards opens the inbox (one shared menu definition — Java
 *    chest GUI or Bedrock form through the pack renderer); tap a
 *    reward to claim it, or "Claim everything" behind a confirm step.
 *  - /rewardschest (/bossrewards) and /exceldrops claim open the same
 *    inbox (open-from-old-commands, default on); the rewards chest
 *    itself still opens from inside the inbox.
 *  - Login: a few seconds after join, one line "You have N rewards
 *    waiting — /rewards" when N is above zero; nothing when empty.
 *  - Mid-session: one line when boss loot lands in an online
 *    player's pouch, naming the item and /rewards.
 */
public final class RewardsInboxModule implements FixModule, CommandExecutor, Listener {

    public static final String MODULE_ID = "rewards-inbox";

    private ModuleContext ctx;
    private volatile RewardRegistry registry;
    private boolean loginReminder = true;
    private long reminderDelayTicks = 100L;
    private boolean arrivalNotice = true;
    private boolean openFromOldCommands = true;
    private Object expansion;
    private final Map<UUID, Integer> pages = new HashMap<>();
    private ViewChoiceStore viewChoices;
    private boolean viewToggle = true;

    @Override public String id() { return MODULE_ID; }
    @Override public String displayName() { return "Rewards Inbox"; }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        viewChoices = new ViewChoiceStore(Path.of(
                ctx.plugin().getDataFolder().getAbsolutePath(),
                "rewards-inbox", "view-choices.txt"));
        viewChoices.load();
        applyConfig();
        ctx.renderer().registerHandler("rewardsinbox", this::handleAction);
        ctx.registerCommand("rewards", List.of(), "/rewards", this);
        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        RewardArrivals.bind(this::onArrival);
        // BossTrial loads after this pack (it softdepends on us), so
        // its command executor is set after our enable: wrap it on
        // the first tick, and again whenever BossTrial (re)enables.
        Bukkit.getScheduler().runTask(ctx.plugin(), this::syncChestCommand);
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                RewardsInboxExpansion ex = new RewardsInboxExpansion(this);
                ex.register();
                expansion = ex;
                ctx.logger().info("Rewards Inbox: hooked into PlaceholderAPI"
                        + " (%excelrewards_waiting%, %excelrewards_status%, %excelrewards_button%).");
            } catch (Throwable t) {
                ctx.logger().warning("Rewards Inbox: PlaceholderAPI hook failed: " + t.getMessage());
                expansion = null;
            }
        }
        ctx.logger().info("Rewards Inbox ready — sources: " + sourceSummary()
                + "; login reminder " + (loginReminder ? "on" : "off")
                + ", arrival notice " + (arrivalNotice ? "on" : "off") + ".");
    }

    @Override
    public void onDisable() {
        RewardArrivals.bind(null);
        RewardsChestCommand.uninstall();
        HandlerList.unregisterAll(this);
        if (expansion instanceof RewardsInboxExpansion ex) {
            try {
                ex.unregister();
            } catch (Throwable ignored) {
                // PlaceholderAPI already gone; nothing to clean up.
            }
        }
        expansion = null;
        saveViewChoices();
        if (ctx != null) ctx.renderer().unregisterHandler("rewardsinbox");
        pages.clear();
    }

    @Override
    public void reload() {
        applyConfig();
        syncChestCommand();
        ctx.logger().info("Rewards Inbox reloaded — sources: " + sourceSummary() + ".");
    }

    private void applyConfig() {
        ConfigurationSection cfg = ctx.moduleConfig();
        loginReminder = cfg == null || cfg.getBoolean("login-reminder", true);
        long delay = cfg == null ? 5L : cfg.getLong("reminder-delay-seconds", 5L);
        reminderDelayTicks = Math.max(0L, Math.min(60L, delay)) * 20L;
        arrivalNotice = cfg == null || cfg.getBoolean("arrival-notice", true);
        openFromOldCommands = cfg == null || cfg.getBoolean("open-from-old-commands", true);
        viewToggle = cfg == null || cfg.getBoolean("view-toggle", true);
        List<RewardProvider> all = RewardProviders.all(providerContext());
        Set<String> enabled = new LinkedHashSet<>();
        for (RewardProvider p : all) {
            boolean on = cfg == null || cfg.getBoolean("providers." + p.id() + ".enabled", true);
            if (on) enabled.add(p.id());
        }
        registry = new RewardRegistry(all, enabled, ctx.logger());
    }

    private ProviderContext providerContext() {
        JavaPlugin plugin = ctx.plugin();
        Logger log = ctx.logger();
        return new ProviderContext() {
            @Override public JavaPlugin plugin() { return plugin; }
            @Override public Logger logger() { return log; }
            @Override public FixModule module(String id) {
                return plugin instanceof ExcelEMFixes pack ? pack.module(id) : null;
            }
            @Override public File pluginsFolder() {
                return plugin.getDataFolder().getParentFile();
            }
        };
    }

    private String sourceSummary() {
        StringBuilder out = new StringBuilder();
        for (RewardProvider p : registry.providers()) {
            if (out.length() > 0) out.append(", ");
            out.append(p.id());
        }
        return out.length() == 0 ? "none" : out.toString();
    }

    private void syncChestCommand() {
        if (openFromOldCommands && registry.provider(RewardsChestProvider.ID) != null) {
            RewardsChestCommand.install(this::openInbox, ctx.logger());
        } else {
            RewardsChestCommand.uninstall();
        }
    }

    // ------------------------------------------------------------ public

    /** The registry every surface reads (inbox, reminder, menu count). */
    public RewardRegistry registry() {
        return registry;
    }

    /** True when /exceldrops claim should open the inbox: the old
     *  commands are redirected AND the pouch is shown in the inbox
     *  (a switched-off pouch source keeps its v86 command). */
    public boolean redirectsPouchClaim() {
        return openFromOldCommands && registry.provider(ExcelDropsPouchProvider.ID) != null;
    }

    // ------------------------------------------------------- view choice

    /** The view this player sees (v88): their remembered choice,
     *  or the platform default (Java = chest, Bedrock = list). */
    public ViewMode viewModeFor(Player player) {
        boolean bedrock = ctx.renderer().isBedrockPlayer(player);
        if (!viewToggle || viewChoices == null) return ViewMode.defaultFor(bedrock);
        return viewChoices.modeFor(player.getUniqueId(), bedrock);
    }

    private void rememberView(Player player, ViewMode mode) {
        if (viewChoices == null) return;
        viewChoices.set(player.getUniqueId(), mode);
        saveViewChoices();
    }

    private void saveViewChoices() {
        if (viewChoices == null) return;
        try {
            viewChoices.save();
        } catch (Throwable t) {
            ctx.logger().warning("Rewards Inbox: saving view choices failed: " + t.getMessage());
        }
    }

    /** Opens the inbox as a fresh menu root, in the player's view. */
    public void openInbox(Player player) {
        pages.put(player.getUniqueId(), 0);
        openInboxAt(player, 0, false);
    }

    /**
     * Draws the inbox in the player's view. LIST + Bedrock +
     * TapDetails present: the two-tap TapDetails list. LIST without
     * TapDetails: the shared renderer as in v87 (a tap selects
     * directly). CHEST: the chest menu, forced even for Bedrock.
     */
    private void openInboxAt(Player player, int page, boolean replace) {
        ViewMode mode = viewModeFor(player);
        List<WaitingReward> waiting = registry.allWaiting(player.getUniqueId());
        if (mode == ViewMode.LIST && !waiting.isEmpty()
                && TapDetailsBridge.isAvailable(player, ctx.logger())) {
            boolean sent = TapDetailsBridge.show(player, InboxMenuModel.TITLE,
                    InboxMenuModel.listEntries(waiting,
                            System.currentTimeMillis(), ZoneId.systemDefault()),
                    id -> handleListSelect(player, id), () -> {}, ctx.logger());
            if (sent) return;
            // TapDetails said no after all: fall through to the menu.
        }
        Views.View view = InboxMenuModel.inboxView(waiting, page,
                System.currentTimeMillis(), ZoneId.systemDefault(), mode);
        if (mode == ViewMode.CHEST) {
            if (replace) ctx.renderer().openReplaceChest(player, view);
            else ctx.renderer().openRootChest(player, view);
        } else if (replace) {
            ctx.renderer().openReplace(player, view);
        } else {
            ctx.renderer().openRoot(player, view);
        }
    }

    /**
     * Runs {@code work} on the Bukkit main thread (v89, fix for
     * BUG-V88-ASYNC-HANDOFF). Both Bedrock form hosts deliver their
     * response callbacks off the main thread — TapDetails on the
     * Geyser Netty event loop, and the shared Floodgate/Cumulus form
     * through the shared renderer's form host the same way — so any list
     * action that opens or closes a Bukkit inventory (a screen
     * hand-off, the view toggle to the chest, the claim-all confirm
     * screen, or a plain inbox re-draw) throws
     * IllegalStateException ("InventoryOpenEvent/InventoryCloseEvent
     * may only be triggered synchronously") when it runs inline in
     * the callback. Form-callback entry points therefore re-dispatch
     * through here first; work already on the main thread (Java
     * clicks, commands) runs inline, unchanged.
     */
    private void onMainThread(Runnable work) {
        if (Bukkit.isPrimaryThread()) {
            work.run();
            return;
        }
        Bukkit.getScheduler().runTask(ctx.plugin(), work);
    }

    /** A Select in the TapDetails list: a reward claims through the
     *  registry (exactly once, as in v87); the special entries
     *  switch the view or open the claim-everything confirm step.
     *  The TapDetails callback arrives on a Geyser network thread
     *  (v89): the whole action is re-dispatched to the main thread
     *  before it touches any inventory API. */
    private void handleListSelect(Player player, String entryId) {
        if (!Bukkit.isPrimaryThread()) {
            onMainThread(() -> handleListSelect(player, entryId));
            return;
        }
        if (!player.isOnline()) return;
        if (InboxMenuModel.ENTRY_VIEW_CHEST.equals(entryId)) {
            rememberView(player, ViewMode.CHEST);
            pages.put(player.getUniqueId(), 0);
            openInboxAt(player, 0, false);
            return;
        }
        if (InboxMenuModel.ENTRY_CLAIM_ALL.equals(entryId)) {
            ctx.renderer().openRoot(player, InboxMenuModel.confirmAllView(
                    registry.allWaiting(player.getUniqueId())));
            return;
        }
        String[] claim = InboxMenuModel.parseListRewardId(entryId);
        if (claim == null) return;
        ClaimOutcome out = registry.claimOne(player, claim[0], claim[1]);
        if (out.status() == ClaimOutcome.Status.OPENS_SOURCE) {
            handOff(player, out);
            return;
        }
        tell(player, out.status() == ClaimOutcome.Status.CLAIMED ? "&a" : "&e", out.message());
        pages.put(player.getUniqueId(), 0);
        openInboxAt(player, 0, false);
    }

    private Views.View inboxView(Player player, int page) {
        return InboxMenuModel.inboxView(registry.allWaiting(player.getUniqueId()), page,
                System.currentTimeMillis(), ZoneId.systemDefault(), viewModeFor(player));
    }

    /** Re-draws the inbox in place on the page the player was on. */
    private void refresh(Player player) {
        int page = pages.getOrDefault(player.getUniqueId(), 0);
        openInboxAt(player, page, true);
    }

    // ------------------------------------------------------------ command

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The Rewards Inbox is a player menu: /rewards in game.");
            return true;
        }
        openInbox(player);
        return true;
    }

    // ------------------------------------------------------------ actions

    /** rewardsinbox:open | page:<n> | claim:<provider>:<id> | all | all-yes.
     *  Shared-form (Floodgate/Cumulus) selections reach here on a
     *  Geyser network thread (v89, same bug as the TapDetails host):
     *  re-dispatch to the main thread before any inventory work. */
    private void handleAction(Player player, String action) {
        if (!Bukkit.isPrimaryThread()) {
            onMainThread(() -> handleAction(player, action));
            return;
        }
        ViewMode view = InboxMenuModel.parseView(action);
        if (view != null) {
            rememberView(player, view);
            pages.put(player.getUniqueId(), 0);
            openInboxAt(player, 0, false);
            return;
        }
        if (action.equals(InboxMenuModel.ACTION_OPEN)) {
            openInbox(player);
            return;
        }
        int page = InboxMenuModel.parsePage(action);
        if (page >= 0) {
            pages.put(player.getUniqueId(), page);
            openInboxAt(player, page, true);
            return;
        }
        String[] claim = InboxMenuModel.parseClaim(action);
        if (claim != null) {
            ClaimOutcome out = registry.claimOne(player, claim[0], claim[1]);
            if (out.status() == ClaimOutcome.Status.OPENS_SOURCE) {
                handOff(player, out);
                return;
            }
            tell(player, out.status() == ClaimOutcome.Status.CLAIMED ? "&a" : "&e", out.message());
            refresh(player);
            return;
        }
        if (action.equals(InboxMenuModel.ACTION_ALL)) {
            ctx.renderer().open(player, InboxMenuModel.confirmAllView(
                    registry.allWaiting(player.getUniqueId())));
            return;
        }
        if (action.equals(InboxMenuModel.ACTION_ALL_YES)) {
            List<ClaimOutcome> outs = registry.claimAll(player);
            tell(player, "&a", InboxMenuModel.claimAllSummary(outs));
            for (ClaimOutcome o : outs) {
                if (o.status() == ClaimOutcome.Status.OPENS_SOURCE) {
                    handOff(player, o);
                    return; // one screen at a time; the rest stay in the inbox
                }
            }
            pages.put(player.getUniqueId(), 0);
            refresh(player);
        }
    }

    /** Closes the inbox, then opens the source's own screen next tick
     *  (never inside the click that asked for it). The close itself
     *  is an inventory event, so an off-thread caller is re-dispatched
     *  to the main thread first (v89, BUG-V88-ASYNC-HANDOFF: the v88
     *  close ran inline in the form callback and threw). */
    private void handOff(Player player, ClaimOutcome out) {
        if (!Bukkit.isPrimaryThread()) {
            onMainThread(() -> handOff(player, out));
            return;
        }
        player.closeInventory();
        tell(player, "&e", out.message());
        Runnable open = out.handoff();
        if (open == null) return;
        Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
            if (!player.isOnline()) return;
            try {
                open.run();
            } catch (Throwable t) {
                ctx.logger().warning("Rewards Inbox: opening a reward source failed for "
                        + player.getName() + ": " + t);
                tell(player, "&e", "That would not open right now. Your rewards are still saved for you.");
            }
        });
    }

    private static void tell(Player player, String color, String line) {
        if (line == null || line.isBlank()) return;
        player.sendMessage(TextUtil.component(color + line));
    }

    // ------------------------------------------------------------ events

    /** Login reminder: a few seconds after join, once, only when something waits. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!loginReminder) return;
        UUID id = event.getPlayer().getUniqueId();
        Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline()) return;
            LoginReminder.fire(loginReminder, registry, id,
                    line -> p.sendMessage(TextUtil.component(line)));
        }, reminderDelayTicks);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pages.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (!event.getPlugin().getName().equals("ExcelBossTrial")) return;
        Bukkit.getScheduler().runTask(ctx.plugin(), this::syncChestCommand);
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin().getName().equals("ExcelBossTrial")) RewardsChestCommand.forget();
    }

    /** Mid-session heads-up from a source (main thread). */
    private void onArrival(String providerId, UUID playerId, String itemName) {
        if (!arrivalNotice || registry.provider(providerId) == null) return;
        Player p = Bukkit.getPlayer(playerId);
        if (p == null || !p.isOnline()) return;
        p.sendMessage(TextUtil.component(InboxMenuModel.arrivalLine(itemName)));
    }
}
