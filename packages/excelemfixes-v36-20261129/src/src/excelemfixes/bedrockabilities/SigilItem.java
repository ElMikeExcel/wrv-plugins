package excelemfixes.bedrockabilities;

import com.winkreyes.excelitems.core.ItemDefinition;
import java.util.List;

/**
 * The Class Sigil's registry definition - the item registered
 * once, as data, under the CUSTOM ITEM REGISTRY law (Mike,
 * Nov 17, 2026): permanent ID, stable key, construction pinned
 * here in the owning module. Shops, menus and loot reference
 * the item by this ID in their own configs.
 *
 * <p><b>ID 8, permanently.</b> IDs 1-4 are ExcelItems' builtins
 * (veil_potion, deathprotection_basic, deathpotion,
 * revive_potion); 5 is the summon-mount module's Mount Charm,
 * 6 the field-medic Field Bandage, 7 the Strong Healing
 * Potion, 9 the Ghast Charm. 8 is the next free ID. This
 * constant is never config: a knob that could move an ID could
 * silently re-point every reference to it.
 *
 * <p>The sigil is the design's Option 3 (DESIGN.md, Nov 28,
 * 2026): a dedicated held item that makes a Bedrock player's
 * clicks unambiguous - while the sigil is the held item,
 * left-click fires Signature, right-click fires Utility and
 * sneak + left-click fires Mobility, through the same gateway
 * the /abilities form uses. Clicks with any other item in hand
 * are untouched.
 *
 * <p>The definition is deliberately NOT mirrored into
 * ExcelItems' own config.yml assignments: ExcelItems 0.1.0
 * validates those assignments at its enable, when its registry
 * holds only the four builtins, so an "8: class_sigil" line
 * would read as an unknown ID and ExcelItems would disable
 * itself. Registration happens at this module's enable through
 * the API instead (see {@link SigilItems}). The trap is pinned
 * by a unit test against the real registry classes (the
 * field-medic test carries the same pin for ID 6).
 */
public final class SigilItem {

    /** Permanent ExcelItems registry ID of the Class Sigil. */
    public static final int REGISTRY_ID = 8;

    /** Permanent registry key. */
    public static final String KEY = "class_sigil";

    /** Behavior routing label registered against the ID. */
    public static final String HANDLER_ID = "excelemfixes:bedrock-abilities";

    public static final ItemDefinition DEFINITION = new ItemDefinition(
            REGISTRY_ID, KEY,
            "&d&lClass Sigil",
            "AMETHYST_SHARD", null, null, false,
            List.of(
                    "&7While this is your held item, your clicks",
                    "&7cast your class abilities instead:",
                    "&7Left-click: Signature - Right-click: Utility",
                    "&7Sneak + left-click: Mobility",
                    "&8For Bedrock players - /abilities works too."),
            ItemDefinition.Kind.ITEM,
            null, null, null, 0,
            HANDLER_ID);

    private SigilItem() {}
}
