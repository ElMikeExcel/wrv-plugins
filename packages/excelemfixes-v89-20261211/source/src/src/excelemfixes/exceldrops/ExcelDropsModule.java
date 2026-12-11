package excelemfixes.exceldrops;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Bukkit glue for ExcelDrops (DESIGN-SPEC S1/S2/S4/S5/S8/S9).
 * Deliberately thin: all loot logic lives in RollResolver/ChestState
 * (pure Java, harness-proven). This class is the integration surface
 * the ExcelEMFixes main class wires up on enable:
 *   - onTrackedBossDeath(instanceId, partyMemberIds, dropItemKeys):
 *     called from the existing instanced-boss death hook instead of
 *     scattering ground drops for tracked bosses; creates one
 *     ChestState per kill, persists it, announces the chest.
 *   - openChest(playerId): renders the shared chest GUI (a standard
 *     Bukkit chest Inventory, 27 slots, one slot per item, lore =
 *     item status) -- Geyser renders it natively for Bedrock (S6).
 *   - onGuiClick(playerId, chestId, itemKey, choice): forwards the
 *     Need/Greed/Pass click to ChestState.cast; when allCast, resolves
 *     immediately; a scheduler task (roll-seconds) resolves on timer.
 *   - Delivery: winner's ItemStack (glue maps itemKey -> ItemStack at
 *     spawn and holds it in memory + serialized form) goes to the
 *     winner's inventory, dropping at their feet if full (S3).
 *   - Expiry task (chest-seconds): ChestState.expire(), overflow is
 *     round-robin to members still in the instance; absent members'
 *     shares go to the pending pouch map, persisted and claimed via
 *     /exceldrops claim (S4). On disable, every unresolved chest is
 *     expired into pouches -- no item-loss path (S9).
 *   - Persistence: ChestState.toMap() written atomically (tmp+rename)
 *     to exceldrops-chests.yml on every mutation (S9).
 * Commands (registered in plugin.yml by the integrating build):
 *   /exceldrops chest | claim | mode <mode> | inspect <player>
 * Permissions: excelemfixes.exceldrops.leader / .admin (S8).
 * Loot modes (S5): group-loot uses the roll flow above; round-robin
 * skips rolls and assigns in turn order via drainOverflow ordering;
 * master-loot restricts GUI assignment clicks to the party leader;
 * personal returns null from onTrackedBossDeath so the caller falls
 * through to the existing per-player party-drop behaviour.
 * This file compiles as part of the ExcelEMFixes integrating build
 * (Homebase, with the server/Bukkit jars) -- see BUILD note in the
 * task evidence; it has no logic of its own to unit-test.
 */
public final class ExcelDropsModule {

    public enum LootMode { GROUP_LOOT, ROUND_ROBIN, MASTER_LOOT, PERSONAL }

    private final Map<String, ChestState> chests = new HashMap<>();
    private final Map<String, List<String>> pendingPouches = new HashMap<>();
    private final RollResolver resolver = new RollResolver(new Random());
    private LootMode mode = LootMode.GROUP_LOOT;
    private long chestTtlMillis = 300_000L;
    // Leg 2 config surface (loaded by ExcelDropsFixModule.applyConfig
    // from exceldrops.yml): enabled / roll-seconds / announce-rolls /
    // anchor-block / tracked-bosses.
    private boolean enabled = true;
    private long rollSeconds = 60L;
    private boolean announceRolls = true;
    private boolean anchorBlock = true;
    private Set<String> trackedBosses = Set.of();
    // Leg 3: persistence store (exceldrops-state.yml, BUILD.md schema).
    // Null in pure-JVM harness use without a data folder; every mutation
    // below persists through it when attached.
    private ExcelDropsStateStore store;

    /** Attach the state store and load persisted state into this module. */
    public void attachStore(ExcelDropsStateStore store) {
        this.store = store;
        if (store == null) return;
        store.load();
        chests.clear();
        chests.putAll(store.chests());
        pendingPouches.clear();
        for (ExcelDropsStateStore.PendingDelivery d : store.deliveries()) {
            pendingPouches.computeIfAbsent(d.playerId, k -> new ArrayList<>()).add(d.itemKey);
        }
    }
    public ExcelDropsStateStore store() { return store; }
    private void persist(ChestState chest) {
        if (store != null && chest != null) store.putChest(chest);
    }
    /**
     * Disable path (leg 3): sync live chests into the store, then expire
     * every unresolved chest into pending deliveries (reason SHUTDOWN) --
     * no item-loss path (DESIGN-SPEC S9). Returns rows created.
     */
    public int expireIntoPendingOnDisable(long nowMillis) {
        if (store == null) { sweepExpired(Long.MAX_VALUE); return 0; }
        for (ChestState c : chests.values()) store.chests().put(c.chestId, c);
        int created = store.expireAllIntoPending(nowMillis);
        chests.clear(); chests.putAll(store.chests());
        pendingPouches.clear();
        for (ExcelDropsStateStore.PendingDelivery d : store.deliveries()) {
            pendingPouches.computeIfAbsent(d.playerId, k -> new ArrayList<>()).add(d.itemKey);
        }
        store.audit("disable-expire rows=" + created);
        return created;
    }

    public void setMode(LootMode mode) { this.mode = mode; }
    public LootMode mode() { return mode; }
    public void setChestTtlMillis(long ttl) { this.chestTtlMillis = ttl; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isEnabled() { return enabled; }
    public void setRollSeconds(long rollSeconds) { if (rollSeconds > 0) this.rollSeconds = rollSeconds; }
    public long rollSeconds() { return rollSeconds; }
    public void setAnnounceRolls(boolean announceRolls) { this.announceRolls = announceRolls; }
    public boolean announceRolls() { return announceRolls; }
    public void setAnchorBlock(boolean anchorBlock) { this.anchorBlock = anchorBlock; }
    public boolean anchorBlock() { return anchorBlock; }
    /** Replaces the tracked-boss set (exact EliteMobs boss ids, order kept, blanks dropped). */
    public void setTrackedBosses(Collection<String> bossIds) {
        Set<String> loaded = new LinkedHashSet<>();
        if (bossIds != null) for (String id : bossIds) {
            if (id != null && !id.isBlank()) loaded.add(id.trim());
        }
        this.trackedBosses = Collections.unmodifiableSet(loaded);
    }
    public Set<String> trackedBosses() { return trackedBosses; }
    public boolean isTrackedBoss(String bossId) {
        return bossId != null && trackedBosses.contains(bossId);
    }

    /** Returns the new chest, or null in PERSONAL mode (fall through). */
    public ChestState onTrackedBossDeath(String instanceId, List<String> partyMemberIds,
                                         List<String> dropItemKeys, long nowMillis) {
        if (!enabled || mode == LootMode.PERSONAL || dropItemKeys.isEmpty()) return null;
        String chestId = "chest-" + UUID.randomUUID();
        ChestState chest = new ChestState(chestId, instanceId,
                new ArrayList<>(partyMemberIds), new ArrayList<>(dropItemKeys),
                nowMillis, chestTtlMillis);
        if (mode == LootMode.ROUND_ROBIN) {
            // Assign in turn order: resolve each item as a forced win
            // for the next member by cycling single-cast NEED resolves.
            int turn = 0;
            for (ChestState.ChestItem item : chest.items) {
                String assignee = chest.eligible.get(turn++ % chest.eligible.size());
                item.status = ChestState.ItemStatus.WON;
                item.winnerId = assignee;
            }
        }
        chests.put(chestId, chest);
        persist(chest);
        if (store != null) store.audit("chest-created chest=" + chestId + " items=" + dropItemKeys.size());
        return chest;
    }

    /** Master-loot assignment (leader only; caller checks permission). */
    public boolean assign(String chestId, String itemKey, String assigneeId) {
        if (mode != LootMode.MASTER_LOOT) return false;
        ChestState chest = chests.get(chestId);
        if (chest == null || !chest.eligible.contains(assigneeId)) return false;
        ChestState.ChestItem item = chest.item(itemKey);
        if (item == null || item.status != ChestState.ItemStatus.UNROLLED) return false;
        item.status = ChestState.ItemStatus.WON;
        item.winnerId = assigneeId;
        persist(chest);
        if (store != null) store.audit("assign chest=" + chestId + " item=" + itemKey + " -> " + assigneeId);
        return true;
    }

    /** Need/Greed/Pass click. Returns resolver result when resolved. */
    public RollResolver.Result cast(String chestId, String itemKey, String playerId,
                                    RollResolver.Choice choice) {
        ChestState chest = chests.get(chestId);
        if (chest == null) return null;
        if (!chest.cast(itemKey, playerId, choice)) return null;
        if (store != null) store.audit("cast chest=" + chestId + " item=" + itemKey + " player=" + playerId + " choice=" + choice);
        if (chest.allCast(itemKey)) {
            RollResolver.Result r = chest.resolve(itemKey, resolver, System.currentTimeMillis());
            persist(chest);
            if (store != null) store.audit("resolve chest=" + chestId + " item=" + itemKey
                    + " winner=" + (r == null ? null : r.winnerId) + " tier=" + (r == null ? "?" : r.tier));
            return r;
        }
        persist(chest);
        return null;
    }

    /** Roll-timer / chest-expiry sweep; overflow goes to pouches. */
    public List<String> sweepExpired(long nowMillis) {
        List<String> expiredIds = new ArrayList<>();
        for (ChestState chest : new ArrayList<>(chests.values())) {
            if (chest.isExpired(nowMillis)) {
                chest.expire();
                // Spec S4: overflow distributes round-robin across the
                // eligible members into their pending pouches (the
                // no-loss holding pen; in-instance delivery is the
                // caller's presentation step, pouch claim is the floor).
                // Snapshot the serialized stacks BEFORE draining:
                // drainOverflow() removes the items from the chest, so
                // a lookup afterwards always misses and the pending row
                // would be written with a null stack (silent item loss,
                // proven in the v84 mirror E2E, 2026-12-10).
                Map<String, String> overflowStacks = new HashMap<>();
                for (ChestState.ChestItem ci : chest.items) {
                    if (ci.status == ChestState.ItemStatus.OVERFLOW) {
                        overflowStacks.put(ci.itemKey, ci.serializedItem);
                    }
                }
                int turn = 0;
                for (String key : chest.drainOverflow()) {
                    String holder = chest.eligible.get(turn++ % chest.eligible.size());
                    pendingPouches.computeIfAbsent(holder, k -> new ArrayList<>()).add(key);
                    if (store != null) {
                        store.addDelivery(holder, chest.chestId, key,
                                overflowStacks.get(key),
                                ExcelDropsStateStore.DeliveryReason.OVERFLOW, nowMillis);
                        store.audit("overflow chest=" + chest.chestId + " item=" + key + " -> pending player=" + holder);
                    }
                }
                persist(chest);
                if (chest.isSettled()) {
                    chests.remove(chest.chestId);
                    if (store != null) store.removeChest(chest.chestId);
                    expiredIds.add(chest.chestId);
                }
            }
        }
        return expiredIds;
    }

    /** /exceldrops claim: returns and clears the player's pouch. */
    public List<String> claimPouch(String playerId) {
        List<String> items = pendingPouches.remove(playerId);
        if (store != null && items != null && !items.isEmpty()) {
            // Leg 3: claiming consumes the player's pending-delivery rows
            // for the claimed keys (leg 7 makes this the real-item path).
            for (ExcelDropsStateStore.PendingDelivery d
                    : new ArrayList<>(store.deliveriesFor(playerId))) {
                if (items.contains(d.itemKey)) store.removeDelivery(d.deliveryId);
            }
            store.audit("claim player=" + playerId + " items=" + items.size());
        }
        return items == null ? new ArrayList<>() : items;
    }

    public ChestState chest(String chestId) { return chests.get(chestId); }
    public int activeChests() { return chests.size(); }

    // ---------------------------------------------------------------
    // Canonical-merge additions (FO-DROP-1796883905275): the surface
    // the v83 wiring tree's FixModule/GUI/sweep call. All mutations
    // persist through the leg-3 store, the ONLY persistence in the
    // canonical tree (the v83 exceldrops-chests.yml path is retired).
    // ---------------------------------------------------------------

    /** Snapshot of all live chests (GUI render, sweep, anchor open). */
    public java.util.Collection<ChestState> allChests() { return new ArrayList<>(chests.values()); }

    /** Roll-timer resolution of one item (sweep path); persists + audits. */
    public RollResolver.Result resolveItem(String chestId, String itemKey) {
        ChestState chest = chests.get(chestId);
        if (chest == null) return null;
        RollResolver.Result r = chest.resolve(itemKey, resolver, System.currentTimeMillis());
        if (r != null) {
            persist(chest);
            if (store != null) store.audit("resolve-timer chest=" + chestId + " item=" + itemKey
                    + " winner=" + r.winnerId + " tier=" + r.tier);
        }
        return r;
    }

    /** Remove a settled chest from the live map and the store. */
    public void removeChest(String chestId) {
        chests.remove(chestId);
        if (store != null) store.removeChest(chestId);
    }

    /** Attach the real item (Base64 Bukkit serialization) to a chest item; persists. */
    public void setSerializedItem(String chestId, String itemKey, String serializedItem) {
        ChestState chest = chests.get(chestId);
        if (chest == null) return;
        ChestState.ChestItem item = chest.item(itemKey);
        if (item == null) return;
        item.serializedItem = serializedItem;
        persist(chest);
    }

    /** Leg 7: mark a WON item delivered (real item handed over); persists + audits. */
    public boolean markDelivered(String chestId, String itemKey) {
        ChestState chest = chests.get(chestId);
        if (chest == null) return false;
        boolean ok = chest.markDelivered(itemKey);
        if (ok) {
            persist(chest);
            if (store != null) store.audit("delivered chest=" + chestId + " item=" + itemKey);
        }
        return ok;
    }

    /** itemKey -> winnerId for every WON item of a chest (delivery + tests). */
    public Map<String, String> wonItems(String chestId) {
        Map<String, String> out = new HashMap<>();
        ChestState chest = chests.get(chestId);
        if (chest != null) for (ChestState.ChestItem item : chest.items) {
            if (item.status == ChestState.ItemStatus.WON && item.winnerId != null) {
                out.put(item.itemKey, item.winnerId);
            }
        }
        return out;
    }
}
