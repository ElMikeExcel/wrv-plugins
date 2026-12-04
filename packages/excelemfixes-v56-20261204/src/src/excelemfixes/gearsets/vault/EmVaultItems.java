package excelemfixes.gearsets.vault;

import com.magmaguy.elitemobs.items.customitems.CustomItem;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.logging.Logger;

/**
 * The Vault's bridge to EliteMobs' real item stacks (v53): the
 * ONLY class in the vault package that touches EliteMobs item
 * types (the VaultKillListener pattern). Mike's rationale
 * (Dec 3, 2026): players must SEE each piece's real description /
 * lore in the chest view - Bedrock forms cannot show item lore,
 * and bare placeholder icons do not carry it either. So the
 * piece view and the confirm screen render the piece's REAL
 * EliteMobs stack, generated from its item file, with its full
 * name + lore intact; the service never rewrites that stack's
 * meta. Returns null when EliteMobs cannot produce the stack
 * (unknown file, generation failure) - the caller then falls
 * back to a labelled placeholder and logs the miss.
 */
public final class EmVaultItems {

    private EmVaultItems() {}

    /** The real EliteMobs stack for an item file, or null. */
    public static ItemStack realStack(String itemFile, Player player, Logger log) {
        if (itemFile == null || itemFile.isBlank()) return null;
        try {
            CustomItem item = CustomItem.getCustomItem(itemFile);
            if (item == null) {
                log.warning("Vault display: no EliteMobs item for file " + itemFile);
                return null;
            }
            ItemStack stack = null;
            try {
                stack = item.generateItemStack(item.getItemLevel(), player, null);
            } catch (Throwable ignored) {
                stack = null;
            }
            if (stack == null) {
                stack = item.generateDefaultsItemStack(player, false, null);
            }
            if (stack == null) {
                log.warning("Vault display: EliteMobs produced no stack for " + itemFile);
            }
            return stack;
        } catch (Throwable t) {
            log.warning("Vault display: real stack failed for " + itemFile + ": " + t);
            return null;
        }
    }
}
