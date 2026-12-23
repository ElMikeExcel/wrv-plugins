package excelemfixes.exceldrops;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-logic state of one ExcelDrops group chest. No Bukkit types:
 * items are opaque string keys (the Bukkit glue maps them to
 * ItemStacks), so the whole lifecycle is unit-testable standalone
 * and serializable to a flat map for exceldrops-chests.yml.
 *
 * Lifecycle per item: UNROLLED -> (all eligible cast, or timer fires)
 * -> resolve -> WON(winner) or OVERFLOW. Chest expiry moves every
 * still-UNROLLED item to OVERFLOW. Nothing is ever deleted here:
 * overflow distribution / pending pouches are the glue's job, fed by
 * {@link #drainOverflow()}.
 */
public final class ChestState {

    public enum ItemStatus { UNROLLED, WON, OVERFLOW, DELIVERED }

    public static final class ChestItem {
        public final String itemKey;
        public ItemStatus status = ItemStatus.UNROLLED;
        public String winnerId = null;
        /** playerId -> choice, in cast order. */
        public final Map<String, RollResolver.Choice> casts = new LinkedHashMap<>();
        // Leg 3 persistence fields (BUILD.md exceldrops-state.yml schema).
        /** Base64 Bukkit ItemStack serialization; set by the delivery glue (leg 7), null until then. */
        public String serializedItem = null;
        /** playerId -> rolls in thrown order, incl. re-rolls (recorded at resolve). */
        public final Map<String, List<Integer>> rolls = new LinkedHashMap<>();
        /** Winning tier: NEED | GREED | NONE. */
        public String tier = "NONE";
        public int winningRoll = -1;
        public long resolvedAtMillis = 0L;
        ChestItem(String itemKey) { this.itemKey = itemKey; }
    }

    public final String chestId;
    public final String instanceId;
    /** Tracked boss id from the leg 2 config; set by the leg 4 death hook, may be null until then. */
    public String bossId = null;
    /** Eligible rollers, fixed at spawn (spec §3). */
    public final List<String> eligible;
    public final List<ChestItem> items = new ArrayList<>();
    public final long createdAtMillis;
    public long expiresAtMillis;

    public ChestState(String chestId, String instanceId, List<String> eligible,
                      List<String> itemKeys, long createdAtMillis, long ttlMillis) {
        this.chestId = chestId;
        this.instanceId = instanceId;
        this.eligible = new ArrayList<>(eligible);
        for (String k : itemKeys) items.add(new ChestItem(k));
        this.createdAtMillis = createdAtMillis;
        this.expiresAtMillis = createdAtMillis + ttlMillis;
    }

    public ChestItem item(String itemKey) {
        for (ChestItem i : items) if (i.itemKey.equals(itemKey)) return i;
        return null;
    }

    /** Cast a choice. Returns false when the cast is not legal. */
    public boolean cast(String itemKey, String playerId, RollResolver.Choice choice) {
        ChestItem i = item(itemKey);
        if (i == null || i.status != ItemStatus.UNROLLED) return false;
        if (!eligible.contains(playerId)) return false;
        if (i.casts.containsKey(playerId)) return false; // choices are final
        i.casts.put(playerId, choice);
        return true;
    }

    /** True when every eligible player has cast on this item. */
    public boolean allCast(String itemKey) {
        ChestItem i = item(itemKey);
        return i != null && i.casts.size() >= eligible.size();
    }

    /**
     * Resolve an item now (all cast, or its roll timer fired).
     * Missing eligible players who never cast count as PASS.
     * Returns the resolver result; item status is updated in place.
     */
    public RollResolver.Result resolve(String itemKey, RollResolver resolver) {
        return resolve(itemKey, resolver, 0L);
    }

    /** Resolve, recording the full result (rolls / tier / winning roll / time) for persistence. */
    public RollResolver.Result resolve(String itemKey, RollResolver resolver, long nowMillis) {
        ChestItem i = item(itemKey);
        if (i == null || i.status != ItemStatus.UNROLLED) return null;
        List<RollResolver.Cast> casts = new ArrayList<>();
        for (String p : eligible) {
            RollResolver.Choice c = i.casts.getOrDefault(p, RollResolver.Choice.PASS);
            casts.add(new RollResolver.Cast(p, c));
        }
        RollResolver.Result r = resolver.resolve(casts);
        i.rolls.clear();
        for (Map.Entry<String, List<Integer>> e : r.allRolls.entrySet()) {
            i.rolls.put(e.getKey(), new ArrayList<>(e.getValue()));
        }
        i.tier = r.tier;
        i.winningRoll = r.winningRoll;
        i.resolvedAtMillis = nowMillis;
        if (r.winnerId != null) {
            i.status = ItemStatus.WON;
            i.winnerId = r.winnerId;
        } else {
            i.status = ItemStatus.OVERFLOW;
        }
        return r;
    }

    /** Mark an item delivered (leg 7 delivery path). Returns false unless it was WON. */
    public boolean markDelivered(String itemKey) {
        ChestItem i = item(itemKey);
        if (i == null || i.status != ItemStatus.WON) return false;
        i.status = ItemStatus.DELIVERED;
        return true;
    }

    /** Expire the chest: every unresolved item goes to overflow. */
    public void expire() {
        for (ChestItem i : items) {
            if (i.status == ItemStatus.UNROLLED) i.status = ItemStatus.OVERFLOW;
        }
    }

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtMillis;
    }

    /** True when no item is left UNROLLED. */
    public boolean isSettled() {
        for (ChestItem i : items) if (i.status == ItemStatus.UNROLLED) return false;
        return true;
    }

    /** Remove and return the itemKeys currently in OVERFLOW. */
    public List<String> drainOverflow() {
        List<String> out = new ArrayList<>();
        for (ChestItem i : items) {
            if (i.status == ItemStatus.OVERFLOW) out.add(i.itemKey);
        }
        items.removeIf(i -> i.status == ItemStatus.OVERFLOW);
        return out;
    }

    /** True when no item still needs a roll or a delivery decision. */
    public boolean isFullyDeliveredOrPending(java.util.Set<String> pendingItemKeys) {
        for (ChestItem i : items) {
            if (i.status != ItemStatus.DELIVERED && !pendingItemKeys.contains(i.itemKey)) return false;
        }
        return true;
    }

    /** Flat serialization in the BUILD.md exceldrops-state.yml schema. */
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("chestId", chestId);
        m.put("instanceId", instanceId);
        m.put("bossId", bossId);
        m.put("createdAtMillis", createdAtMillis);
        m.put("expiresAtMillis", expiresAtMillis);
        m.put("eligible", new ArrayList<>(eligible));
        List<Map<String, Object>> itemMaps = new ArrayList<>();
        for (ChestItem i : items) {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("itemKey", i.itemKey);
            im.put("serializedItem", i.serializedItem);
            im.put("status", i.status.name());
            im.put("winnerId", i.winnerId);
            Map<String, String> castMap = new LinkedHashMap<>();
            for (Map.Entry<String, RollResolver.Choice> e : i.casts.entrySet()) {
                castMap.put(e.getKey(), e.getValue().name());
            }
            im.put("casts", castMap);
            Map<String, List<Integer>> rollMap = new LinkedHashMap<>();
            for (Map.Entry<String, List<Integer>> e : i.rolls.entrySet()) {
                rollMap.put(e.getKey(), new ArrayList<>(e.getValue()));
            }
            im.put("rolls", rollMap);
            im.put("tier", i.tier);
            im.put("winningRoll", i.winningRoll);
            im.put("resolvedAtMillis", i.resolvedAtMillis);
            itemMaps.add(im);
        }
        m.put("items", itemMaps);
        return m;
    }

    /** Restore a chest written by {@link #toMap()} (the state-store load path). */
    @SuppressWarnings("unchecked")
    public static ChestState fromMap(Map<String, Object> m) {
        List<String> eligible = new ArrayList<>();
        Object el = m.get("eligible");
        if (el instanceof List<?> list) for (Object o : list) eligible.add(String.valueOf(o));
        List<String> keys = new ArrayList<>();
        Object itemsObj = m.get("items");
        if (itemsObj instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> im) keys.add(String.valueOf(im.get("itemKey")));
            }
        }
        long created = m.get("createdAtMillis") instanceof Number n ? n.longValue() : 0L;
        long expires = m.get("expiresAtMillis") instanceof Number n ? n.longValue() : 0L;
        ChestState cs = new ChestState(String.valueOf(m.get("chestId")),
                m.get("instanceId") == null ? null : String.valueOf(m.get("instanceId")),
                eligible, keys, created, Math.max(0L, expires - created));
        cs.expiresAtMillis = expires;
        cs.bossId = m.get("bossId") == null ? null : String.valueOf(m.get("bossId"));
        if (itemsObj instanceof List<?> list) {
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> raw)) continue;
                Map<String, Object> im = (Map<String, Object>) raw;
                ChestItem item = cs.item(String.valueOf(im.get("itemKey")));
                if (item == null) continue;
                item.serializedItem = im.get("serializedItem") == null ? null : String.valueOf(im.get("serializedItem"));
                try { item.status = ItemStatus.valueOf(String.valueOf(im.get("status"))); }
                catch (IllegalArgumentException ignored) { item.status = ItemStatus.UNROLLED; }
                item.winnerId = im.get("winnerId") == null ? null : String.valueOf(im.get("winnerId"));
                if (im.get("casts") instanceof Map<?, ?> casts) {
                    for (Map.Entry<?, ?> e : casts.entrySet()) {
                        try { item.casts.put(String.valueOf(e.getKey()),
                                RollResolver.Choice.valueOf(String.valueOf(e.getValue()))); }
                        catch (IllegalArgumentException ignored) { /* skip bad cast */ }
                    }
                }
                if (im.get("rolls") instanceof Map<?, ?> rolls) {
                    for (Map.Entry<?, ?> e : rolls.entrySet()) {
                        List<Integer> rs = new ArrayList<>();
                        if (e.getValue() instanceof List<?> rl) {
                            for (Object v : rl) if (v instanceof Number num) rs.add(num.intValue());
                        }
                        item.rolls.put(String.valueOf(e.getKey()), rs);
                    }
                }
                item.tier = im.get("tier") == null ? "NONE" : String.valueOf(im.get("tier"));
                item.winningRoll = im.get("winningRoll") instanceof Number n ? n.intValue() : -1;
                item.resolvedAtMillis = im.get("resolvedAtMillis") instanceof Number n ? n.longValue() : 0L;
            }
        }
        return cs;
    }
}
