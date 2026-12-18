package excelemfixes.rewardsinbox;

import excelemfixes.exceldrops.ExcelDropsFixModule;
import excelemfixes.exceldrops.ExcelDropsStateStore;
import excelemfixes.exceldrops.PouchRowClaim;
import excelemfixes.shared.ItemNames;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Provider: the ExcelDrops boss loot pouch (pending-deliveries rows
 * in exceldrops-state.yml — chest overflow, offline winners, items
 * set aside at shutdown).
 *
 * Wraps, never reworks: "claim one" is the excel-drops module's
 * claimPendingRow (real stack handed over first, row removed only
 * after — PouchRowClaim), and "claim all" is its claimAllPending,
 * the v86 /exceldrops claim body (deliverPendingFor then
 * claimPouch), so the pouch's exactly-once, no-loss semantics are
 * exactly the v86 ones.
 */
public final class ExcelDropsPouchProvider implements RewardProvider {

    public static final String ID = "boss-loot-pouch";
    public static final String LABEL = "Boss loot pouch";

    /** The excel-drops side this provider wraps. */
    public interface Pouch {
        List<ExcelDropsStateStore.PendingDelivery> waitingRows(String playerId);
        String itemName(ExcelDropsStateStore.PendingDelivery row);
        String icon(ExcelDropsStateStore.PendingDelivery row);
        PouchRowClaim.Result claimRow(Player player, String deliveryId);
        ExcelDropsFixModule.PouchClaim claimAll(Player player);
    }

    private final Supplier<Pouch> pouch;

    /** Production: the live excel-drops module, looked up per call. */
    public ExcelDropsPouchProvider(ProviderContext ctx) {
        this(() -> ctx.module("excel-drops") instanceof ExcelDropsFixModule m ? adapt(m) : null);
    }

    /** Test seam: any Pouch (null = excel-drops is off). */
    public ExcelDropsPouchProvider(Supplier<Pouch> pouch) {
        this.pouch = pouch;
    }

    @Override public String id() { return ID; }
    @Override public String displayName() { return LABEL; }
    @Override public boolean isAvailable() { return pouch.get() != null; }

    @Override
    public List<WaitingReward> waiting(UUID player) {
        Pouch p = pouch.get();
        List<WaitingReward> out = new ArrayList<>();
        if (p == null || player == null) return out;
        for (ExcelDropsStateStore.PendingDelivery row : p.waitingRows(player.toString())) {
            out.add(new WaitingReward(ID, row.deliveryId, p.itemName(row), LABEL,
                    row.createdAtMillis, p.icon(row), false));
        }
        return out;
    }

    /** Counts rows without reading the items (cheap; safe for menu counts). */
    @Override
    public int waitingCount(UUID player) {
        Pouch p = pouch.get();
        if (p == null || player == null) return 0;
        return p.waitingRows(player.toString()).size();
    }

    @Override
    public ClaimOutcome claimOne(Player player, String rewardId) {
        Pouch p = pouch.get();
        if (p == null) return ClaimOutcome.unavailable();
        String name = null;
        for (ExcelDropsStateStore.PendingDelivery row : p.waitingRows(player.getUniqueId().toString())) {
            if (row.deliveryId.equals(rewardId)) { name = p.itemName(row); break; }
        }
        PouchRowClaim.Result r = p.claimRow(player, rewardId);
        return switch (r) {
            case DELIVERED -> ClaimOutcome.claimed(1, "You got " + (name == null ? "your reward" : name) + ".");
            case GONE, NOT_OWNER -> ClaimOutcome.alreadyClaimed();
            case KEPT -> ClaimOutcome.kept("That item could not be handed to you right now. It is still saved for you.");
            // Rows saved before real items were stored: these only
            // ever cleared through the old claim-everything path.
            case NO_STACK -> claimAll(player);
        };
    }

    @Override
    public ClaimOutcome claimAll(Player player) {
        Pouch p = pouch.get();
        if (p == null) return ClaimOutcome.unavailable();
        ExcelDropsFixModule.PouchClaim c = p.claimAll(player);
        int total = c.delivered() + c.legacyKeys().size();
        if (c.stillPending()) {
            return new ClaimOutcome(ClaimOutcome.Status.KEPT, c.delivered(),
                    "Some boss loot could not be handed to you right now. It is still saved for you.", null);
        }
        if (total == 0) return ClaimOutcome.nothing();
        String line = c.delivered() > 0
                ? "You got " + c.delivered() + " boss loot item" + (c.delivered() == 1 ? "" : "s") + "."
                : "Old boss loot records cleared: " + String.join(", ", prettyKeys(c.legacyKeys())) + ".";
        return ClaimOutcome.claimed(total, line);
    }

    private static List<String> prettyKeys(List<String> keys) {
        List<String> out = new ArrayList<>();
        for (String k : keys) out.add(ItemNames.prettyMaterial(ItemNames.materialOfKey(k)));
        return out;
    }

    // ------------------------------------------------------------ adapter

    static Pouch adapt(ExcelDropsFixModule m) {
        return new Pouch() {
            @Override
            public List<ExcelDropsStateStore.PendingDelivery> waitingRows(String playerId) {
                return m.waitingRows(playerId);
            }

            @Override
            public String itemName(ExcelDropsStateStore.PendingDelivery row) {
                String n = ItemNames.ofSerialized(row.serializedItem);
                return n != null ? n : ItemNames.prettyMaterial(ItemNames.materialOfKey(row.itemKey));
            }

            @Override
            public String icon(ExcelDropsStateStore.PendingDelivery row) {
                String mat = ItemNames.materialOfSerialized(row.serializedItem);
                return mat != null ? mat : ItemNames.materialOfKey(row.itemKey);
            }

            @Override
            public PouchRowClaim.Result claimRow(Player player, String deliveryId) {
                return m.claimPendingRow(player, deliveryId);
            }

            @Override
            public ExcelDropsFixModule.PouchClaim claimAll(Player player) {
                return m.claimAllPending(player);
            }
        };
    }
}
