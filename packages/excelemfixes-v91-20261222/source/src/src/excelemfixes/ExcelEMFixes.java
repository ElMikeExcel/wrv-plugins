package excelemfixes;

import excelemfixes.rewardguard.RewardGuardModule;
import excelemfixes.shared.MenuRenderer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * ExcelEMFixes — the standing home for community workarounds to
 * EliteMobs defects (the local half
 * of PATCH OURS FIRST, UPSTREAM SECOND). EM's own code and files
 * are never edited; each workaround lives in its own module package
 * and can be toggled off independently.
 *
 * The core owns exactly three things: the shared menu renderer
 * (Java chest GUI + Bedrock Cumulus forms, one content model), the
 * module lifecycle driven by config toggles
 * (modules.<id>.enabled), and dynamic command registration so a
 * disabled module's commands do not exist. Modules:
 *   quest-destinations (/questwhere) — destinations for quests
 *     whose EliteMobs tracker shows none (upstream issue #241:
 *     the tracker never loads an instanced boss's spawn locations,
 *     so instanced-boss quests render blank).
 *
 * The only command declared in plugin.yml is /emfixes itself
 * (status/reload). Module commands are registered at runtime.
 */
public class ExcelEMFixes extends JavaPlugin implements CommandExecutor {

    public static final String VERSION = "v91";

    private MenuRenderer renderer;
    private final Map<String, FixModule> enabledModules =
            new LinkedHashMap<>();
    private final Map<String, List<PluginCommand>> moduleCommands =
            new HashMap<>();
    private final Map<String, Ctx> contexts = new HashMap<>();

    /** Per-module ModuleContext implementation. */
    private final class Ctx implements ModuleContext {
        private final FixModule module;

        Ctx(FixModule module) {
            this.module = module;
        }

        @Override
        public JavaPlugin plugin() {
            return ExcelEMFixes.this;
        }

        @Override
        public java.util.logging.Logger logger() {
            return getLogger();
        }

        @Override
        public MenuRenderer renderer() {
            return renderer;
        }

        @Override
        public ConfigurationSection moduleConfig() {
            return getConfig().getConfigurationSection(
                    "modules." + module.id());
        }

        @Override
        public void registerCommand(String name, List<String> aliases,
                                    String usage, CommandExecutor executor) {
            PluginCommand cmd = newPluginCommand(name);
            if (aliases != null && !aliases.isEmpty()) {
                cmd.setAliases(new ArrayList<>(aliases));
            }
            if (usage != null) cmd.setUsage(usage);
            cmd.setExecutor(executor);
            Bukkit.getCommandMap().register("excelemfixes", cmd);
            moduleCommands.computeIfAbsent(module.id(),
                    k -> new ArrayList<>()).add(cmd);
        }
    }

    private PluginCommand newPluginCommand(String name) {
        try {
            Constructor<PluginCommand> ctor =
                    PluginCommand.class.getDeclaredConstructor(
                            String.class, org.bukkit.plugin.Plugin.class);
            ctor.setAccessible(true);
            return ctor.newInstance(name, this);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "cannot create dynamic command " + name, e);
        }
    }

    private void unregisterModuleCommands(String moduleId) {
        List<PluginCommand> cmds = moduleCommands.remove(moduleId);
        if (cmds == null || cmds.isEmpty()) return;
        try {
            Field known = SimpleCommandMap.class
                    .getDeclaredField("knownCommands");
            known.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, Command> knownCommands =
                    (Map<String, Command>) known.get(Bukkit.getCommandMap());
            for (PluginCommand cmd : cmds) {
                knownCommands.remove(cmd.getName());
                for (String alias : cmd.getAliases()) {
                    knownCommands.remove(alias);
                }
                cmd.unregister(Bukkit.getCommandMap());
            }
        } catch (ReflectiveOperationException e) {
            getLogger().log(Level.WARNING,
                    "command unregister cleanup failed for " + moduleId, e);
        }
    }

    // ------------------------------------------------------------ lifecycle

    @Override
    public void onEnable() {
        saveDefaultConfig();
        renderer = new MenuRenderer(this);
        Bukkit.getPluginManager().registerEvents(renderer, this);
        PluginCommand core = getCommand("emfixes");
        if (core != null) core.setExecutor(this);
        syncModules();
        getLogger().info("ExcelEMFixes " + VERSION + " ready — modules: "
                + enabledModules.keySet());
    }

    @Override
    public void onDisable() {
        for (String id : new ArrayList<>(enabledModules.keySet())) {
            disableModule(id);
        }
    }

    /** Enables/disables modules to match the config toggles. */
    private void syncModules() {
        for (FixModule module : ModuleRegistry.all()) {
            boolean want = getConfig().getBoolean(
                    "modules." + module.id() + ".enabled", module.enabledByDefault());
            boolean have = enabledModules.containsKey(module.id());
            if (want && !have) {
                enableModule(module);
            } else if (!want && have) {
                disableModule(module.id());
            } else if (want) {
                // Reload the ENABLED instance, not the fresh registry
                // instance: ModuleRegistry.all() constructs new modules
                // on every call, and a fresh instance never had
                // onEnable(ctx) called on it, so its ctx is null and
                // any reload() that reads its config NPEs (0.7.1 fix).
                FixModule enabled = enabledModules.get(module.id());
                try {
                    enabled.reload();
                } catch (Throwable t) {
                    getLogger().log(Level.WARNING,
                            "module " + module.id() + " reload failed", t);
                }
            }
        }
    }

    private void enableModule(FixModule module) {
        Ctx ctx = new Ctx(module);
        contexts.put(module.id(), ctx);
        try {
            module.onEnable(ctx);
            enabledModules.put(module.id(), module);
            getLogger().info("module enabled: " + module.displayName()
                    + " (" + module.id() + ")");
        } catch (Throwable t) {
            unregisterModuleCommands(module.id());
            contexts.remove(module.id());
            getLogger().log(Level.SEVERE,
                    "module " + module.id() + " failed to enable", t);
        }
    }

    private void disableModule(String moduleId) {
        FixModule module = enabledModules.remove(moduleId);
        if (module == null) return;
        try {
            module.onDisable();
        } catch (Throwable t) {
            getLogger().log(Level.WARNING,
                    "module " + moduleId + " disable failed", t);
        }
        unregisterModuleCommands(moduleId);
        contexts.remove(moduleId);
        getLogger().info("module disabled: " + moduleId);
    }

    // ------------------------------------------------------------- /emfixes

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("excelemfixes.admin")) {
                sender.sendMessage("§cYou do not have permission to reload ExcelEMFixes.");
                return true;
            }
            reloadConfig();
            syncModules();
            sender.sendMessage("§aExcelEMFixes reloaded. Modules: "
                    + enabledModules.keySet());
            return true;
        }
        sender.sendMessage("§eExcelEMFixes " + VERSION
                + " — modules: " + enabledModules.keySet());
        return true;
    }

    /** Test/rig hook: ids of the currently enabled modules. */
    public java.util.Set<String> enabledModuleIds() {
        return java.util.Collections.unmodifiableSet(enabledModules.keySet());
    }

    /** Test/rig hook: the shared renderer. */
    public MenuRenderer renderer() {
        return renderer;
    }

    /** Test/rig hook: an enabled module instance by id, or null. */
    public FixModule module(String id) {
        return enabledModules.get(id);
    }

    // ---- Cross-plugin fall-classification service (fold rebind) ----
    //
    // The standalone ExcelRewardGuard plugin carried two public API
    // methods on its main class - isFallSoftened(LivingEntity) and
    // farmFallDamagePercent() - which ExcelMakersMark binds
    // reflectively for its milestone fall classification. The v59
    // fold retired the standalone, so from v64 the pack's main class
    // carries the same two methods with the standalone's exact
    // signatures and semantics, delegating to the enabled
    // reward-guard module (P-MAKERSMARK-FALLCLASS-20261204: without
    // this hand-off MakersMark's lookup found no service and its
    // milestone fall classification was UNAVAILABLE, Dec 4, 2026).
    // When the reward-guard module is not enabled there is no
    // service to delegate to: both methods throw
    // IllegalStateException, which a reflective consumer reads as
    // "dependency unavailable", exactly as a missing standalone
    // plugin read before the fold.

    /** The reward-guard module instance, or a thrown unavailable. */
    private RewardGuardModule rewardGuardService() {
        FixModule module = enabledModules.get("reward-guard");
        if (module instanceof RewardGuardModule guard) return guard;
        throw new IllegalStateException("reward-guard module is not enabled");
    }

    /** True when the entity's cumulative fall damage reaches the configured farm threshold (see RewardGuardModule). */
    public boolean isFallSoftened(LivingEntity entity) {
        return rewardGuardService().isFallSoftened(entity);
    }

    /** The configured fall-softening threshold (0-100): cumulative fall damage, as a percent of max health, at which a kill counts as farmed. */
    public int farmFallDamagePercent() {
        return rewardGuardService().farmFallDamagePercent();
    }
}
