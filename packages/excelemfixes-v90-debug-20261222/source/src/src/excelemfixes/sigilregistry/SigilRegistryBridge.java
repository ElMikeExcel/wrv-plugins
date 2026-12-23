package excelemfixes.sigilregistry;

import com.winkreyes.excelitems.api.ExcelItemsAPI;
import excelemfixes.bedrockabilities.SigilItems;

/**
 * The Class Sigil Registry module's ONLY bridge to ExcelItems:
 * this class names ExcelItems types, so it is only ever loaded
 * after {@link SigilRegistryModule} has confirmed the
 * ExcelItems plugin is present and enabled - the module class
 * itself imports no ExcelItems type (the field-medic pattern).
 * Registration itself is delegated to the definition's owner,
 * {@link SigilItems}, so the definition, key and behavior
 * label stay defined in exactly one place.
 */
public final class SigilRegistryBridge {

    private SigilRegistryBridge() {}

    /** Registers the Class Sigil (id 8) with ExcelItems. */
    public static SigilItems.Registration register() {
        return SigilItems.register(ExcelItemsAPI.get());
    }
}
