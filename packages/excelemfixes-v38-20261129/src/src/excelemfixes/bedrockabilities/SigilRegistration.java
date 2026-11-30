package excelemfixes.bedrockabilities;

import com.winkreyes.excelitems.api.ExcelItemsAPI;
import org.bukkit.inventory.ItemStack;

import java.util.function.Predicate;

/**
 * The load-gate shim between BedrockAbilitiesModule and
 * ExcelItems: this class names ExcelItems types, so it is only
 * ever loaded after the module has confirmed the ExcelItems
 * plugin is present and enabled (the field-medic pattern). The
 * module class itself imports no ExcelItems type, so a server
 * without ExcelItems loads the pack exactly as before - only
 * the sigil leg stands down there.
 */
final class SigilRegistration {

    private SigilRegistration() {}

    /** Registers the Class Sigil with ExcelItems. Never throws to the caller. */
    static SigilItems.Registration register() {
        return SigilItems.register(ExcelItemsAPI.get());
    }

    /** The held-item predicate the gesture listener tests for the sigil. */
    static Predicate<ItemStack> sigilPredicate() {
        ExcelItemsAPI api = ExcelItemsAPI.get();
        return stack -> SigilItems.isSigil(api, stack);
    }

    /**
     * True when the player possesses a Class Sigil anywhere the
     * claim gate looks: inventory storage, armor, the offhand
     * and the ender chest (the claim's anti-duplicate scan —
     * wider than a buy flow's inventory-only scan because the
     * brief's rule is "does not currently possess", wherever the
     * sigil is kept).
     */
    static boolean hasSigil(org.bukkit.entity.Player player) {
        ExcelItemsAPI api = ExcelItemsAPI.get();
        Predicate<ItemStack> is = stack -> SigilItems.isSigil(api, stack);
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (is.test(stack)) return true;
        }
        for (ItemStack stack : player.getInventory().getArmorContents()) {
            if (is.test(stack)) return true;
        }
        if (is.test(player.getInventory().getItemInOffHand())) return true;
        for (ItemStack stack : player.getEnderChest().getContents()) {
            if (is.test(stack)) return true;
        }
        return false;
    }

    /** A fresh Class Sigil stack for claim delivery. */
    static ItemStack createSigil() {
        return SigilItems.create(ExcelItemsAPI.get());
    }
}
