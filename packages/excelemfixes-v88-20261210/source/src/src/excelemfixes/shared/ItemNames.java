package excelemfixes.shared;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Base64;
import java.util.Locale;

/**
 * Plain, everyday item names for player text (v87, Rewards Inbox):
 * an item's own display name when it has one (EliteMobs gear is
 * always named), otherwise its material written the way a player
 * says it — "DIAMOND_SWORD" becomes "Diamond Sword". The material
 * and key helpers are pure; only {@link #of(ItemStack)} and
 * {@link #ofSerialized(String)} touch Bukkit.
 */
public final class ItemNames {

    private ItemNames() {}

    /** "DIAMOND_SWORD" -> "Diamond Sword". */
    public static String prettyMaterial(String material) {
        if (material == null || material.isBlank()) return "Item";
        String[] words = material.trim().toLowerCase(Locale.ROOT).split("[_\\s]+");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.length() == 0 ? "Item" : out.toString();
    }

    /** The material part of an ExcelDrops item key ("0-DIAMOND_SWORD" -> "DIAMOND_SWORD"). */
    public static String materialOfKey(String itemKey) {
        if (itemKey == null) return "";
        int dash = itemKey.indexOf('-');
        String m = dash >= 0 ? itemKey.substring(dash + 1) : itemKey;
        return m.trim();
    }

    /** The item's display name (colors stripped) or its pretty material. */
    public static String of(ItemStack stack) {
        if (stack == null) return "Item";
        ItemMeta meta = stack.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            String plain = TextUtil.plain(
                    PlainTextComponentSerializer.plainText().serialize(meta.displayName()));
            if (!plain.isBlank()) return withAmount(plain, stack.getAmount());
        }
        return withAmount(prettyMaterial(stack.getType().name()), stack.getAmount());
    }

    /** Name of a Base64 Bukkit-serialized stack, or null when it cannot be read. */
    public static String ofSerialized(String base64) {
        ItemStack stack = stackOf(base64);
        return stack == null ? null : of(stack);
    }

    /** Material of a Base64 Bukkit-serialized stack, or null. */
    public static String materialOfSerialized(String base64) {
        ItemStack stack = stackOf(base64);
        return stack == null ? null : stack.getType().name();
    }

    private static ItemStack stackOf(String base64) {
        if (base64 == null || base64.isBlank()) return null;
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(base64));
        } catch (Throwable t) {
            return null;
        }
    }

    static String withAmount(String name, int amount) {
        return amount > 1 ? name + " x" + amount : name;
    }
}
