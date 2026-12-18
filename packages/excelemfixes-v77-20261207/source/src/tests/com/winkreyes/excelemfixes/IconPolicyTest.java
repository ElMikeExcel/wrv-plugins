import excelemfixes.bedrockabilities.IconPolicy;

import static excelemfixes.bedrockabilities.IconPolicy.ClickKind;
import static excelemfixes.bedrockabilities.IconPolicy.Verdict;
import static excelemfixes.bedrockabilities.IconPolicy.Zone;

/**
 * The leak matrix as an executable test table (ExcelEMFixes
 * v35, bedrock-abilities, design section 4.6): every click
 * kind against every zone, with icon facts on and off, plus
 * the drag / drop / hand-swap / interact-entity rows. This
 * suite IS the matrix for the pure layer; the rig matrix
 * drives the same rows through a real client.
 */
public final class IconPolicyTest {

    public static void run() {
        System.out.println("== IconPolicyTest ==");
        swapSlotSealed();
        ordinaryPlayUntouched();
        numberKeyAndOffhand();
        iconsOutsideHomeDeleted();
        collectToCursor();
        dragDropHandsEntity();
    }

    private static Verdict click(boolean swapped, Zone zone, ClickKind kind,
                                 int button, boolean curIcon, boolean curCursorIcon,
                                 boolean cursorMatIcon) {
        return IconPolicy.click(swapped, zone, kind, button,
                curIcon, curCursorIcon, cursorMatIcon);
    }

    private static void swapSlotSealed() {
        // While SWAPPED, ANY click on a swap slot is cancelled,
        // whatever its kind - the slot holds an icon.
        for (ClickKind kind : ClickKind.values()) {
            Check.eq(Verdict.CANCEL,
                    click(true, Zone.SWAP_SLOT, kind, -1, true, false, false),
                    "swapped click on a swap slot cancelled: " + kind);
            Check.eq(Verdict.CANCEL,
                    click(true, Zone.SWAP_SLOT, kind, -1, false, false, false),
                    "swapped click on a swap slot cancelled even without the marker read: "
                            + kind);
        }
        // An icon on the cursor poisons every click anywhere.
        for (Zone zone : Zone.values()) {
            Check.eq(Verdict.CANCEL,
                    click(true, zone, ClickKind.PLAIN, -1, false, true, false),
                    "icon on cursor cancels the click in " + zone);
            Check.eq(Verdict.CANCEL,
                    click(false, zone, ClickKind.PLAIN, -1, false, true, false),
                    "icon on cursor cancels the click while NORMAL in " + zone);
        }
    }

    private static void ordinaryPlayUntouched() {
        // A NORMAL player is never touched by the policy.
        for (Zone zone : Zone.values()) {
            for (ClickKind kind : ClickKind.values()) {
                Check.eq(Verdict.ALLOW,
                        click(false, zone, kind, -1, false, false, false),
                        "NORMAL player untouched: " + zone + " " + kind);
            }
        }
        // A SWAPPED player's real slots stay fully usable.
        for (Zone zone : new Zone[]{Zone.HOTBAR_OTHER, Zone.MAIN_ROW, Zone.CONTAINER}) {
            Check.eq(Verdict.ALLOW,
                    click(true, zone, ClickKind.PLAIN, -1, false, false, false),
                    "swapped real play allowed: " + zone);
            Check.eq(Verdict.ALLOW,
                    click(true, zone, ClickKind.SHIFT, -1, false, false, false),
                    "swapped shift-click on real stacks allowed: " + zone);
        }
    }

    private static void numberKeyAndOffhand() {
        // Number-key into slots 1-3 while swapped is cancelled
        // from every zone; into 4-9 it is ordinary play.
        for (int button = 0; button <= 2; button++) {
            Check.eq(Verdict.CANCEL,
                    click(true, Zone.MAIN_ROW, ClickKind.NUMBER_KEY, button,
                            false, false, false),
                    "number-key to slot " + (button + 1) + " cancelled while swapped");
            Check.eq(Verdict.ALLOW,
                    click(false, Zone.MAIN_ROW, ClickKind.NUMBER_KEY, button,
                            false, false, false),
                    "number-key to slot " + (button + 1) + " allowed while NORMAL");
        }
        for (int button = 3; button <= 8; button++) {
            Check.eq(Verdict.ALLOW,
                    click(true, Zone.MAIN_ROW, ClickKind.NUMBER_KEY, button,
                            false, false, false),
                    "number-key to slot " + (button + 1) + " allowed while swapped");
        }
        // Swap-offhand touching an icon is cancelled; clean swaps pass.
        Check.eq(Verdict.CANCEL,
                click(true, Zone.SWAP_SLOT, ClickKind.SWAP_OFFHAND, -1,
                        true, false, false),
                "offhand swap with an icon current cancelled");
        Check.eq(Verdict.ALLOW,
                click(true, Zone.HOTBAR_OTHER, ClickKind.SWAP_OFFHAND, -1,
                        false, false, false),
                "offhand swap between real stacks allowed while swapped");
    }

    private static void iconsOutsideHomeDeleted() {
        // An icon anywhere but a SWAPPED player's swap slot is
        // deleted on sight: another hotbar slot, a main row, a
        // container, or any slot of a NORMAL player.
        Check.eq(Verdict.DELETE_ICON,
                click(true, Zone.HOTBAR_OTHER, ClickKind.PLAIN, -1, true, false, false),
                "icon in hotbar slot 5 while swapped is deleted");
        Check.eq(Verdict.DELETE_ICON,
                click(true, Zone.MAIN_ROW, ClickKind.PLAIN, -1, true, false, false),
                "icon in a main row while swapped is deleted");
        Check.eq(Verdict.DELETE_ICON,
                click(true, Zone.CONTAINER, ClickKind.PLAIN, -1, true, false, false),
                "icon in a container while swapped is deleted");
        Check.eq(Verdict.DELETE_ICON,
                click(false, Zone.SWAP_SLOT, ClickKind.PLAIN, -1, true, false, false),
                "icon in slot 1 of a NORMAL player is deleted");
        Check.eq(Verdict.DELETE_ICON,
                click(false, Zone.CONTAINER, ClickKind.SHIFT, -1, true, false, false),
                "icon in a container of a NORMAL player is deleted");
        // ...but the icon AT HOME is cancelled, never deleted.
        Check.eq(Verdict.CANCEL,
                click(true, Zone.SWAP_SLOT, ClickKind.PLAIN, -1, true, false, false),
                "icon at home is cancelled, not deleted");
    }

    private static void collectToCursor() {
        Check.eq(Verdict.CANCEL,
                click(true, Zone.MAIN_ROW, ClickKind.DOUBLE_CLICK, -1,
                        false, false, true),
                "collect-to-cursor of an icon material cancelled while swapped");
        Check.eq(Verdict.ALLOW,
                click(true, Zone.MAIN_ROW, ClickKind.DOUBLE_CLICK, -1,
                        false, false, false),
                "collect-to-cursor of other materials allowed while swapped");
        Check.eq(Verdict.ALLOW,
                click(false, Zone.MAIN_ROW, ClickKind.DOUBLE_CLICK, -1,
                        false, false, true),
                "collect-to-cursor untouched while NORMAL");
    }

    private static void dragDropHandsEntity() {
        Check.eq(Verdict.CANCEL, IconPolicy.drag(true, true, false),
                "drag touching a swap slot cancelled");
        Check.eq(Verdict.CANCEL, IconPolicy.drag(true, false, true),
                "dragging an icon cancelled");
        Check.eq(Verdict.CANCEL, IconPolicy.drag(false, false, true),
                "dragging an icon cancelled even while NORMAL");
        Check.eq(Verdict.ALLOW, IconPolicy.drag(true, false, false),
                "drag over real slots allowed while swapped");
        Check.eq(Verdict.ALLOW, IconPolicy.drag(false, true, false),
                "drag untouched while NORMAL");

        Check.eq(Verdict.CANCEL, IconPolicy.drop(true), "dropping an icon cancelled");
        Check.eq(Verdict.ALLOW, IconPolicy.drop(false), "dropping a real item allowed");

        Check.eq(Verdict.CANCEL, IconPolicy.swapHands(true, false),
                "hand swap with an icon in the main hand cancelled");
        Check.eq(Verdict.CANCEL, IconPolicy.swapHands(false, true),
                "hand swap with an icon in the offhand cancelled");
        Check.eq(Verdict.ALLOW, IconPolicy.swapHands(false, false),
                "hand swap between real stacks allowed");

        Check.eq(Verdict.CANCEL, IconPolicy.interactEntity(true),
                "interacting with an entity while holding an icon cancelled");
        Check.eq(Verdict.ALLOW, IconPolicy.interactEntity(false),
                "interacting with a real item allowed");
    }
}
