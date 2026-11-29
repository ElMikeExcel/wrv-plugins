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
}
