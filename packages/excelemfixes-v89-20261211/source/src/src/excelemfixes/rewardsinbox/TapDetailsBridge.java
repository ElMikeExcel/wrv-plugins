package excelemfixes.rewardsinbox;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * The Rewards Inbox's soft link to the TapDetails plugin (v88).
 * TapDetails is a separate, standalone plugin (its own version
 * line); the inbox must work exactly as v87 did when it is absent,
 * so every call here is reflection against its public API
 * (TapDetailsAPI.show / isAvailable, TapEntry) and every failure
 * answers "not available" — the caller then falls back to the
 * shared renderer, where a list tap selects directly.
 *
 * When it IS available (a Bedrock player with TapDetails live),
 * show() hands TapDetails the entries: first tap on an entry
 * opens its detail screen with Select and Back; only Select
 * reports the entry id back here. TapDetails holds no items and
 * no claim state — the inbox still routes the claim through the
 * registry, exactly once, as in v87.
 */
public final class TapDetailsBridge {

    private TapDetailsBridge() {}

    public static final String PLUGIN_NAME = "TapDetails";
    private static final String API_CLASS = "com.winkreyes.tapdetails.TapDetailsAPI";
    private static final String ENTRY_CLASS = "com.winkreyes.tapdetails.TapEntry";

    /** True when TapDetails is installed, enabled, and can show a
     *  two-tap list to this player right now. */
    public static boolean isAvailable(Player player, Logger log) {
        try {
            Class<?> api = apiClass();
            if (api == null) return false;
            Method m = api.getMethod("isAvailable", Player.class);
            return Boolean.TRUE.equals(m.invoke(null, player));
        } catch (Throwable t) {
            if (log != null) log.fine("Rewards Inbox: TapDetails check failed: " + t);
            return false;
        }
    }

    /**
     * Shows the two-tap list. Entries come from
     * InboxMenuModel.listEntries (id / label / detail). onSelect
     * receives the chosen entry id; onCancel runs when the player
     * closes a screen without selecting.
     * @return true when the list was sent; false = caller falls back.
     */
    public static boolean show(Player player, String title,
                               List<InboxMenuModel.ListEntry> entries,
                               Consumer<String> onSelect, Runnable onCancel,
                               Logger log) {
        try {
            Class<?> api = apiClass();
            if (api == null || entries == null || entries.isEmpty()) return false;
            Class<?> entryClass = Class.forName(ENTRY_CLASS, true,
                    api.getClassLoader());
            Constructor<?> ctor = entryClass.getConstructor(
                    String.class, String.class, String.class);
            List<Object> taps = new ArrayList<>();
            for (InboxMenuModel.ListEntry e : entries) {
                taps.add(ctor.newInstance(e.id(), e.label(), e.detail()));
            }
            Method show = api.getMethod("show", Player.class, String.class,
                    List.class, Consumer.class, Runnable.class);
            Object sent = show.invoke(null, player, title, taps, onSelect, onCancel);
            return Boolean.TRUE.equals(sent);
        } catch (Throwable t) {
            if (log != null) log.warning("Rewards Inbox: TapDetails list failed, "
                    + "falling back to the normal menu: " + t);
            return false;
        }
    }

    private static Class<?> apiClass() {
        Plugin p = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        if (p == null || !p.isEnabled()) return null;
        try {
            return Class.forName(API_CLASS, true, p.getClass().getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }
}
