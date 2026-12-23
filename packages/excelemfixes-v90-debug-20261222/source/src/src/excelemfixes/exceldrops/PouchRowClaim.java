package excelemfixes.exceldrops;

import java.util.function.Predicate;

/**
 * v87 (Rewards Inbox): claim ONE pending-delivery row through the
 * same real-item rule the /exceldrops claim path uses for every
 * row (ExcelDropsFixModule.deliverPendingFor, left untouched): the
 * row's real stack is handed over FIRST, and the row is removed
 * only after the hand-over succeeded, through
 * {@link ExcelDropsStateStore#removeDelivery} — the store's only
 * delete path. A failed hand-over leaves the row in place
 * (no-loss); a row that is already gone answers GONE, so a
 * double click or a stale screen can never deliver twice.
 *
 * Pure Java: the Bukkit hand-over (deserialize + giveToPlayer) is
 * passed in, so the exactly-once rule is proven on a plain JVM
 * against the real store (RewardsInboxHarness).
 */
public final class PouchRowClaim {

    public enum Result { DELIVERED, GONE, NOT_OWNER, NO_STACK, KEPT }

    private PouchRowClaim() {}

    /**
     * @param handOver gives the row's serialized stack to the
     *                 player; true only when it was actually handed
     *                 over (inventory and/or feet drop)
     */
    public static Result claim(ExcelDropsStateStore store, String playerId,
                               String deliveryId, Predicate<String> handOver, String via) {
        if (store == null || deliveryId == null) return Result.GONE;
        ExcelDropsStateStore.PendingDelivery row = null;
        for (ExcelDropsStateStore.PendingDelivery d : store.deliveries()) {
            if (d.deliveryId.equals(deliveryId)) { row = d; break; }
        }
        if (row == null) return Result.GONE;
        if (!row.playerId.equals(playerId)) return Result.NOT_OWNER;
        if (row.serializedItem == null) return Result.NO_STACK;
        if (!handOver.test(row.serializedItem)) return Result.KEPT;
        if (!store.removeDelivery(row.deliveryId)) return Result.GONE;
        store.audit("delivered-pending row=" + row.deliveryId
                + " item=" + row.itemKey + " via=" + via);
        return Result.DELIVERED;
    }
}
