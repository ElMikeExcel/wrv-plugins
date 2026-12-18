package excelemfixes.gearsets.vault;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.logging.Logger;

/**
 * Bedrock rendering for the Vault selection box: a Cumulus
 * SimpleForm sent by reflection through Geyser, following the
 * bedrock-abilities BridgeForms pattern (no compile-time Geyser
 * dependency; fail-soft - a false return lets the caller fall
 * back to the chat listing). The form carries exactly the
 * VaultMenuModel rows the Java chest GUI shows.
 */
public final class VaultForms {

    private VaultForms() {}

    /** True when the player is connected via Bedrock (Floodgate or Geyser). */
    public static boolean isBedrockPlayer(Player player) {
        try {
            Plugin floodgate = Bukkit.getPluginManager().getPlugin("floodgate");
            if (floodgate != null && floodgate.isEnabled()) {
                ClassLoader loader = floodgate.getClass().getClassLoader();
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi",
                        true, loader);
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Object result = apiClass.getMethod("isFloodgatePlayer", UUID.class)
                        .invoke(api, player.getUniqueId());
                if (Boolean.TRUE.equals(result)) return true;
            }
        } catch (Throwable ignored) {
            // fall through to the Geyser check
        }
        try {
            Plugin geyser = Bukkit.getPluginManager().getPlugin("Geyser-Spigot");
            if (geyser == null || !geyser.isEnabled()) return false;
            ClassLoader loader = geyser.getClass().getClassLoader();
            Class<?> apiClass = Class.forName("org.geysermc.geyser.api.GeyserApi", true, loader);
            Object api = apiClass.getMethod("api").invoke(null);
            Object result = apiClass.getMethod("isBedrockPlayer", UUID.class)
                    .invoke(api, player.getUniqueId());
            return Boolean.TRUE.equals(result);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Send a SimpleForm with the given title, content and button labels. */
    public static boolean sendForm(Player player, String title, String content,
                                   List<String> buttons, IntConsumer onSelect, Logger log) {
        String step = "start";
        try {
            Plugin geyserPlugin = Bukkit.getPluginManager().getPlugin("Geyser-Spigot");
            if (geyserPlugin == null || !geyserPlugin.isEnabled()) return false;
            ClassLoader loader = geyserPlugin.getClass().getClassLoader();
            step = "GeyserApi.api()";
            Class<?> apiClass = Class.forName("org.geysermc.geyser.api.GeyserApi", true, loader);
            Object api = apiClass.getMethod("api").invoke(null);
            step = "connectionByUuid";
            Object connection = apiClass.getMethod("connectionByUuid", UUID.class)
                    .invoke(api, player.getUniqueId());
            if (connection == null) return false;
            step = "SimpleForm.builder()";
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.SimpleForm", true, loader);
            Object builder = formClass.getMethod("builder").invoke(null);
            Class<?> builderClass = builder.getClass();
            step = "title/content/buttons";
            builderClass.getMethod("title", String.class).invoke(builder, title);
            builderClass.getMethod("content", String.class).invoke(builder, content);
            Method buttonMethod = builderClass.getMethod("button", String.class);
            for (String b : buttons) buttonMethod.invoke(builder, b);
            step = "validResultHandler";
            Class<?> responseClass = Class.forName(
                    "org.geysermc.cumulus.response.SimpleFormResponse", true, loader);
            Class<?> biConsumerClass = Class.forName("java.util.function.BiConsumer", true, loader);
            Object handler = Proxy.newProxyInstance(loader, new Class<?>[]{biConsumerClass},
                    (proxy, method, methodArgs) -> {
                        if (method.getName().equals("accept") && methodArgs != null
                                && methodArgs.length == 2) {
                            Object response = methodArgs[1];
                            int id = (int) responseClass.getMethod("clickedButtonId").invoke(response);
                            onSelect.accept(id);
                        }
                        return null;
                    });
            Method vrh = null;
            for (Method m : builderClass.getMethods()) {
                if (m.getName().equals("validResultHandler") && m.getParameterCount() == 1
                        && m.getParameterTypes()[0].isAssignableFrom(handler.getClass())) {
                    vrh = m;
                    break;
                }
            }
            if (vrh == null) return false;
            vrh.invoke(builder, handler);
            step = "build+send";
            Object form = builderClass.getMethod("build").invoke(builder);
            for (Method m : connection.getClass().getMethods()) {
                if (m.getName().equals("sendForm") && m.getParameterCount() == 1
                        && m.getParameterTypes()[0].isAssignableFrom(form.getClass())) {
                    return (boolean) m.invoke(connection, form);
                }
            }
            return false;
        } catch (Throwable e) {
            log.warning("Vault form '" + title + "' failed at [" + step + "]: "
                    + e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }
}
