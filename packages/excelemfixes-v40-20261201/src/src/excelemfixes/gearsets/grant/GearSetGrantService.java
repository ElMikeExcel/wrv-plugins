package excelemfixes.gearsets.grant;

import excelemfixes.ModuleContext;
import excelemfixes.gearsets.GearSetDef;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The grant-on-completion service (BRIEF gear-sets SS6.3), the
 * Bukkit-facing half of the grant package. One mechanism serves
 * both triggers:
 *  - going forward: an EliteMobs QuestCompleteEvent on one of a
 *    line's trigger quests schedules a completion check a few
 *    ticks later (EliteMobs settles its own completion markers
 *    inside its flow first - the questchain module's shape);
 *  - retroactive: a sweep (on join, and the /gearsets sweep
 *    command) checks every sweep-eligible line, Primis first,
 *    for every player it runs on.
 *
 * Completion is verified from EliteMobs' own markers - the
 * questLockoutPermission elitequest.<questfile> permissions the
 * player holds. Pieces go ONLY through the standing item route:
 * the console form of ExcelBossTrial's claims system,
 * "bosstrial grantclaim <player> emloot <loot-file> 1", which
 * builds the genuine EliteMobs item and stores it in the
 * player's /bossrewards chest (offline-safe, auto-presented at
 * next join, with BossTrial's own "boss rewards are waiting"
 * line). This service never adds an item to an inventory
 * itself. The ledger is marked and saved after EVERY routed
 * piece, and only when the route dispatch succeeds, so a
 * failed route retries on the next sweep instead of being
 * recorded as granted.
 */
public final class GearSetGrantService {

    private final ModuleContext ctx;
    private final List<GearSetDef> sets;
    private final List<GearSetGrantDef> lines;
    private final File ledgerFile;
    private final String commandTemplate;
    private final boolean notifyPlayer;
    private GrantLedger ledger = new GrantLedger();
    private boolean ledgerBroken;

    public GearSetGrantService(ModuleContext ctx, List<GearSetDef> sets,
                               List<GearSetGrantDef> lines, File dataFolder,
                               String commandTemplate, boolean notifyPlayer) {
        this.ctx = ctx;
        this.sets = sets;
        this.lines = lines;
        this.ledgerFile = new File(dataFolder, "gear-set-grants.yml");
        this.commandTemplate = commandTemplate;
        this.notifyPlayer = notifyPlayer;
        try {
            this.ledger = GrantLedger.load(ledgerFile);
        } catch (java.io.IOException e) {
            this.ledgerBroken = true;
            ctx.logger().severe("Gear Sets grant ledger unreadable - grants DISABLED "
                    + "this session (refusing to risk a double grant): " + e);
        }
    }

    public boolean ledgerBroken() { return ledgerBroken; }
    public int ledgerGrantCount() { return ledger.grantCountTotal(); }

    /** A completed quest file: if it is a trigger for any grant line, re-check that player shortly. */
    public void onQuestFileCompleted(Player player, String questFile) {
        if (player == null || questFile == null) return;
        for (GearSetGrantDef line : lines) {
            if (line.grantEnabled() && GrantPolicy.isTrigger(line, questFile)) {
                UUID uuid = player.getUniqueId();
                Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
                    Player online = Bukkit.getPlayer(uuid);
                    if (online != null && online.isOnline()) {
                        grantLineIfComplete(online, line, "completion:" + questFile);
                    }
                }, 10L);
                return;
            }
        }
    }

    /**
     * Retroactive sweep for one player: every grant-enabled,
     * sweep-eligible line, in registry order (Primis first).
     * Returns the number of pieces routed.
     */
    public int sweepPlayer(Player player, String source) {
        int routed = 0;
        for (GearSetGrantDef line : lines) {
            if (!line.grantEnabled() || !line.sweepEligible()) continue;
            routed += grantLineIfComplete(player, line, source);
        }
        return routed;
    }

    /** Check one line for one player and route any missing pieces. Returns pieces routed. */
    public int grantLineIfComplete(Player player, GearSetGrantDef line, String source) {
        if (ledgerBroken || player == null || line == null || !line.grantEnabled()) return 0;
        GearSetDef set = setById(line.setId());
        if (set == null || !set.enabled() || !set.wellFormed()) return 0;
        Set<String> held = new HashSet<>();
        for (String file : line.triggerQuestFiles()) {
            String perm = GearSetGrantDef.lockoutPermission(file);
            if (player.hasPermission(perm)) held.add(perm);
        }
        // ANY mode needs the full trigger set probed too (a held terminal perm is in held).
        if (!GrantPolicy.lineComplete(line, held)) return 0;
        List<Integer> missing = GrantPolicy.missingPieces(set, ownedNames(player),
                ledger.grantedPieces(player.getUniqueId(), line.setId()));
        int routed = 0;
        for (int slot : missing) {
            String itemFile = line.itemFiles().get(slot);
            String command = GrantPolicy.routeCommand(commandTemplate, player.getName(), itemFile);
            boolean ok;
            try {
                ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (Throwable t) {
                ctx.logger().warning("Gear Sets grant route threw for " + player.getName()
                        + " / " + line.setId() + " piece " + slot + ": " + t);
                ok = false;
            }
            if (!ok) {
                ctx.logger().warning("Gear Sets grant route FAILED for " + player.getName()
                        + " / " + line.setId() + " piece " + slot + " (" + itemFile
                        + ") - not ledgered; the next sweep retries it.");
                continue;
            }
            ledger.markGranted(player.getUniqueId(), line.setId(), slot,
                    OffsetDateTime.now().toString(), source);
            try {
                ledger.save(ledgerFile);
            } catch (java.io.IOException e) {
                ctx.logger().severe("Gear Sets grant ledger SAVE FAILED after routing "
                        + player.getName() + " / " + line.setId() + " piece " + slot + ": " + e);
            }
            routed++;
            ctx.logger().info("GEAR-SETS grant player=" + player.getName() + " set=" + line.setId()
                    + " piece=" + slot + " item=" + itemFile + " source=" + source
                    + " route=/bossrewards");
        }
        if (routed > 0 && notifyPlayer) {
            player.sendMessage("§6[Gear Set] §fYou completed the " + set.displayName()
                    + " quest line - " + routed + " missing set piece"
                    + (routed == 1 ? " is" : "s are") + " waiting in §e/bossrewards§f.");
            try {
                player.sendTitle("§6Gear set earned!", "§fCheck /bossrewards for your pieces", 10, 70, 20);
            } catch (Throwable ignored) {
                // Title is decoration; the chat line + BossTrial's own presentation carry it.
            }
        }
        return routed;
    }

    private GearSetDef setById(String setId) {
        for (GearSetDef def : sets) if (def.id().equals(setId)) return def;
        return null;
    }

    /** Every display name the player provably owns: inventory, armour, ender chest. */
    private static Set<String> ownedNames(Player player) {
        Set<String> owned = new HashSet<>();
        collect(owned, player.getInventory().getContents());
        collect(owned, player.getInventory().getArmorContents());
        collect(owned, player.getEnderChest().getContents());
        return owned;
    }

    private static void collect(Set<String> owned, ItemStack[] items) {
        if (items == null) return;
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                owned.add(GrantPolicy.normalizeOwned(meta.getDisplayName()));
            }
        }
    }

    /** Snapshot for the /gearsets status command. */
    public Map<String, Integer> statusByPlayer(UUID uuid) {
        Map<String, Integer> out = new HashMap<>();
        for (GearSetGrantDef line : lines) {
            out.put(line.setId(), ledger.grantedPieces(uuid, line.setId()).size());
        }
        return out;
    }
}
