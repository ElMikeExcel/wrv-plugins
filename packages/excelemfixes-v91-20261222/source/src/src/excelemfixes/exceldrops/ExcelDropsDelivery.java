package excelemfixes.exceldrops;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * LEG 7 (BUILD.md): roll resolution -> REAL item delivery.
 *
 * The key -> ItemStack delivery path. A resolved (WON) item's real
 * ItemStack goes to the winner's inventory; whatever does not fit
 * drops at the winner's feet (never voided). A winner who is offline
 * gets a pending-deliveries row instead (reason OFFLINE_WINNER;
 * OVERFLOW and SHUTDOWN rows come from the same record type) — the
 * row is the persisted pouch of BUILD.md's persistence schema
 * (deliveryId, playerId, chestId, itemKey, serializedItem, reason,
 * createdAtMillis; the glue persists the ItemStack itself through
 * Bukkit YAML serialization, which is the same serialized form).
 *
 * A pending row is consumed ONLY by actually handing its ItemStack
 * to the player through {@link #giveToPlayer}: both /exceldrops
 * claim and login delivery (PlayerJoinEvent in the glue) drain rows
 * through {@link #deliverPending}, and a row is removed only after
 * its item has been added to that player's inventory (overflow at
 * feet) — claim never prints key names as the delivery.
 */
public final class ExcelDropsDelivery {

    public enum Reason { OFFLINE_WINNER, OVERFLOW, SHUTDOWN }

    /** One pending-deliveries row (BUILD.md persistence schema). */
    public static final class PendingDelivery {
        public final String deliveryId;
        public final String playerId;
        public final String chestId;
        public final String itemKey;
        public final ItemStack stack;
        public final Reason reason;
        public final long createdAtMillis;

        public PendingDelivery(String playerId, String chestId, String itemKey,
                               ItemStack stack, Reason reason, long nowMillis) {
            this(UUID.randomUUID().toString(), playerId, chestId, itemKey, stack, reason, nowMillis);
        }

        public PendingDelivery(String deliveryId, String playerId, String chestId, String itemKey,
                               ItemStack stack, Reason reason, long createdAtMillis) {
            this.deliveryId = deliveryId;
            this.playerId = playerId;
            this.chestId = chestId;
            this.itemKey = itemKey;
            this.stack = stack;
            this.reason = reason;
            this.createdAtMillis = createdAtMillis;
        }
    }

    private ExcelDropsDelivery() { }

    /**
     * Hand a real ItemStack to an online player: inventory first,
     * whatever does not fit drops at their feet. Returns true when
     * the item was handed over (inventory and/or feet drop).
     */
    public static boolean giveToPlayer(Player player, ItemStack stack) {
        if (player == null || !player.isOnline() || stack == null) return false;
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack.clone());
        for (ItemStack left : overflow.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
        player.sendMessage("ExcelDrops: you received " + stack.getType().name()
                + " x" + stack.getAmount() + ".");
        return true;
    }

    /**
     * Consume every pending row owned by this player, delivering each
     * row's real ItemStack through giveToPlayer. A row is removed
     * from the list only after its item was actually delivered, so a
     * failed hand-over leaves the row in place (no-loss). Returns the
     * rows that were consumed, in delivery order.
     */
    public static List<PendingDelivery> deliverPending(Player player,
                                                       List<PendingDelivery> rows) {
        List<PendingDelivery> consumed = new ArrayList<>();
        if (player == null || rows == null) return consumed;
        String pid = player.getUniqueId().toString();
        Iterator<PendingDelivery> it = rows.iterator();
        while (it.hasNext()) {
            PendingDelivery row = it.next();
            if (!pid.equals(row.playerId)) continue;
            if (giveToPlayer(player, row.stack)) {
                it.remove();
                consumed.add(row);
            }
        }
        return consumed;
    }

    /** Rows owned by one player (snapshot; does not mutate). */
    public static List<PendingDelivery> rowsFor(String playerId, List<PendingDelivery> rows) {
        List<PendingDelivery> out = new ArrayList<>();
        if (rows == null) return out;
        for (PendingDelivery r : rows) if (r.playerId.equals(playerId)) out.add(r);
        return out;
    }
}
