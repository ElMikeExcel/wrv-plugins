package excelemfixes.exceldrops;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Leg 3 persistence store for ExcelDrops (BUILD.md schema).
 *
 * One state file, exceldrops-state.yml in the ExcelEMFixes data
 * folder, with exactly two top-level sections:
 *   rolls:              one entry per chest that is not fully delivered
 *   pending-deliveries: real items owed to a player (the pouch)
 *
 * Written atomically (tmp file + rename) on EVERY mutation, loaded
 * on enable. A chest row is removed only when every item is
 * DELIVERED or has a pending-deliveries row. A delivery row is
 * removed only through {@link #removeDelivery} — the leg 7 delivery
 * path calls it after the item is actually in the player's
 * inventory; nothing else deletes a row. On disable,
 * {@link #expireAllIntoPending} expires every unresolved chest into
 * pending deliveries — no item-loss path (DESIGN-SPEC S9).
 *
 * Every roll / assignment / overflow / delivery / claim event is
 * appended as one line to exceldrops-audit.log beside the state
 * file via {@link #audit}.
 *
 * SnakeYAML is a direct dependency of the pack (Paper provides it
 * at runtime; build.sh puts it on the compile classpath), the same
 * precedent as the pack's other YAML stores. Main-thread only.
 */
public final class ExcelDropsStateStore {

    public enum DeliveryReason { OFFLINE_WINNER, OVERFLOW, SHUTDOWN }

    /** One pending-deliveries row: a real item owed to one player. */
    public static final class PendingDelivery {
        public final String deliveryId;
        public final String playerId;
        public final String chestId;
        public final String itemKey;
        /** Base64 Bukkit ItemStack serialization; set by the leg 7 glue, null until then. */
        public String serializedItem;
        public final DeliveryReason reason;
        public final long createdAtMillis;

        public PendingDelivery(String deliveryId, String playerId, String chestId, String itemKey,
                               String serializedItem, DeliveryReason reason, long createdAtMillis) {
            this.deliveryId = deliveryId;
            this.playerId = playerId;
            this.chestId = chestId;
            this.itemKey = itemKey;
            this.serializedItem = serializedItem;
            this.reason = reason;
            this.createdAtMillis = createdAtMillis;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("deliveryId", deliveryId);
            m.put("playerId", playerId);
            m.put("chestId", chestId);
            m.put("itemKey", itemKey);
            m.put("serializedItem", serializedItem);
            m.put("reason", reason.name());
            m.put("createdAtMillis", createdAtMillis);
            return m;
        }

        public static PendingDelivery fromMap(Map<String, Object> m) {
            DeliveryReason reason;
            try { reason = DeliveryReason.valueOf(String.valueOf(m.get("reason"))); }
            catch (IllegalArgumentException e) { reason = DeliveryReason.SHUTDOWN; }
            return new PendingDelivery(
                    String.valueOf(m.get("deliveryId")),
                    String.valueOf(m.get("playerId")),
                    m.get("chestId") == null ? null : String.valueOf(m.get("chestId")),
                    String.valueOf(m.get("itemKey")),
                    m.get("serializedItem") == null ? null : String.valueOf(m.get("serializedItem")),
                    reason,
                    m.get("createdAtMillis") instanceof Number n ? n.longValue() : 0L);
        }
    }

    private final File file;
    private final File auditFile;
    private final Logger log;
    private final Map<String, ChestState> chests = new LinkedHashMap<>();
    private final List<PendingDelivery> deliveries = new ArrayList<>();

    public ExcelDropsStateStore(File file, Logger log) {
        this.file = file;
        this.auditFile = new File(file.getParentFile(), "exceldrops-audit.log");
        this.log = log;
    }

    public File file() { return file; }
    public Map<String, ChestState> chests() { return chests; }
    public List<PendingDelivery> deliveries() { return deliveries; }

    public List<PendingDelivery> deliveriesFor(String playerId) {
        List<PendingDelivery> out = new ArrayList<>();
        for (PendingDelivery d : deliveries) if (d.playerId.equals(playerId)) out.add(d);
        return out;
    }

    // ------------------------------------------------------------ mutations

    /** Record (or replace) a chest and persist. */
    public void putChest(ChestState chest) {
        chests.put(chest.chestId, chest);
        save();
    }

    public void removeChest(String chestId) {
        if (chests.remove(chestId) != null) save();
    }

    /** Add a pending-delivery row and persist. Returns the row. */
    public PendingDelivery addDelivery(String playerId, String chestId, String itemKey,
                                       String serializedItem, DeliveryReason reason, long nowMillis) {
        PendingDelivery d = new PendingDelivery(UUID.randomUUID().toString(), playerId, chestId,
                itemKey, serializedItem, reason, nowMillis);
        deliveries.add(d);
        save();
        return d;
    }

    /**
     * Remove a delivery row — ONLY after the item is actually in the
     * player's inventory (the leg 7 delivery / claim / login path).
     */
    public boolean removeDelivery(String deliveryId) {
        boolean removed = deliveries.removeIf(d -> d.deliveryId.equals(deliveryId));
        if (removed) save();
        return removed;
    }

    /**
     * Disable path: every unresolved chest expires into pending
     * deliveries. WON items go to their winner; UNROLLED / OVERFLOW
     * items distribute round-robin across the chest's eligible
     * members (same ordering as the module's expiry sweep). All rows
     * created here carry reason SHUTDOWN. Chests are then pruned by
     * the save rule (every item delivered-or-pending).
     */
    public int expireAllIntoPending(long nowMillis) {
        int created = 0;
        for (ChestState chest : new ArrayList<>(chests.values())) {
            Set<String> pendingKeys = pendingKeysFor(chest.chestId);
            int turn = 0;
            for (ChestState.ChestItem item : chest.items) {
                if (item.status == ChestState.ItemStatus.DELIVERED) continue;
                if (pendingKeys.contains(item.itemKey)) continue;
                String holder;
                if (item.status == ChestState.ItemStatus.WON && item.winnerId != null) {
                    holder = item.winnerId;
                } else {
                    if (item.status == ChestState.ItemStatus.UNROLLED) {
                        item.status = ChestState.ItemStatus.OVERFLOW;
                    }
                    if (chest.eligible.isEmpty()) continue;
                    holder = chest.eligible.get(turn++ % chest.eligible.size());
                }
                deliveries.add(new PendingDelivery(UUID.randomUUID().toString(), holder,
                        chest.chestId, item.itemKey, item.serializedItem,
                        DeliveryReason.SHUTDOWN, nowMillis));
                created++;
                audit("shutdown-overflow chest=" + chest.chestId + " item=" + item.itemKey
                        + " -> pending player=" + holder);
            }
        }
        save();
        return created;
    }

    // ------------------------------------------------------------ audit

    /** Append one audit line (roll / assignment / overflow / delivery / claim events). */
    public synchronized void audit(String event) {
        if (log != null) log.info("[ExcelDrops] audit: " + event);
        try {
            if (auditFile.getParentFile() != null) Files.createDirectories(auditFile.getParentFile().toPath());
            Files.writeString(auditFile.toPath(),
                    Instant.now() + " " + event + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            if (log != null) log.warning("[ExcelDrops] audit write failed: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------ io

    private Set<String> pendingKeysFor(String chestId) {
        Set<String> keys = new LinkedHashSet<>();
        for (PendingDelivery d : deliveries) {
            if (chestId != null && chestId.equals(d.chestId)) keys.add(d.itemKey);
        }
        return keys;
    }

    /** Prune chests whose every item is DELIVERED or has a pending-deliveries row. */
    private void pruneSettledChests() {
        chests.values().removeIf(c -> c.isFullyDeliveredOrPending(pendingKeysFor(c.chestId)));
    }

    /** The full state document in the BUILD.md schema. */
    public Map<String, Object> toStateMap() {
        pruneSettledChests();
        Map<String, Object> root = new LinkedHashMap<>();
        List<Map<String, Object>> rolls = new ArrayList<>();
        for (ChestState c : chests.values()) rolls.add(c.toMap());
        root.put("rolls", rolls);
        List<Map<String, Object>> pending = new ArrayList<>();
        for (PendingDelivery d : deliveries) pending.add(d.toMap());
        root.put("pending-deliveries", pending);
        return root;
    }

    /** Atomic write: tmp file in the same folder, then rename over the state file. */
    public synchronized boolean save() {
        try {
            if (file.getParentFile() != null) Files.createDirectories(file.getParentFile().toPath());
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            DumperOptions opts = new DumperOptions();
            opts.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
            Yaml yaml = new Yaml(opts);
            try (Writer w = Files.newBufferedWriter(tmp.toPath(), StandardCharsets.UTF_8)) {
                yaml.dump(toStateMap(), w);
            }
            try {
                Files.move(tmp.toPath(), file.toPath(),
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            if (log != null) log.warning("[ExcelDrops] state save failed: " + e.getMessage());
            return false;
        }
    }

    /** Load the state file into memory (missing file = empty state). Returns rows loaded. */
    @SuppressWarnings("unchecked")
    public synchronized int load() {
        chests.clear();
        deliveries.clear();
        if (!file.isFile()) return 0;
        try (Reader r = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Object doc = new Yaml().load(r);
            if (!(doc instanceof Map<?, ?> root)) return 0;
            int loaded = 0;
            if (root.get("rolls") instanceof List<?> rolls) {
                for (Object o : rolls) {
                    if (o instanceof Map<?, ?> m) {
                        ChestState cs = ChestState.fromMap((Map<String, Object>) m);
                        chests.put(cs.chestId, cs);
                        loaded++;
                    }
                }
            }
            if (root.get("pending-deliveries") instanceof List<?> pending) {
                for (Object o : pending) {
                    if (o instanceof Map<?, ?> m) {
                        deliveries.add(PendingDelivery.fromMap((Map<String, Object>) m));
                        loaded++;
                    }
                }
            }
            return loaded;
        } catch (IOException | RuntimeException e) {
            if (log != null) log.warning("[ExcelDrops] state load failed: " + e.getMessage());
            return 0;
        }
    }
}
