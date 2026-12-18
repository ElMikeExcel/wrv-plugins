package excelemfixes.bedrockabilities;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Guarded ExcelDowned Raise Ally confirm bridge
 * (ExcelEMFixes v47, bedrock-abilities): the Ability Inputs
 * screen's Raise Ally confirm row reads and writes the
 * player's preference through ExcelDowned's public API
 * (com.winkreyes.exceldowned.ExcelDownedAPI, 1.0.7:
 * raiseConfirmEnabled / setRaiseConfirm), reflectively
 * through ExcelDowned's own classloader - exactly the
 * DownedCheck pattern.
 *
 * WHY NOT THE FILE: ExcelDowned's RevivePrefs store loads
 * revive-prefs.yml into memory at enable and rewrites the
 * whole file on every save, so a second plugin writing the
 * file directly would be silently overwritten and its reads
 * would go stale. The API delegates to that one in-memory
 * store (plugins/ExcelDowned/revive-prefs.yml,
 * prefs.<uuid>.confirm) - the single source of truth the
 * /raiseally confirm command also uses, so command and menu
 * can never disagree. There is deliberately no second prefs
 * store in this pack.
 *
 * Fail-soft: ExcelDowned absent, disabled, pre-1.0.7 (no
 * bridge methods), or erroring reads as UNAVAILABLE - the
 * settings row says so and no write is attempted.
 */
final class RaiseConfirmBridge {

    private static Method enabledMethod;
    private static Method setMethod;
    private static boolean resolved;

    private RaiseConfirmBridge() {
    }

    /** True when the bridge doors answered (ExcelDowned 1.0.7+ live). */
    static boolean available() {
        return resolve() != null;
    }

    /**
     * The player's effective Raise Ally confirm state (saved
     * choice wins, else ExcelDowned's server default, shipped
     * ON). Null when the bridge is unavailable.
     */
    static Boolean confirmEnabled(UUID playerId) {
        try {
            Method m = resolve();
            if (m == null) {
                return null;
            }
            Object result = m.invoke(null, playerId);
            return result instanceof Boolean b ? b : null;
        } catch (Throwable failure) {
            return null;
        }
    }

    /**
     * Saves the player's choice through ExcelDowned's store.
     * False when the bridge is unavailable or the save was
     * refused - nothing changed.
     */
    static boolean setConfirm(UUID playerId, boolean confirm) {
        try {
            if (resolve() == null || setMethod == null) {
                return false;
            }
            Object result = setMethod.invoke(null, playerId, confirm);
            return Boolean.TRUE.equals(result);
        } catch (Throwable failure) {
            return false;
        }
    }

    private static synchronized Method resolve() {
        if (resolved) {
            return enabledMethod;
        }
        try {
            Plugin plugin = Bukkit.getPluginManager()
                    .getPlugin("ExcelDowned");
            if (plugin == null || !plugin.isEnabled()) {
                return null;
            }
            Class<?> api = Class.forName(
                    "com.winkreyes.exceldowned.ExcelDownedAPI",
                    true, plugin.getClass().getClassLoader());
            enabledMethod = api.getMethod("raiseConfirmEnabled", UUID.class);
            setMethod = api.getMethod("setRaiseConfirm", UUID.class, boolean.class);
            resolved = true;
        } catch (Throwable failure) {
            enabledMethod = null;
            setMethod = null;
        }
        return enabledMethod;
    }
}
