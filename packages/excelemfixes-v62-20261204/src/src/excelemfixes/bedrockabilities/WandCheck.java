package excelemfixes.bedrockabilities;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Magic wand identification for the hotbar swap's yield
 * rule (ExcelEMFixes v35, bedrock-abilities, design I13):
 * if a player activates a Magic wand while SWAPPED, two
 * inventory-owning systems would fight over the hotbar -
 * Magic stores its own restoreInventory and can write it
 * back over our icons. The swap therefore disengages
 * first whenever the held item becomes a wand; ours can
 * re-engage with one toggle, and Magic's session may be
 * mid-cast.
 *
 * The identity test is Magic's own: Wand.isWand(item) -
 * the item carries the root NBT tag "wand" (Wand.WAND_KEY,
 * Magic source wand/Wand.java). It is called reflectively
 * through the Magic plugin's own classloader, presence-
 * guarded like every other cross-plugin reach in this
 * module: no Magic plugin, no wands, the check is false.
 * The class names no Magic type at compile time.
 */
final class WandCheck {

    private WandCheck() {}

    private static Method isWandMethod;
    private static boolean resolved;

    /** True when the stack is a Magic wand. Never throws. */
    static boolean isWand(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return false;
        }
        try {
            Method method = resolve();
            if (method == null) {
                return false;
            }
            return Boolean.TRUE.equals(method.invoke(null, stack));
        } catch (Throwable t) {
            return false;
        }
    }

    private static Method resolve() {
        if (resolved) {
            return isWandMethod;
        }
        resolved = true;
        try {
            Plugin magic = Bukkit.getPluginManager().getPlugin("Magic");
            if (magic == null || !magic.isEnabled()) {
                return null;
            }
            Class<?> wandClass = Class.forName("com.elmakers.mine.bukkit.wand.Wand",
                    true, magic.getClass().getClassLoader());
            isWandMethod = wandClass.getMethod("isWand", ItemStack.class);
            return isWandMethod;
        } catch (Throwable t) {
            return null;
        }
    }
}
