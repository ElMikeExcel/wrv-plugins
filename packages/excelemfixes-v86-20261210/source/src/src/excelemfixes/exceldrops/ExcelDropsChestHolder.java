package excelemfixes.exceldrops;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** Holder marking a Bukkit inventory as an ExcelDrops chest GUI (v83). */
public final class ExcelDropsChestHolder implements InventoryHolder {
    public final String chestId;
    public ExcelDropsChestHolder(String chestId) { this.chestId = chestId; }
    @Override public Inventory getInventory() { return null; }
}
