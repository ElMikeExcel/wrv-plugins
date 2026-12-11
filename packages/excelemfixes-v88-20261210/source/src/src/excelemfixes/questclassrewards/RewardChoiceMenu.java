package excelemfixes.questclassrewards;

import excelemfixes.shared.GeyserForms;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * The pick-your-weapon menu + delivery (DESIGN 4-6).
 *
 * Delivery route decision (DESIGN 4.1, tested FIRST on the
 * mirror): BossTrial grantclaim routes by item FILENAME only
 * (ClaimRouter.route takes a filename; the command template is
 * "bosstrial grantclaim {player} emloot {file} 1") — it builds
 * a fresh template item in the chest and cannot carry a
 * per-player GENERATED class-loot stack (its generated stats,
 * its level, or the renamed-from-original display name Mike's
 * naming rule requires). Generated stacks therefore cannot
 * ride grantclaim, so delivery uses the DESIGN's fallback:
 * direct-to-inventory on menu confirm, behind the Vault-style
 * confirm view, and every notice says the item was placed in
 * the player's bag (with /rewardschest named in every notice,
 * per the DESIGN 6 copy rule).
 */
public final class RewardChoiceMenu implements Listener, CommandExecutor {

    static final String TITLE_PICK = "§6Quest reward — pick your weapon";
    static final String TITLE_CONFIRM = "§6Quest reward — confirm your pick";

    private final JavaPlugin plugin;
    private final PendingChoiceStore store;
    private final ChoicePrefs prefs;
    private final Logger logger;

    private record Session(PendingChoiceStore.Choice choice,
                           List<ChoicePolicy.Option> options,
                           ChoicePolicy.Option confirming) {}
    private final Map<UUID, Session> sessions = new HashMap<>();

    public RewardChoiceMenu(JavaPlugin plugin, PendingChoiceStore store,
                            ChoicePrefs prefs, Logger logger) {
        this.plugin = plugin;
        this.store = store;
        this.prefs = prefs;
        this.logger = logger;
    }

    // ---------- command / open ----------

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        openMenu(player);
        return true;
    }

    public void openMenu(Player player) {
        List<PendingChoiceStore.Choice> pending = store.pendingFor(player.getUniqueId());
        if (pending.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "You have no quest weapon reward waiting. "
                    + "When one is saved for you it will be in /rewardschest — "
                    + "open /rewardchoice to pick it.");
            return;
        }
        PendingChoiceStore.Choice choice = pending.get(0);
        List<SwapPolicy.Candidate> candidates = EmQuestClassBridge.allCandidates();
        List<ChoicePolicy.Option> options = ChoicePolicy.buildOptions(
                candidates, choice.level(), choice.rewardFile(), choice.rewardSkill());
        sessions.put(player.getUniqueId(), new Session(choice, options, null));
        if (GeyserForms.isBedrockPlayer(player, logger)) {
            if (sendBedrockList(player, choice, options)) return;
        }
        openJavaList(player, choice, options, pending.size());
    }

    private void openJavaList(Player player, PendingChoiceStore.Choice choice,
                              List<ChoicePolicy.Option> options, int pendingCount) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_PICK);
        int slot = 0;
        for (ChoicePolicy.Option opt : options) {
            if (slot >= 18) break;
            ItemStack stack = gen(player, choice, opt);
            if (stack == null) continue;
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                List<String> lore = new ArrayList<>();
                lore.add("§7" + ChoicePolicy.familyLabel(opt.skill()) + " — level " + choice.level());
                if (opt.keepOriginal()) lore.add("§eKeep the original reward");
                if (isClassPick(player, choice, opt)) lore.add("§a★ Your class pick");
                lore.add("§7Click to choose (you will confirm next)");
                meta.setLore(lore);
                stack.setItemMeta(meta);
            }
            inv.setItem(slot++, stack);
        }
        ItemStack toggle = new ItemStack(prefs.askAll(player.getUniqueId())
                ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta tm = toggle.getItemMeta();
        if (tm != null) {
            tm.setDisplayName("§eAsk me about every weapon reward: "
                    + (prefs.askAll(player.getUniqueId()) ? "§aON" : "§7OFF"));
            tm.setLore(List.of("§7Click to change. ON = matching weapon rewards",
                    "§7also wait for your pick in /rewardschest."));
            toggle.setItemMeta(tm);
        }
        inv.setItem(26, toggle);
        if (pendingCount > 1) {
            player.sendMessage(ChatColor.GOLD + "You have " + pendingCount
                    + " quest weapon rewards waiting in /rewardschest — this is the oldest.");
        }
        player.openInventory(inv);
    }

    private boolean isClassPick(Player player, PendingChoiceStore.Choice choice,
                                ChoicePolicy.Option opt) {
        if (opt.keepOriginal()) return false;
        java.util.Set<String> now = EmQuestClassBridge.classWeaponSkills(player);
        return now.contains(opt.skill());
    }

    private boolean sendBedrockList(Player player, PendingChoiceStore.Choice choice,
                                    List<ChoicePolicy.Option> options) {
        String[] labels = new String[options.size() + 1];
        for (int i = 0; i < options.size(); i++) {
            ChoicePolicy.Option opt = options.get(i);
            String name = opt.keepOriginal() ? choice.rewardName()
                    : ChoicePolicy.displayNameFor(opt, choice.rewardName(),
                            EmQuestClassBridge.displayNameOf(opt.candidate().filename()));
            labels[i] = ChatColor.stripColor(name) + " (" + ChoicePolicy.familyLabel(opt.skill())
                    + ", level " + choice.level() + ")"
                    + (isClassPick(player, choice, opt) ? " ★ your class" : "")
                    + (opt.keepOriginal() ? " — keep original" : "");
        }
        labels[options.size()] = "Ask me about every weapon reward: "
                + (prefs.askAll(player.getUniqueId()) ? "ON" : "OFF");
        return GeyserForms.sendSimpleForm(player, "Quest reward — pick your weapon",
                "Your quest reward is saved in /rewardschest. Pick the weapon you want:",
                labels, id -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (id == options.size()) {
                        boolean now = prefs.toggle(player.getUniqueId());
                        player.sendMessage(ChatColor.YELLOW + "Ask me about every weapon reward: "
                                + (now ? "ON" : "OFF") + " — applies to rewards saved in /rewardschest.");
                        return;
                    }
                    if (id < 0 || id >= options.size()) return;
                    sendBedrockConfirm(player, choice, options.get(id));
                }), logger);
    }

    private void sendBedrockConfirm(Player player, PendingChoiceStore.Choice choice,
                                    ChoicePolicy.Option opt) {
        sessions.put(player.getUniqueId(), new Session(choice,
                sessions.getOrDefault(player.getUniqueId(),
                        new Session(choice, List.of(), null)).options(), opt));
        String name = opt.keepOriginal() ? choice.rewardName()
                : ChoicePolicy.displayNameFor(opt, choice.rewardName(),
                        EmQuestClassBridge.displayNameOf(opt.candidate().filename()));
        boolean sent = GeyserForms.sendSimpleForm(player, "Confirm your pick",
                "Take the " + ChatColor.stripColor(name) + "? This replaces your quest reward — "
                        + "you can't change it after.",
                new String[]{"Take it", "Back"}, id -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (id == 0) deliver(player, choice, opt);
                    else if (id == 1) openMenu(player);
                }), logger);
        if (!sent) openJavaConfirm(player, choice, opt);
    }

    private void openJavaConfirm(Player player, PendingChoiceStore.Choice choice,
                                 ChoicePolicy.Option opt) {
        Session s = sessions.get(player.getUniqueId());
        sessions.put(player.getUniqueId(), new Session(choice,
                s == null ? List.of() : s.options(), opt));
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_CONFIRM);
        ItemStack stack = gen(player, choice, opt);
        if (stack != null) inv.setItem(13, stack);
        ItemStack yes = new ItemStack(Material.LIME_WOOL);
        ItemMeta ym = yes.getItemMeta();
        if (ym != null) {
            ym.setDisplayName("§aTake it");
            ym.setLore(List.of("§7This replaces your quest reward —",
                    "§7you can't change it after."));
            yes.setItemMeta(ym);
        }
        inv.setItem(11, yes);
        ItemStack no = new ItemStack(Material.RED_WOOL);
        ItemMeta nm = no.getItemMeta();
        if (nm != null) { nm.setDisplayName("§cBack"); no.setItemMeta(nm); }
        inv.setItem(15, no);
        player.openInventory(inv);
    }

    // ---------- clicks ----------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        Session s = sessions.get(player.getUniqueId());
        if (TITLE_PICK.equals(title)) {
            event.setCancelled(true);
            if (s == null) return;
            int slot = event.getRawSlot();
            if (slot == 26) {
                boolean now = prefs.toggle(player.getUniqueId());
                player.sendMessage(ChatColor.YELLOW + "Ask me about every weapon reward: "
                        + (now ? "ON" : "OFF") + " — applies to rewards saved in /rewardschest.");
                player.closeInventory();
                return;
            }
            // Options were placed in order, skipping failed generations;
            // re-derive the clicked option by the stack's stamped file.
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null) return;
            String file = EmQuestClassBridge.stampedItemFile(clicked);
            for (ChoicePolicy.Option opt : s.options()) {
                if (opt.candidate().filename().equals(file)) {
                    openJavaConfirm(player, s.choice(), opt);
                    return;
                }
            }
        } else if (TITLE_CONFIRM.equals(title)) {
            event.setCancelled(true);
            if (s == null || s.confirming() == null) return;
            int slot = event.getRawSlot();
            if (slot == 11) {
                player.closeInventory();
                deliver(player, s.choice(), s.confirming());
            } else if (slot == 15) {
                openMenu(player);
            }
        }
    }

    // ---------- delivery (fallback route: direct to inventory) ----------

    /** Generates one option's stack the parity way: authored
     *  uniques keep their name; generated class-loot is renamed
     *  from the original reward (adapted); a bound wand is
     *  refused (parity amendment 7). */
    private ItemStack gen(Player player, PendingChoiceStore.Choice choice, ChoicePolicy.Option opt) {
        ItemStack stack = EmQuestClassBridge.generateEquivalent(
                opt.candidate(), choice.level(), player);
        if (stack == null) return null;
        if (EmQuestClassBridge.isBoundWandStack(stack)) return null;
        if (opt.candidate().classLoot() && !opt.keepOriginal()) {
            EmQuestClassBridge.applyRename(stack, choice.rewardName(), opt.candidate().skill());
        }
        return stack;
    }

    public void deliver(Player player, PendingChoiceStore.Choice choice, ChoicePolicy.Option opt) {
        ItemStack stack = gen(player, choice, opt);
        if (stack == null) {
            player.sendMessage(ChatColor.RED + "That pick could not be made just now — "
                    + "your quest reward is still saved in /rewardschest. Please try /rewardchoice again.");
            logger.warning("Quest-choice delivery generation FAILED for " + player.getName()
                    + " / " + choice.questFile() + " / " + opt.candidate().filename()
                    + " — choice stays PENDING.");
            return;
        }
        // Crash-window guard (DESIGN 3.1/9.6): if the original
        // paid weapon is still in the bag (server died between
        // the pending write and the inventory removal), consume
        // it now so the player never ends up with both.
        consumeOriginalIfPresent(player, choice.rewardFile());
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
        for (ItemStack left : overflow.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
        // Mark CLAIMED only after the item is actually delivered
        // (the direct route's onLanded equivalent).
        store.markClaimed(choice);
        sessions.remove(player.getUniqueId());
        String name = stack.hasItemMeta() && stack.getItemMeta().hasDisplayName()
                ? ChatColor.stripColor(stack.getItemMeta().getDisplayName())
                : opt.candidate().filename();
        logger.info("Quest-choice CLAIMED " + player.getName() + " / " + choice.questFile()
                + ": picked " + opt.candidate().filename() + " (" + opt.skill() + ", lvl "
                + choice.level() + (opt.candidate().classLoot() ? ") [generated, renamed from original]"
                        : ") [authored]") + " via DIRECT-INVENTORY fallback");
        player.sendMessage(ChatColor.GOLD + "Your pick is in your bag: " + ChatColor.WHITE + name
                + ChatColor.GOLD + " (level " + choice.level() + ") — claimed from your quest "
                + "reward choice saved in /rewardschest.");
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }

    static void consumeOriginalIfPresent(Player player, String rewardFile) {
        org.bukkit.inventory.PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack s = contents[i];
            if (s != null && rewardFile.equals(EmQuestClassBridge.stampedItemFile(s))) {
                if (s.getAmount() <= 1) inv.setItem(i, null);
                else s.setAmount(s.getAmount() - 1);
                return;
            }
        }
    }

    // ---------- join reminder (DESIGN 6.2a) ----------

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            int n = store.pendingFor(player.getUniqueId()).size();
            if (n > 0) {
                player.sendMessage(ChatColor.GOLD + "You have " + (n == 1 ? "a" : n)
                        + " quest weapon reward" + (n == 1 ? "" : "s")
                        + " waiting — /rewardschest to pick it, or /rewardchoice to open the menu.");
            }
        }, 40L);
    }
}
