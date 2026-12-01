import excelemfixes.bedrockabilities.BridgeSlot;
import excelemfixes.bedrockabilities.ClassView;
import excelemfixes.bedrockabilities.IconRenderer;
import excelemfixes.bedrockabilities.SlotView;
import excelemfixes.bedrockabilities.SwapSlots;

import java.util.List;

/**
 * Icon rendering (ExcelEMFixes v35, bedrock-abilities):
 * the present / unaffordable / absent icon specs with the
 * form's own wording, the engage cue, and the slot
 * geometry constants the renderer and the seam share.
 */
public final class IconRendererTest {

    public static void run() {
        System.out.println("== IconRendererTest ==");
        iconSpecs();
        engageCue();
        slotGeometry();
    }

    private static SlotView present(BridgeSlot slot, String name, Double cost,
                                    boolean affordable) {
        return new SlotView(slot, true, name, cost, affordable, "Resolve");
    }

    private static void iconSpecs() {
        IconRenderer.IconSpec sig = IconRenderer.render(
                present(BridgeSlot.SIGNATURE, "Haste", 40.0, true));
        Check.eq("GLOWSTONE_DUST", sig.materialName(), "Signature icon material");
        Check.eq("Haste", sig.displayName(), "the icon carries EM's live ability name");
        Check.ok(!sig.locked(), "a present slot is not locked");
        Check.eq("Signature", sig.lore().get(0), "lore line 1 is the slot label");
        Check.eq("40 Resolve", sig.lore().get(1),
                "lore cost uses the form's wording (Labels.number + resource)");

        IconRenderer.IconSpec poor = IconRenderer.render(
                present(BridgeSlot.UTILITY, "Cleanse", 65.5, false));
        Check.eq("REDSTONE", poor.materialName(), "Utility icon material");
        Check.eq("65.5 Resolve (not enough yet)", poor.lore().get(1),
                "an unaffordable slot says so in the form's words");

        IconRenderer.IconSpec mob = IconRenderer.render(
                present(BridgeSlot.MOBILITY, "Dodge", null, true));
        Check.eq("FEATHER", mob.materialName(), "Mobility icon material");
        Check.eq("Tap and click to use", mob.lore().get(1),
                "a slot with no reported cost gets the plain line");

        IconRenderer.IconSpec locked = IconRenderer.render(
                SlotView.absent(BridgeSlot.SIGNATURE));
        Check.ok(locked.locked(), "an absent slot renders locked");
        Check.eq("GRAY_DYE", locked.materialName(), "locked icon material");
        Check.eq("Signature - not unlocked", locked.displayName(),
                "locked name is the slot label + not unlocked");
        Check.eq("Nothing learned yet", locked.lore().get(1),
                "locked lore is the form's nothing-learned wording");
    }

    private static void engageCue() {
        ClassView view = new ClassView(true, "Adventurer", "Stamina", 100.0, 100.0,
                List.of(present(BridgeSlot.MOBILITY, "Dodge", 10.0, true),
                        present(BridgeSlot.SIGNATURE, "Haste", 40.0, true),
                        present(BridgeSlot.UTILITY, "Resistance", 20.0, true)));
        Check.eq("Hotbar swap on - Signature: Haste - Utility: Resistance - Mobility: Dodge",
                IconRenderer.engageCue(view),
                "the engage cue names the live abilities in hotbar order");
        Check.eq(null, IconRenderer.engageCue(ClassView.noClass()),
                "no cue when nothing is present");
        Check.eq(null, IconRenderer.engageCue(null), "no cue for a null view");
    }

    private static void slotGeometry() {
        Check.eq(BridgeSlot.SIGNATURE, SwapSlots.slotAt(0), "hotbar 1 = Signature");
        Check.eq(BridgeSlot.UTILITY, SwapSlots.slotAt(1), "hotbar 2 = Utility");
        Check.eq(BridgeSlot.MOBILITY, SwapSlots.slotAt(2), "hotbar 3 = Mobility");
        Check.eq(null, SwapSlots.slotAt(3), "no ability at position 4");
        Check.eq(0, SwapSlots.indexOf(BridgeSlot.SIGNATURE), "Signature index");
        Check.eq(2, SwapSlots.indexOf(BridgeSlot.MOBILITY), "Mobility index");
        Check.ok(SwapSlots.isSwapSlot(0) && SwapSlots.isSwapSlot(2)
                        && !SwapSlots.isSwapSlot(3) && !SwapSlots.isSwapSlot(-1),
                "swap slots are exactly 0-2");
        Check.eq("signature", SwapSlots.markerValue(BridgeSlot.SIGNATURE),
                "the PDC marker value for Signature");
        Check.eq("ability_icon", SwapSlots.ICON_PDC_KEY, "the PDC key name");
        Check.ok(SwapSlots.isIconMaterialName("FEATHER")
                        && SwapSlots.isIconMaterialName("GRAY_DYE")
                        && !SwapSlots.isIconMaterialName("DIAMOND_SWORD"),
                "the icon material set is exactly the four icon materials");
    }
}
