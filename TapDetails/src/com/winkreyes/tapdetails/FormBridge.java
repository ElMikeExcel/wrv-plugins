package com.winkreyes.tapdetails;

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
 * Bedrock detection + Cumulus SimpleForm transport by reflection through the
 * Geyser/Floodgate plugins' own classloaders (house pattern, same as
 * ExcelEMFixes' BridgeForms). No compile-time Geyser/Floodgate/Cumulus
 * dependency; every failure returns false so callers fall back cleanly.
 */
final class FormBridge {

    private FormBridge() {}

    static boolean isBedrockPlayer(Player player) {
        return isBedrockViaFloodgate(player) || isBedrockViaGeyser(player);
    }

    private static boolean isBedrockViaFloodgate(Player player) {
        try {
            Plugin fg = Bukkit.getPluginManager().getPlugin("floodgate");
            if (fg == null || !fg.isEnabled()) return false;
            ClassLoader cl = fg.getClass().getClassLoader();
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi", true, cl);
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Object r = apiClass.getMethod("isFloodgatePlayer", UUID.class).invoke(api, player.getUniqueId());
            return Boolean.TRUE.equals(r);
        } catch (Exception e) { return false; }
    }

    private static boolean isBedrockViaGeyser(Player player) {
        try {
            Plugin g = Bukkit.getPluginManager().getPlugin("Geyser-Spigot");
            if (g == null || !g.isEnabled()) return false;
            ClassLoader cl = g.getClass().getClassLoader();
            Class<?> apiClass = Class.forName("org.geysermc.geyser.api.GeyserApi", true, cl);
            Object api = apiClass.getMethod("api").invoke(null);
            Object r = apiClass.getMethod("isBedrockPlayer", UUID.class).invoke(api, player.getUniqueId());
            return Boolean.TRUE.equals(r);
        } catch (Exception e) { return false; }
    }

    /** Sends a Cumulus SimpleForm. onSelect gets the clicked button index; a closed form never calls it. */
    static boolean sendForm(Player player, String title, String content, List<String> buttons,
                            IntConsumer onSelect, Runnable onClose, Logger log) {
        String step = "start";
        try {
            Plugin geyser = Bukkit.getPluginManager().getPlugin("Geyser-Spigot");
            if (geyser == null || !geyser.isEnabled()) return false;
            ClassLoader cl = geyser.getClass().getClassLoader();

            step = "GeyserApi.api()";
            Class<?> apiClass = Class.forName("org.geysermc.geyser.api.GeyserApi", true, cl);
            Object api = apiClass.getMethod("api").invoke(null);

            step = "connectionByUuid";
            Object connection = apiClass.getMethod("connectionByUuid", UUID.class).invoke(api, player.getUniqueId());
            if (connection == null) return false;

            step = "SimpleForm.builder()";
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.SimpleForm", true, cl);
            Object builder = formClass.getMethod("builder").invoke(null);
            Class<?> bc = builder.getClass();

            step = "title/content/buttons";
            bc.getMethod("title", String.class).invoke(builder, title);
            bc.getMethod("content", String.class).invoke(builder, content == null ? "" : content);
            Method buttonMethod = bc.getMethod("button", String.class);
            for (String b : buttons) buttonMethod.invoke(builder, b);

            step = "validResultHandler";
            Class<?> responseClass = Class.forName("org.geysermc.cumulus.response.SimpleFormResponse", true, cl);
            Class<?> biConsumerClass = Class.forName("java.util.function.BiConsumer", true, cl);
            Object handler = Proxy.newProxyInstance(cl, new Class<?>[]{biConsumerClass},
                (proxy, method, args) -> {
                    if (method.getName().equals("accept") && args != null && args.length == 2 && args[1] != null) {
                        int id = (int) responseClass.getMethod("clickedButtonId").invoke(args[1]);
                        onSelect.accept(id);
                    }
                    return null;
                });
            Method vrh = findMethod(bc, "validResultHandler", handler);
            if (vrh == null) { log.warning("TapDetails: no compatible validResultHandler"); return false; }
            vrh.invoke(builder, handler);

            // closed/invalid handler if the builder offers one (best effort).
            try {
                Object closeHandler = Proxy.newProxyInstance(cl, new Class<?>[]{biConsumerClass},
                    (proxy, method, args) -> { if (method.getName().equals("accept")) onClose.run(); return null; });
                Method ch = findMethod(bc, "closedOrInvalidResultHandler", closeHandler);
                if (ch != null) ch.invoke(builder, closeHandler);
            } catch (Exception ignored) { /* close callback is optional */ }

            step = "build+send";
            Object form = bc.getMethod("build").invoke(builder);
            Method send = findSendForm(connection.getClass(), form.getClass());
            if (send == null) { log.warning("TapDetails: no compatible sendForm"); return false; }
            return (boolean) send.invoke(connection, form);
        } catch (Exception e) {
            log.warning("TapDetails: form '" + title + "' failed at [" + step + "]: "
                + e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    private static Method findMethod(Class<?> type, String name, Object handler) {
        for (Method m : type.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 1
                && m.getParameterTypes()[0].isInstance(handler)) return m;
        }
        // Fall back: any single-arg method of that name whose param accepts the proxy.
        for (Method m : type.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 1) {
                try { m.getParameterTypes()[0].cast(handler); return m; } catch (Exception ignored) {}
                if (m.getParameterTypes()[0].isInterface()) return m;
            }
        }
        return null;
    }

    private static Method findSendForm(Class<?> connType, Class<?> formType) {
        for (Method m : connType.getMethods()) {
            if (m.getName().equals("sendForm") && m.getParameterCount() == 1
                && m.getParameterTypes()[0].isAssignableFrom(formType)) return m;
        }
        return null;
    }
}
