package excelemfixes.bedrockabilities;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Guarded ExcelDowned state read (ExcelEMFixes v35,
 * bedrock-abilities hotbar swap). ExcelDowned is Mike's
 * own companion plugin and stays a soft neighbour: this
 * seam calls its public API
 * (com.winkreyes.exceldowned.ExcelDownedAPI.isDowned)
 * reflectively through ExcelDowned's own classloader,
 * exactly the WandCheck pattern for Magic. Absent,
 * disabled or erroring ExcelDowned reads as "not
 * downed" - the swap then behaves as it does on any
 * server without the plugin, and EliteMobs' own
 * fire-time behaviour is the backstop.
 */
final class DownedCheck {

    private static Method isDowned;
    private static boolean resolved;

    private DownedCheck() {
    }

    static boolean isDowned(Player player) {
        try {
            Method method = method();
            if (method == null) {
                return false;
            }
            Object result = method.invoke(null, player);
            return Boolean.TRUE.equals(result);
        } catch (Throwable failure) {
            // A neighbour misbehaving must never break the
            // swap's own paths; read as not downed.
            return false;
        }
    }

    private static synchronized Method method() {
        if (resolved) {
            return isDowned;
        }
        resolved = true;
        try {
            Plugin plugin = Bukkit.getPluginManager()
                    .getPlugin("ExcelDowned");
            if (plugin == null || !plugin.isEnabled()) {
                return null;
            }
            Class<?> api = Class.forName(
                    "com.winkreyes.exceldowned.ExcelDownedAPI",
                    true, plugin.getClass().getClassLoader());
            isDowned = api.getMethod("isDowned", Player.class);
        } catch (Throwable failure) {
            isDowned = null;
        }
        return isDowned;
    }
}
