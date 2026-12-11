package excelemfixes.exceldrops;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * ExcelDrops LEG 5 — the Java chest GUI (BUILD.md leg 5).
 *
 * A real Bukkit chest Inventory: exactly 27 slots (a single chest),
 * one slot per item (slot i = chest.items.get(i); chests with more
 * than 27 items render the first 27 — the roll state for the rest is
 * untouched in ChestState and they remain castable after earlier
 * items settle and the GUI re-renders).
 *
 * Lore = item status, per DESIGN-SPEC S2:
 *   line 1: "Status: UNROLLED" | "Status: ROLLING (n/m cast)"
 *           | "Status: WON by <name>" | "Status: OVERFLOW"
 *   line 2: the viewing player's own cast, or that they have not cast
 *   line 3: the click mapping (Need / Greed / Pass)
 *
 * Click = cast (choices are final, enforced by ChestState.cast):
 *   LEFT click  = NEED
 *   RIGHT click = GREED
 *   SHIFT click = PASS (shift-left or shift-right)
 * Resolution is NOT this class's job: the caller's click handler
 * forwards the cast to ExcelDropsModule.cast, which resolves the
 * moment allCast is true; the FixModule sweep resolves on the
 * roll-seconds timer for items not fully cast.
 *
 * Bedrock note: this is a standard chest inventory, so Geyser renders
 * it natively (DESIGN-SPEC S6); leg 6 adds Floodgate forms as the
 * Bedrock-primary surface, feeding the same cast path.
 */
public final class ExcelDropsChestGui {

    /** Single-chest size: 27 slots, per BUILD.md leg 5. */
    public static final int GUI_SIZE = 27;

    public static final String TITLE = "ExcelDrops Chest - Need / Greed / Pass";

    private ExcelDropsChestGui() { }

    /** Map a GUI click to its roll choice. */
    public static RollResolver.Choice choiceFor(InventoryClickEvent event) {
        if (event.isShiftClick()) return RollResolver.Choice.PASS;
        if (event.isRightClick()) return RollResolver.Choice.GREED;
        return RollResolver.Choice.NEED;
    }

    /** The status line shown in lore for one item, from a viewer's side. */
    public static String statusLine(ChestState.ChestItem item, int eligibleCount) {
        switch (item.status) {
            case WON:
                return "Status: WON" + (item.winnerId != null ? " by " + item.winnerId : "");
            case OVERFLOW:
                return "Status: OVERFLOW";
            default:
                if (item.casts.isEmpty()) return "Status: UNROLLED";
                return "Status: ROLLING (" + item.casts.size() + "/" + eligibleCount + " cast)";
        }
    }

    /**
     * Render the 27-slot chest inventory for one viewer.
     * stackFor maps itemKey -> the real ItemStack held for the chest
     * (may return null for a key with no stack; that slot stays empty).
     * nameOf maps a winner's player id -> display name for lore.
     */
    public static Inventory render(Player viewer, ChestState chest,
                                   Function<String, ItemStack> stackFor,
                                   Function<String, String> nameOf) {
        Inventory inv = Bukkit.createInventory(new ExcelDropsChestHolder(chest.chestId),
                GUI_SIZE, TITLE);
        int slots = Math.min(GUI_SIZE, chest.items.size());
        for (int i = 0; i < slots; i++) {
            ChestState.ChestItem item = chest.items.get(i);
            ItemStack stack = stackFor.apply(item.itemKey);
            if (stack == null) continue;
            ItemStack view = stack.clone();
            ItemMeta meta = view.getItemMeta();
            if (meta != null) {
                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                String status = statusLine(item, chest.eligible.size());
                if (item.status == ChestState.ItemStatus.WON && item.winnerId != null) {
                    status = "Status: WON by " + nameOf.apply(item.winnerId);
                }
                lore.add(status);
                RollResolver.Choice mine = item.casts.get(viewer.getUniqueId().toString());
                lore.add(mine != null ? "Your cast: " + mine : "You have not cast on this item.");
                lore.add("Left-click: NEED  Right-click: GREED  Shift-click: PASS");
                meta.setLore(lore);
                view.setItemMeta(meta);
            }
            inv.setItem(i, view);
        }
        return inv;
    }
}
