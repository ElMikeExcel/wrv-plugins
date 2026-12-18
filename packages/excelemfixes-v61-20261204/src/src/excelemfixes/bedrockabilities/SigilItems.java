package excelemfixes.bedrockabilities;

import com.winkreyes.excelitems.api.ExcelItemsAPI;
import com.winkreyes.excelitems.core.ItemDefinition;
import java.util.Optional;
import org.bukkit.inventory.ItemStack;

/**
 * The module's ONLY bridge to ExcelItems' API for the sigil:
 * registration and identification. This class is loaded only
 * after {@link BedrockAbilitiesModule} has confirmed the
 * ExcelItems plugin is present - the module class itself
 * imports no ExcelItems type, so a server without ExcelItems
 * loads the pack exactly as before (the field-medic pattern).
 * If ExcelItems is absent, only the sigil leg stands down;
 * the gesture legs and the form are unaffected.
 */
public final class SigilItems {

    public enum Registration {
        /** The definition was not there; we registered it. */
        REGISTERED,
        /** ID 8 already holds our own key (a reload): proceed. */
        ALREADY_OURS,
        /** ID 8 or the key is claimed by something else: stand down. */
        CLASH
    }

    private SigilItems() {}

    /**
     * Register the Class Sigil definition + behavior label with
     * ExcelItems. Fail-closed: an ID or key claimed by another
     * item is never re-pointed - the registry's own duplicate
     * rejection is the backstop, this pre-check is what lets the
     * module log the clash in its own words and stand the sigil
     * leg down cleanly.
     */
    public static Registration register(ExcelItemsAPI api) {
        Optional<ItemDefinition> byId = api.definition(SigilItem.REGISTRY_ID);
        if (byId.isPresent()) {
            return byId.get().key().equals(SigilItem.KEY)
                    ? Registration.ALREADY_OURS : Registration.CLASH;
        }
        if (api.definition(SigilItem.KEY).isPresent()) {
            return Registration.CLASH;
        }
        api.register(SigilItem.DEFINITION);
        api.registerBehavior(SigilItem.REGISTRY_ID, () -> SigilItem.HANDLER_ID);
        return Registration.REGISTERED;
    }

    /** True when the stack identifies as the Class Sigil (registry ID 8). */
    public static boolean isSigil(ExcelItemsAPI api, ItemStack stack) {
        return stack != null && !stack.getType().isAir()
                && api.isItem(stack, SigilItem.REGISTRY_ID);
    }

    /** A fresh Class Sigil stack (used by the rig driver and future shops). */
    public static ItemStack create(ExcelItemsAPI api) {
        return api.create(SigilItem.REGISTRY_ID);
    }
}
