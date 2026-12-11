package excelemfixes.exceldrops;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.logging.Logger;

/**
 * ExcelDrops LEG 6 — Bedrock Need/Greed/Pass forms (BUILD.md leg 6).
 *
 * Bedrock (Floodgate) players do NOT use the Java chest inventory for
 * roll input. When a Bedrock player opens a chest, this class sends
 * one Cumulus SimpleForm per unresolved item: title = item display
 * name, body = item summary + current casts, three buttons in order
 * Need / Greed / Pass. A button response maps 1:1 to
 * RollResolver.Choice (see {@link #choiceForButton}) and the caller
 * feeds it through the exact same ChestState.cast path as a Java GUI
 * click (ExcelDropsModule.cast) — same eligibility, same finality,
 * same resolve trigger.
 *
 * Platform detection is Floodgate's isFloodgatePlayer(uuid) ONLY
 * (BUILD.md leg 6): Java players always get the leg-5 chest GUI,
 * Bedrock players always get forms, never a mix for the same player.
 *
 * Transport follows the house reflection pattern (BridgeForms /
 * ExcelGuildGate): Cumulus classes are reached through the
 * Geyser/Floodgate plugin classloaders by reflection, so this plugin
 * carries no compile-time Geyser, Floodgate or Cumulus dependency
 * and enables cleanly when none of them are installed.
 *
 * Fallback: if Floodgate is absent or the form send fails,
 * {@link #sendItemForm} returns false and the caller falls back to
 * the Geyser-rendered chest GUI and logs the failure — a form
 * failure never silently eats a roll window. A form closed without
 * a choice produces NO callback and therefore no cast (NOT a Pass);
 * the roll timer still resolves the item with non-casters counted
 * as Pass, per the existing core.
 */
public final class ExcelDropsBedrockForms {

    /** Button labels, in wire order: index 0/1/2 = Need/Greed/Pass. */
    public static final String[] BUTTONS = {"Need", "Greed", "Pass"};

    private ExcelDropsBedrockForms() { }

    /** Map a Cumulus button index to its roll choice (null = no cast). */
    public static RollResolver.Choice choiceForButton(int buttonId) {
        switch (buttonId) {
            case 0: return RollResolver.Choice.NEED;
            case 1: return RollResolver.Choice.GREED;
            case 2: return RollResolver.Choice.PASS;
            default: return null;
        }
    }

    /** Display name for an item key ("0-DIAMOND_SWORD" -> "DIAMOND_SWORD"). */
    public static String displayName(String itemKey) {
        int dash = itemKey.indexOf('-');
        return dash >= 0 && dash + 1 < itemKey.length() ? itemKey.substring(dash + 1) : itemKey;
    }

    /** Form title = the item's display name (BUILD.md leg 6). */
    public static String titleFor(ChestState.ChestItem item) {
        return displayName(item.itemKey);
    }

    /**
     * Form body = item summary + current casts (BUILD.md leg 6):
     * the shared status line, every cast so far by name, and the
     * viewer's own cast state.
     */
    public static String bodyFor(ChestState.ChestItem item, ChestState chest,
                                 String viewerId, Function<String, String> nameOf) {
        StringBuilder sb = new StringBuilder();
        sb.append(ExcelDropsChestGui.statusLine(item, chest.eligible.size())).append('\n');
        if (item.casts.isEmpty()) {
            sb.append("No casts yet.");
        } else {
            sb.append("Casts:");
            item.casts.forEach((pid, choice) -> sb.append('\n')
                    .append(nameOf.apply(pid)).append(": ").append(choice));
        }
        RollResolver.Choice mine = item.casts.get(viewerId);
        sb.append('\n').append(mine != null ? "Your cast: " + mine : "You have not cast on this item.");
        sb.append('\n').append("Choices are final.");
        return sb.toString();
    }

    /**
     * Platform detection: Floodgate's isFloodgatePlayer(uuid) only.
     * Any failure (Floodgate absent/disabled, API error) = false,
     * i.e. the player is treated as Java and gets the chest GUI.
     */
    public static boolean isFloodgatePlayer(UUID uuid) {
        try {
            Plugin floodgate = Bukkit.getPluginManager().getPlugin("floodgate");
            if (floodgate == null || !floodgate.isEnabled()) return false;
            ClassLoader loader = floodgate.getClass().getClassLoader();
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi",
                    true, loader);
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Object result = apiClass.getMethod("isFloodgatePlayer", UUID.class)
                    .invoke(api, uuid);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Send the Cumulus SimpleForm for ONE item. onButton receives the
     * clicked button index (map it with {@link #choiceForButton});
     * a closed form never invokes it. Returns true iff the form was
     * sent — false means the caller must fall back to the chest GUI.
     */
    public static boolean sendItemForm(Player player, ChestState chest, ChestState.ChestItem item,
                                       Function<String, String> nameOf, IntConsumer onButton,
                                       Logger log) {
        String step = "start";
        try {
            Plugin geyserPlugin = Bukkit.getPluginManager().getPlugin("Geyser-Spigot");
            if (geyserPlugin == null || !geyserPlugin.isEnabled()) return false;
            ClassLoader loader = geyserPlugin.getClass().getClassLoader();
            UUID uuid = player.getUniqueId();

            step = "GeyserApi.api()";
            Class<?> apiClass = Class.forName("org.geysermc.geyser.api.GeyserApi", true, loader);
            Object api = apiClass.getMethod("api").invoke(null);

            step = "connectionByUuid";
            Object connection = apiClass.getMethod("connectionByUuid", UUID.class).invoke(api, uuid);
            if (connection == null) return false;

            step = "SimpleForm.builder()";
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.SimpleForm", true, loader);
            Object builder = formClass.getMethod("builder").invoke(null);
            Class<?> builderClass = builder.getClass();

            step = "title/content/buttons";
            builderClass.getMethod("title", String.class).invoke(builder, titleFor(item));
            builderClass.getMethod("content", String.class)
                    .invoke(builder, bodyFor(item, chest, uuid.toString(), nameOf));
            Method buttonMethod = builderClass.getMethod("button", String.class);
            for (String b : BUTTONS) buttonMethod.invoke(builder, b);

            step = "validResultHandler";
            Class<?> responseClass = Class.forName(
                    "org.geysermc.cumulus.response.SimpleFormResponse", true, loader);
            Class<?> biConsumerClass = Class.forName("java.util.function.BiConsumer", true, loader);
            Object handler = Proxy.newProxyInstance(loader,
                    new Class<?>[]{biConsumerClass},
                    (proxy, method, methodArgs) -> {
                        if (method.getName().equals("accept") && methodArgs.length == 2) {
                            Object response = methodArgs[1];
                            int id = (int) responseClass.getMethod("clickedButtonId").invoke(response);
                            onButton.accept(id);
                        }
                        return null;
                    });
            Method vrh = findHandler(builderClass, "validResultHandler", handler);
            if (vrh == null) {
                log.warning("[ExcelDrops] bedrock form: no compatible validResultHandler (SimpleForm)");
                return false;
            }
            vrh.invoke(builder, handler);

            step = "build+send";
            Object form = builderClass.getMethod("build").invoke(builder);
            Method sendForm = findSendForm(connection.getClass(), form.getClass());
            if (sendForm == null) {
                log.warning("[ExcelDrops] bedrock form: no compatible sendForm (SimpleForm)");
                return false;
            }
            return (boolean) sendForm.invoke(connection, form);
        } catch (Exception e) {
            log.warning("[ExcelDrops] bedrock form for " + item.itemKey + " failed at ["
                    + step + "]: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    private static Method findHandler(Class<?> builderClass, String name, Object handler) {
        for (Method m : builderClass.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 1) {
                Class<?> pt = m.getParameterTypes()[0];
                if (pt.isAssignableFrom(handler.getClass())) return m;
            }
        }
        return null;
    }

    private static Method findSendForm(Class<?> connectionClass, Class<?> formClass) {
        for (Method m : connectionClass.getMethods()) {
            if (m.getName().equals("sendForm") && m.getParameterCount() == 1) {
                Class<?> pt = m.getParameterTypes()[0];
                if (pt.isAssignableFrom(formClass)) return m;
            }
        }
        return null;
    }
}
