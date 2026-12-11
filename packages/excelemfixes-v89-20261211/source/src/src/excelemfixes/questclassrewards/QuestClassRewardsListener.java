package excelemfixes.questclassrewards;

import com.magmaguy.elitemobs.api.QuestCompleteEvent;
import com.magmaguy.elitemobs.items.customitems.CustomItem;
import com.magmaguy.elitemobs.quests.CustomQuest;
import com.magmaguy.elitemobs.quests.Quest;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Unified class-parity layer at quest payout time (v75).
 *
 * Mechanism (proven on the mirror for v74): EliteMobs pays
 * during QuestCompleteEvent dispatch, so this listener NEVER
 * cancels; it snapshots stamped items at LOWEST and runs the
 * parity pass a few ticks after MONITOR on the APPEARED diff.
 *
 * Per reward entry the pass classifies (SwapPolicy): NEUTRAL
 * (currency, armor, shields, materials, armor/utility books)
 * passes untouched; WEAPON and SKILL_BOOK rewards that mismatch
 * the completer's class swap to the class equivalent at the
 * same level — authored named uniques first, generated
 * class-loot as fallback, generated equivalents renamed from
 * the original reward. Exactly-once is per-PAYOUT (v75 ledger
 * keys), and the equivalent is granted ONLY AFTER the original
 * is confirmed removed (inventory recount, or a ground drop
 * beside the player when a full inventory spilled the payment).
 */
public final class QuestClassRewardsListener implements Listener {

    private final JavaPlugin plugin;
    private final SwapLedger ledger;
    private final PendingChoiceStore choiceStore;
    private final ChoicePrefs choicePrefs;
    private final boolean choiceEnabled;
    private final String choiceMode;
    private final Logger logger;
    private final Map<UUID, Map<String, Integer>> snapshots = new HashMap<>();

    public QuestClassRewardsListener(JavaPlugin plugin, SwapLedger ledger, Logger logger) {
        this(plugin, ledger, null, null, false, "mismatch", logger);
    }

    public QuestClassRewardsListener(JavaPlugin plugin, SwapLedger ledger,
                                      PendingChoiceStore choiceStore, ChoicePrefs choicePrefs,
                                      boolean choiceEnabled, String choiceMode, Logger logger) {
        this.plugin = plugin;
        this.ledger = ledger;
        this.choiceStore = choiceStore;
        this.choicePrefs = choicePrefs;
        this.choiceEnabled = choiceEnabled;
        this.choiceMode = choiceMode == null ? "mismatch" : choiceMode;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void snapshot(QuestCompleteEvent event) {
        Player player = event.getPlayer();
        if (player == null) return;
        Map<String, Integer> counts = new HashMap<>();
        for (ItemStack s : player.getInventory().getContents()) {
            String f = EmQuestClassBridge.stampedItemFile(s);
            if (f != null) counts.merge(f, s.getAmount(), Integer::sum);
        }
        snapshots.put(player.getUniqueId(), counts);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onQuestComplete(QuestCompleteEvent event) {
        Player player = event.getPlayer();
        Quest quest = event.getQuest();
        if (player == null || quest == null) return;
        if (!(quest instanceof CustomQuest customQuest)) return;
        String questFile = customQuest.getConfigurationFilename();
        if (questFile == null) return;
        List<String> rewardFiles;
        try {
            rewardFiles = EmQuestClassBridge.rewardFilenames(
                    customQuest.getCustomQuestsConfigFields().getCustomRewardsList());
        } catch (Throwable t) {
            logger.warning("Quest-class-rewards: reward list unreadable for "
                    + questFile + " — standing down: " + t);
            return;
        }
        if (rewardFiles.isEmpty()) return;
        UUID uuid = player.getUniqueId();
        Map<String, Integer> before = snapshots.remove(uuid);
        // One payout instance per completion event: every reward
        // in this payout shares it; a double-fired event for the
        // SAME payout reuses the id stored on first dispatch is
        // not possible (each event object is one payout), so a
        // fresh id per event + the durable claim is exactly-once
        // per payout and repeatable across completions.
        String payoutId = UUID.randomUUID().toString();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            try {
                runSwaps(player, questFile, rewardFiles, before, payoutId);
            } catch (Throwable t) {
                logger.severe("Quest-class-rewards swap FAILED for "
                        + player.getName() + " / " + questFile + ": " + t);
            }
        }, 3L);
    }

    private void runSwaps(Player player, String questFile, List<String> rewardFiles,
                          Map<String, Integer> before, String payoutId) {
        if (!player.isOnline()) return;
        Set<String> classSkills = EmQuestClassBridge.classWeaponSkills(player);
        logger.info("Quest-class-rewards check " + player.getName() + " / " + questFile
                + ": rewards=" + rewardFiles + " classSkills=" + classSkills
                + " payout=" + payoutId);
        if (classSkills.isEmpty()) {
            logger.info("Quest-class-rewards: no class form resolved for "
                    + player.getName() + " — no swap for " + questFile + ".");
            return;
        }
        String lagging = SwapPolicy.laggingSkill(
                EmQuestClassBridge.weaponSkillLevels(player, classSkills), classSkills);
        // Bundle-quest exclusion for the CHOICE conversion
        // (quest-reward-choice DESIGN 7): a quest paying weapons
        // for >=3 distinct skills (the AG starter bundle) hands
        // out one of every type deliberately — its WEAPON
        // rewards are excluded from conversion entirely.
        boolean bundleWeapons = false;
        {
            java.util.Set<String> distinct = new java.util.LinkedHashSet<>();
            for (String rf : rewardFiles) {
                String ws = EmQuestClassBridge.weaponSkillOf(EmQuestClassBridge.customItem(rf));
                if (SwapPolicy.isWeaponSkill(ws)) distinct.add(ws);
            }
            bundleWeapons = distinct.size() >= 3;
            if (bundleWeapons) {
                logger.info("Quest-class-rewards: " + questFile
                        + " is a bundle quest (>=3 weapon skills) — weapon rewards excluded from conversion.");
            }
        }
        List<SwapPolicy.Candidate> weaponCandidates = null;
        List<SwapPolicy.Candidate> bookCandidates = null;
        PlayerInventory inv = player.getInventory();
        for (String rewardFile : rewardFiles) {
            if (SwapPolicy.isExcluded(rewardFile, Set.of())) {
                logger.info("Quest-class-rewards: reward " + rewardFile
                        + " is on the reviewed exclusion list — left untouched.");
                continue;
            }
            CustomItem rewardItem = EmQuestClassBridge.customItem(rewardFile);
            String weaponSkill = EmQuestClassBridge.weaponSkillOf(rewardItem);
            String bookSkill = weaponSkill == null ? EmQuestClassBridge.bookSkillOf(rewardItem) : null;
            SwapPolicy.Kind kind = SwapPolicy.classify(weaponSkill, bookSkill);
            String rewardSkill = kind == SwapPolicy.Kind.SKILL_BOOK ? bookSkill : weaponSkill;
            logger.info("Quest-class-rewards check " + player.getName() + " / " + questFile
                    + ": reward " + rewardFile + " item=" + (rewardItem != null)
                    + " kind=" + kind + " skill=" + rewardSkill);
            if (kind == SwapPolicy.Kind.NEUTRAL) continue;
            if (kind == SwapPolicy.Kind.WEAPON && bundleWeapons) continue;
            boolean wantChoice = choiceEnabled && choiceStore != null
                    && kind == SwapPolicy.Kind.WEAPON
                    && ChoicePolicy.shouldCreateChoice(choiceMode,
                            choicePrefs != null && choicePrefs.askAll(player.getUniqueId()),
                            classSkills, rewardSkill);
            if (!wantChoice && !SwapPolicy.shouldSwap(classSkills, rewardSkill)) continue;
            if (ledger.isClaimed(player.getUniqueId(), questFile, rewardFile, payoutId)) continue;

            List<SwapPolicy.Candidate> candidates;
            if (kind == SwapPolicy.Kind.SKILL_BOOK) {
                if (bookCandidates == null) bookCandidates = EmQuestClassBridge.allBookCandidates();
                candidates = bookCandidates;
            } else {
                if (weaponCandidates == null) weaponCandidates = EmQuestClassBridge.allCandidates();
                candidates = weaponCandidates;
            }
            int level = EmQuestClassBridge.levelOf(rewardItem);
            if (wantChoice) {
                if (!ledger.tryClaim(player.getUniqueId(), questFile, rewardFile, payoutId)) continue;
                String rewardName = rewardItem.getCustomItemsConfigFields().getName();
                PendingChoiceStore.Choice choice = new PendingChoiceStore.Choice(
                        player.getUniqueId(), questFile, rewardFile, level, rewardSkill,
                        System.currentTimeMillis(), PendingChoiceStore.State.PENDING,
                        String.join(",", classSkills), stripColor(rewardName), payoutId);
                if (!choiceStore.create(choice)) {
                    ledger.release(player.getUniqueId(), questFile, rewardFile, payoutId);
                    continue;
                }
                // Pending line is on disk BEFORE the paid weapon
                // is removed (DESIGN 3.1 claim-before-touch); if
                // removal cannot be confirmed the choice is
                // defaulted and the claim released — no weapon
                // is ever both held and pending-claimable, and
                // the claim path consumes a still-present
                // original (crash window, DESIGN 9.6).
                if (!removeOriginal(player, rewardFile)) {
                    choiceStore.markDefaulted(choice);
                    ledger.release(player.getUniqueId(), questFile, rewardFile, payoutId);
                    logger.warning("Quest-choice: original " + rewardFile
                            + " could not be removed for " + player.getName()
                            + " — pending choice defaulted, nothing held.");
                    continue;
                }
                logger.info("Quest-choice PENDING " + player.getName() + " / " + questFile
                        + ": " + rewardFile + " (" + rewardSkill + ", lvl " + level
                        + ") held for pick in /rewardschest payout=" + payoutId);
                sendChoiceNotice(player, rewardName);
                continue;
            }
            SwapPolicy.Candidate pick = SwapPolicy.pickEquivalent(candidates, classSkills, level, lagging);
            if (pick == null) {
                logger.warning("Quest-class-rewards: NO class equivalent exists for "
                        + rewardFile + " (skill " + rewardSkill + ", level " + level
                        + ") for class skills " + classSkills + " — reward left untouched.");
                continue;
            }
            ItemStack equivalent = EmQuestClassBridge.generateEquivalent(pick, level, player);
            if (equivalent == null) {
                logger.warning("Quest-class-rewards: equivalent generation FAILED for "
                        + pick.filename() + " — reward left untouched.");
                continue;
            }
            if (EmQuestClassBridge.isBoundWandStack(equivalent)) {
                logger.warning("Quest-class-rewards: generated equivalent for "
                        + rewardFile + " is a bound wand — refused, reward left untouched.");
                continue;
            }
            String rewardName = rewardItem.getCustomItemsConfigFields().getName();
            if (pick.classLoot()) {
                EmQuestClassBridge.applyRename(equivalent, rewardName, pick.skill());
            }
            if (!ledger.tryClaim(player.getUniqueId(), questFile, rewardFile, payoutId)) continue;

            // GRANT ONLY AFTER CONFIRMED REMOVAL (amendment 2).
            if (!removeOriginal(player, rewardFile)) {
                ledger.release(player.getUniqueId(), questFile, rewardFile, payoutId);
                logger.warning("Quest-class-rewards: original " + rewardFile
                        + " could not be removed for " + player.getName()
                        + " — NO equivalent granted.");
                continue;
            }
            Map<Integer, ItemStack> overflow = inv.addItem(equivalent);
            for (ItemStack left : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
            String equivName = equivalent.hasItemMeta() && equivalent.getItemMeta().hasDisplayName()
                    ? equivalent.getItemMeta().getDisplayName()
                    : pick.filename();
            logger.info("Quest-class-rewards SWAP " + player.getName() + " / " + questFile
                    + ": " + rewardFile + " (" + rewardSkill + ", lvl " + level + ", " + kind + ") -> "
                    + pick.filename() + " (" + pick.skill() + ") payout=" + payoutId
                    + (pick.classLoot() ? " [class-loot generated, renamed]" : " [authored unique]"));
            player.sendMessage(ChatColor.GOLD + "Quest reward exchanged for your class: "
                    + ChatColor.WHITE + stripColor(rewardName) + ChatColor.GOLD + " -> "
                    + ChatColor.WHITE + stripColor(equivName) + ChatColor.GOLD
                    + " (level " + level + ", for your class — in your bag. "
                    + "Quest reward choices are saved in /rewardschest.)");
        }
        if (choiceStore != null) {
            int pending = choiceStore.pendingFor(player.getUniqueId()).size();
            if (pending > 0) {
                player.sendMessage(ChatColor.GOLD + "You have " + pending
                        + " quest weapon reward(s) waiting — /rewardschest to pick.");
            }
        }
    }

    /** DESIGN 6.1: unmissable notice at pending creation —
     *  title + action bar + multi-line chat + sound, every
     *  surface naming /rewardschest. */
    private void sendChoiceNotice(Player player, String rewardName) {
        String clean = stripColor(rewardName);
        player.sendTitle("§6Quest reward waiting!",
                "Pick your weapon in /rewardschest", 10, 70, 20);
        player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                new net.md_5.bungee.api.chat.TextComponent(
                        "§6Quest reward waiting — pick your weapon in /rewardschest"));
        player.sendMessage(ChatColor.YELLOW + "Your quest reward " + clean
                + " doesn't match your class, so it was NOT put in your bag.");
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD
                + "Open /rewardschest and pick the weapon you want"
                + ChatColor.RESET + ChatColor.YELLOW
                + " — it's saved there and won't be lost. (/rewardchoice opens the pick menu.)");
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }

    /**
     * Removes exactly one paid copy of rewardFile and CONFIRMS
     * the removal: inventory first (recount must drop by one);
     * when the payment spilled to the ground (full inventory),
     * one matching dropped item beside the player is removed
     * instead. False when no copy could be removed.
     */
    private boolean removeOriginal(Player player, String rewardFile) {
        PlayerInventory inv = player.getInventory();
        int beforeCount = countOf(inv, rewardFile);
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack s = contents[i];
            if (!rewardFile.equals(EmQuestClassBridge.stampedItemFile(s))) continue;
            if (s.getAmount() <= 1) inv.setItem(i, null);
            else s.setAmount(s.getAmount() - 1);
            return countOf(inv, rewardFile) == beforeCount - 1;
        }
        // Ground-drop path: payment spilled beside the player.
        for (org.bukkit.entity.Entity e : player.getNearbyEntities(4, 3, 4)) {
            if (!(e instanceof Item item)) continue;
            if (!rewardFile.equals(EmQuestClassBridge.stampedItemFile(item.getItemStack()))) continue;
            ItemStack st = item.getItemStack();
            if (st.getAmount() <= 1) item.remove();
            else { st.setAmount(st.getAmount() - 1); item.setItemStack(st); }
            return true;
        }
        return false;
    }

    private static String stripColor(String s) {
        return s == null ? "" : ChatColor.stripColor(s);
    }

    private int countOf(PlayerInventory inv, String file) {
        int n = 0;
        for (ItemStack s : inv.getContents()) {
            if (file.equals(EmQuestClassBridge.stampedItemFile(s))) n += s.getAmount();
        }
        return n;
    }
}
