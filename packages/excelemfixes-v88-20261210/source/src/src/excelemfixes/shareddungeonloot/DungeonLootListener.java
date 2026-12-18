package excelemfixes.shareddungeonloot;

import com.magmaguy.elitemobs.api.EliteMobDeathEvent;
import com.magmaguy.elitemobs.dungeons.DungeonBossLockout;
import com.magmaguy.elitemobs.dungeons.DungeonBossLockoutHandler;
import com.magmaguy.elitemobs.instanced.dungeons.DungeonInstance;
import com.magmaguy.elitemobs.items.ClassLootCoverage;
import com.magmaguy.elitemobs.items.customloottable.CustomLootEntry;
import com.magmaguy.elitemobs.items.customloottable.CustomLootTable;
import com.magmaguy.elitemobs.items.customloottable.EliteCustomLootEntry;
import com.magmaguy.elitemobs.items.customloottable.SharedLootTable;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.InstancedBossEntity;
import com.magmaguy.elitemobs.parties.PartyManager;
import com.magmaguy.elitemobs.playerdata.database.PlayerData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * The loot-path hook (D139 Unit B).
 *
 * <p>EliteMobs' own ordering on {@code EliteMobDeathEvent} (javap over the
 * live 10.9.10 jar, see DESIGN.md): the lockout handler runs at LOW (it
 * applies fresh lockouts and records the already-locked-out set on the
 * boss), the loot roll runs at HIGHEST ({@code CustomBossDeath}: damagers
 * get the full boss table, shared-credit party members get the
 * equipment-only pass, equipment routes into the Need/Greed vote via
 * {@code SharedLootTable.addPartyLoot}, distribution scheduled +1200
 * ticks). The event is not cancellable, so this plugin intercepts in two
 * phases:
 *
 * <ol>
 *   <li>LOWEST — snapshot eligibility BEFORE the LOW lockout handler
 *       mutates lockout state (a post-lockout read could not tell a
 *       just-earned lockout from an old one).</li>
 *   <li>MONITOR — schedule the vote-table lookup starting at +1 tick
 *       (distribution is +1200 ticks away). Since v77 the lookup POLLS
 *       over a bounded window (see {@link SharedLootCore}): EliteMobs
 *       registers the party vote table after +1 tick, and the v71
 *       single-lookup intercept stood down "no-vote-table" on 10/10
 *       party kills whose votes opened seconds later. Once a table is
 *       found, the task rolls the boss equipment table ONCE, suppresses
 *       the vote table through the reflection seam, and only then
 *       delivers identical clones to every eligible participant.</li>
 * </ol>
 *
 * <p>Fail-safe order is load-bearing: suppression is verified BEFORE any
 * clone is delivered, and any failure (no vote table, empty roll, empty
 * delivery set, seam failure) stands down WITHOUT delivering and WITHOUT
 * suppressing, so stock EliteMobs behaviour proceeds and loot is never
 * duplicated or destroyed. Coins, Elite Scrolls and custom non-equipment
 * items are never touched: EliteMobs delivers them personally and they
 * never enter the vote.
 */
public final class DungeonLootListener implements Listener {

    private final SharedDungeonLootModule plugin;
    private final Map<UUID, Snapshot> snapshots = new HashMap<>();

    DungeonLootListener(SharedDungeonLootModule plugin) {
        this.plugin = plugin;
    }

    /** One boss kill, captured before EliteMobs applies fresh lockouts. */
    record Snapshot(UUID eliteId, String bossName, int level, UUID worldId,
                    Location bossLocation, UUID referencePlayer,
                    LinkedHashSet<UUID> eligible, long createdAtMillis) {
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEliteMobDeathLowest(EliteMobDeathEvent event) {
        if (!plugin.isEnabledInConfig()) {
            return;
        }
        EliteEntity elite = event.getEliteEntity();
        if (!(elite instanceof InstancedBossEntity boss)) {
            return;
        }
        DungeonInstance instance = boss.getDungeonInstance();
        if (instance == null) {
            return; // Not an instanced dungeon boss; stock behaviour.
        }
        if (boss.getCustomBossesConfigFields() == null
                || boss.getCustomBossesConfigFields().getUniqueLootList() == null
                || boss.getCustomBossesConfigFields().getUniqueLootList().isEmpty()) {
            return; // No boss loot table; EliteMobs rolls nothing to share.
        }
        pruneSnapshots();

        // Eligibility = damagers + shared-credit party members, minus
        // locked-out / NPC / not-in-memory (mirrors processLockouts).
        Map<Player, Double> damagers = boss.getDamagers();
        if (damagers == null || damagers.isEmpty()) {
            return;
        }
        Set<UUID> damagerIds = new LinkedHashSet<>();
        UUID referencePlayer = null;
        double topDamage = -1.0;
        for (Map.Entry<Player, Double> e : damagers.entrySet()) {
            if (e.getKey() == null) {
                continue;
            }
            damagerIds.add(e.getKey().getUniqueId());
            double dmg = e.getValue() == null ? 0.0 : e.getValue();
            if (dmg > topDamage) {
                topDamage = dmg;
                referencePlayer = e.getKey().getUniqueId();
            }
        }
        List<Player> sharedCredit = PartyManager.expandSharedCreditParticipants(
                new ArrayList<>(damagers.keySet()), elite);
        Set<UUID> sharedIds = new LinkedHashSet<>();
        if (sharedCredit != null) {
            for (Player p : sharedCredit) {
                if (p != null) {
                    sharedIds.add(p.getUniqueId());
                }
            }
        }
        String bossId = DungeonBossLockoutHandler.getBossIdentifier(boss);
        Set<UUID> lockedOut = new HashSet<>();
        Set<UUID> npc = new HashSet<>();
        Set<UUID> notInMemory = new HashSet<>();
        Set<UUID> candidates = new LinkedHashSet<>(damagerIds);
        candidates.addAll(sharedIds);
        for (UUID uuid : candidates) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.hasMetadata("NPC")) {
                npc.add(uuid);
            }
            if (!PlayerData.isInMemory(uuid)) {
                notInMemory.add(uuid);
                continue;
            }
            DungeonBossLockout lockout = PlayerData.getDungeonBossLockout(uuid);
            if (lockout != null && lockout.isLockedOut(bossId)) {
                lockedOut.add(uuid);
            }
        }
        LinkedHashSet<UUID> eligible = new LinkedHashSet<>(
                SharedLootCore.computeEligible(damagerIds, sharedIds, lockedOut, npc, notInMemory));
        if (eligible.isEmpty()) {
            return; // Nobody can earn loot; nothing to share.
        }
        Location loc = elite.getLocation();
        Snapshot snap = new Snapshot(elite.getEliteUUID(), elite.getName(), elite.getLevel(),
                loc == null ? null : loc.getWorld().getUID(),
                loc == null ? null : loc.clone(), referencePlayer, eligible,
                System.currentTimeMillis());
        snapshots.put(elite.getEliteUUID(), snap);
        plugin.recordSnapshot();
        plugin.debug("shared-loot snapshot: boss=" + snap.bossName() + " eligible=" + eligible.size()
                + " ref=" + referencePlayer);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEliteMobDeathMonitor(EliteMobDeathEvent event) {
        if (!plugin.isEnabledInConfig()) {
            return;
        }
        EliteEntity elite = event.getEliteEntity();
        if (!(elite instanceof InstancedBossEntity)) {
            return;
        }
        UUID eliteId = elite.getEliteUUID();
        if (!snapshots.containsKey(eliteId)) {
            return; // No snapshot (not a dungeon boss, no loot, no eligibles).
        }
        // First lookup at +1 tick: EliteMobs' HIGHEST roll has finished;
        // distribution is +1200 ticks away. EliteMobs may not have
        // REGISTERED the vote table yet at +1 tick (v71 defect, proven
        // Dec 7, 2026: 10/10 party kills stood down no-vote-table while
        // a vote opened seconds later), so the lookup POLLS over the
        // bounded window defined in SharedLootCore and only stands down
        // once that window is exhausted.
        Bukkit.getScheduler().runTaskLater(plugin.plugin(),
                () -> interceptAttempt(elite, 0),
                SharedLootCore.voteTableLookupDelayTicks(0));
    }

    /**
     * One vote-table lookup attempt. A miss is NOT a stand-down until
     * the bounded poll window is exhausted: the snapshot stays in place
     * and the next attempt is scheduled one poll interval later. The
     * intercept counter is recorded exactly once per kill, when the
     * lookup resolves (table found, or window exhausted).
     */
    private void interceptAttempt(EliteEntity elite, int attempt) {
        UUID eliteId = elite.getEliteUUID();
        Snapshot snap = snapshots.get(eliteId);
        if (snap == null) {
            return; // Already resolved (or pruned); nothing to do.
        }
        // v78: search BOTH EliteMobs registries through the seam. The
        // v77 lookup only read getSharedLootTables(), but party-routed
        // loot registers in the separate partyLootTables map (keyed by
        // party id, no public getter) and could never be observed there
        // — see VoteTableSeam / SharedLootCore for the proven root cause.
        Object table = plugin.seam().findTable(elite, eliteId, partyIdFor(snap));
        if (table == null) {
            int attemptsMade = attempt + 1;
            if (SharedLootCore.shouldRetryVoteTableLookup(attemptsMade)) {
                Bukkit.getScheduler().runTaskLater(plugin.plugin(),
                        () -> interceptAttempt(elite, attempt + 1),
                        SharedLootCore.voteTableLookupDelayTicks(attempt + 1));
                return;
            }
            // Window exhausted: no vote happened (solo kill, or every
            // roll went personal). EliteMobs already delivered; nothing
            // to share or suppress.
            snapshots.remove(eliteId);
            plugin.recordIntercept();
            plugin.recordStandDown("no-vote-table");
            plugin.debug("shared-loot stand-down no-vote-table after "
                    + attemptsMade + " lookup(s) over "
                    + SharedLootCore.voteTablePollWindowTicks()
                    + " ticks: boss=" + snap.bossName());
            return;
        }
        snapshots.remove(eliteId);
        plugin.recordIntercept();
        intercept(elite, snap, table);
    }

    /**
     * The EliteMobs party id for this kill, read from the reference
     * player (then any eligible participant) via PartyManager. Null when
     * no participant is in a party — the seam then matches on the elite
     * UUID alone. Read fresh on every poll attempt: a party table
     * created by an earlier kill of the same party is keyed by this id.
     */
    private UUID partyIdFor(Snapshot snap) {
        try {
            if (snap.referencePlayer() != null) {
                com.magmaguy.elitemobs.parties.Party party =
                        PartyManager.getParty(snap.referencePlayer());
                if (party != null) {
                    return party.getId();
                }
            }
            for (UUID uuid : snap.eligible()) {
                com.magmaguy.elitemobs.parties.Party party = PartyManager.getParty(uuid);
                if (party != null) {
                    return party.getId();
                }
            }
        } catch (Exception ignored) {
            // No party readable; elite-UUID matching still applies.
        }
        return null;
    }

    private void intercept(EliteEntity elite, Snapshot snap, Object table) {
        plugin.debug("shared-loot vote table found: boss=" + snap.bossName()
                + " tableElite=" + plugin.seam().readEliteUuid(table)
                + " tableParty=" + plugin.seam().readPartyId(table));
        if (!(elite instanceof CustomBossEntity boss)) {
            plugin.recordStandDown("not-custom-boss");
            return;
        }
        // Delivery set: EliteMobs' own recorded vote participants, held to
        // the pre-lockout snapshot (the snapshot is lockout-authoritative;
        // the table set is vote-authoritative). Fall back to the snapshot
        // alone if the reflected read fails.
        Set<UUID> tableParticipants = plugin.seam().readParticipantIds(table);
        LinkedHashSet<UUID> delivery = new LinkedHashSet<>();
        if (tableParticipants.isEmpty()) {
            delivery.addAll(snap.eligible());
        } else {
            for (UUID uuid : tableParticipants) {
                if (snap.eligible().contains(uuid)) {
                    delivery.add(uuid);
                }
            }
        }
        if (delivery.isEmpty()) {
            // Suppressing now would destroy loot nobody can receive.
            plugin.recordStandDown("empty-delivery-set");
            plugin.debug("shared-loot stand-down empty-delivery-set: boss=" + snap.bossName());
            return;
        }
        // Single roll (D142): reference player = top damager.
        Player ref = snap.referencePlayer() == null
                ? null : Bukkit.getPlayer(snap.referencePlayer());
        if (ref == null) {
            plugin.recordStandDown("no-reference-player");
            return;
        }
        List<ItemStack> rolled = rollOnce(boss, elite, ref);
        if (rolled.isEmpty()) {
            // Our roll came up empty while EliteMobs rolled something:
            // stand down and let the stock vote distribute its rolls.
            plugin.recordStandDown("empty-roll");
            plugin.debug("shared-loot stand-down empty-roll: boss=" + snap.bossName());
            return;
        }
        SharedLootCore.DeliveryPlan plan =
                SharedLootCore.planDelivery(rolled.size(), delivery.size());
        if (!plan.deliverable()) {
            plugin.recordStandDown("not-deliverable");
            return;
        }
        // Suppress FIRST, verify, and only then deliver. A failed
        // suppression means the vote will still distribute: delivering
        // as well would duplicate every item.
        if (!plugin.seam().isResolved()
                || !plugin.seam().suppress(table, elite)) {
            plugin.recordSeamFailure();
            plugin.recordStandDown("seam-failed");
            plugin.logger().warning("[ExcelSharedDungeonLoot] Vote suppression FAILED for boss "
                    + snap.bossName() + "; standing down, stock vote proceeds.");
            return;
        }
        plugin.recordSuppressed();
        int deliveredPlayers = 0;
        int deliveredClones = 0;
        int overflowDrops = 0;
        for (UUID uuid : delivery) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                continue;
            }
            if (snap.worldId() != null
                    && !snap.worldId().equals(player.getWorld().getUID())) {
                continue; // Left the instance before delivery.
            }
            deliveredPlayers++;
            for (ItemStack stack : rolled) {
                ItemStack clone = stack.clone();
                Map<Integer, ItemStack> leftover =
                        player.getInventory().addItem(clone);
                deliveredClones++;
                for (ItemStack extra : leftover.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), extra);
                    overflowDrops++;
                }
            }
            player.sendMessage("Shared dungeon loot: everyone in your party receives the same "
                    + "loot from " + snap.bossName() + " (" + rolled.size() + " item(s)).");
        }
        plugin.recordDelivered(deliveredPlayers, deliveredClones, overflowDrops);
        plugin.logger().info("[ExcelSharedDungeonLoot] Shared " + rolled.size()
                + " item(s) x " + deliveredPlayers + " player(s) = " + deliveredClones
                + " clone(s) for boss " + snap.bossName()
                + " (vote suppressed, overflow drops: " + overflowDrops + ").");
    }

    /**
     * Roll the boss equipment table exactly once. Mirrors EliteMobs'
     * equipment-only pass ({@code bossDrop(..., true)}): Elite equipment
     * entries only, class loot excluded (it has its own roll below),
     * chance evaluated once against the reference player. Class loot is
     * rolled once via {@code ClassLootCoverage.generate} when enabled.
     */
    private List<ItemStack> rollOnce(CustomBossEntity boss, EliteEntity elite, Player ref) {
        List<ItemStack> rolled = new ArrayList<>();
        CustomLootTable lootTable = null;
        try {
            if (boss.getCustomBossesConfigFields() != null) {
                lootTable = boss.getCustomBossesConfigFields().getCustomLootTable();
            }
        } catch (Exception e) {
            plugin.logger().warning("[ExcelSharedDungeonLoot] Could not read boss loot table: " + e);
            return rolled;
        }
        if (lootTable == null || lootTable.getEntries() == null) {
            return rolled;
        }
        List<SharedLootCore.EntryDecision> decisions = new ArrayList<>();
        for (CustomLootEntry entry : lootTable.getEntries()) {
            if (!(entry instanceof EliteCustomLootEntry eliteEntry)) {
                decisions.add(new SharedLootCore.EntryDecision(false, false, false, false));
                continue;
            }
            boolean willDrop;
            try {
                willDrop = eliteEntry.willDrop(ref, elite);
            } catch (Exception e) {
                willDrop = false;
            }
            decisions.add(new SharedLootCore.EntryDecision(true, eliteEntry.isEquipment(),
                    eliteEntry.isClassLoot(), willDrop));
        }
        for (int index : SharedLootCore.selectRollable(decisions)) {
            EliteCustomLootEntry entry =
                    (EliteCustomLootEntry) lootTable.getEntries().get(index);
            try {
                ItemStack stack = entry.generateItemStack(elite.getLevel(), ref, elite);
                if (stack != null && stack.getAmount() > 0) {
                    rolled.add(stack);
                }
            } catch (Exception e) {
                plugin.logger().warning("[ExcelSharedDungeonLoot] Roll failed for entry "
                        + entry.getFilename() + ": " + e);
            }
        }
        try {
            if (ClassLootCoverage.enabled(boss)) {
                ItemStack classStack = ClassLootCoverage.generate(boss, elite.getLevel(), ref);
                if (classStack != null && classStack.getAmount() > 0) {
                    rolled.add(classStack);
                }
            }
        } catch (Exception e) {
            plugin.logger().warning("[ExcelSharedDungeonLoot] Class-loot roll failed: " + e);
        }
        return rolled;
    }

    private void pruneSnapshots() {
        long now = System.currentTimeMillis();
        snapshots.entrySet().removeIf(e -> now - e.getValue().createdAtMillis() > 60_000L);
    }
}
