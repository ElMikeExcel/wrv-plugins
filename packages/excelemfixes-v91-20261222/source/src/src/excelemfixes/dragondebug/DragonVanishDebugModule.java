package excelemfixes.dragondebug;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.function.Function;

/**
 * Module dragon-vanish-debug: DEBUG BUILD, mirror-only
 * instrumentation for the Binder of Worlds dragon that sometimes
 * vanishes at its perch with no killing hit while EliteMobs still
 * records a death (BRIEF-DRAGONDEBUG-001).
 *
 * Part 1, the perch watch: a repeating task (every
 * watch-interval-ticks) writes one WATCH line per EnderDragon in every
 * loaded world. Each line has the Bukkit phase, Bukkit and EM health,
 * the position and the world's DragonBattle state.
 *
 * Part 2, the removal trace, all at MONITOR priority:
 * - EliteMobRemoveEvent (with its RemovalReason) and
 *   EliteMobDeathEvent, scoped to dragons and the boss family under
 *   test.
 * - Bukkit EntityDeathEvent and EntityRemoveEvent (with its Cause),
 *   for EnderDragons only.
 *
 * OBSERVABILITY ONLY: reads only. It never changes an entity, a world
 * or an event. A source-guard test asserts this.
 *
 * OFF BY DEFAULT: the toggle defaults to false (enabledByDefault), and
 * the module also stays inert when its config section is missing.
 * No commands, no permissions, no data files.
 */
public final class DragonVanishDebugModule implements FixModule {

    public static final String ID = "dragon-vanish-debug";

    private ModuleContext ctx;
    private volatile DragonDebugSettings settings = DragonDebugSettings.defaults();
    private BukkitTask watchTask;
    private BukkitDragonListener bukkitListener;
    private EmDragonListener emListener;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Dragon Vanish Debug";
    }

    @Override
    public boolean enabledByDefault() {
        return DragonDebugSettings.DEFAULT_ENABLED;
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        settings = loadSettings();
        start();
    }

    @Override
    public void onDisable() {
        stop();
    }

    @Override
    public void reload() {
        stop();
        settings = loadSettings();
        start();
    }

    private void start() {
        DragonDebugSettings s = settings;
        if (!s.enabled()) {
            ctx.logger().info("Dragon Vanish Debug: INERT (modules." + ID + ".enabled is not true)");
            return;
        }
        Function<Entity, String> emHealth = e -> DragonDebugLines.UNAVAILABLE + "(EliteMobs-absent)";
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        boolean hooked = false;
        if (em != null && em.isEnabled()) {
            // Only now is EmDragonListener loaded: it is the single class
            // here that references EliteMobs API types.
            emListener = new EmDragonListener(() -> settings, ctx.logger());
            Bukkit.getPluginManager().registerEvents(emListener, ctx.plugin());
            emHealth = EmDragonListener::emHealth;
            hooked = true;
        }
        bukkitListener = new BukkitDragonListener(ctx.logger());
        Bukkit.getPluginManager().registerEvents(bukkitListener, ctx.plugin());
        watchTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(),
                new DragonWatchTask(ctx.logger(), emHealth), s.watchIntervalTicks(), s.watchIntervalTicks());
        ctx.logger().info(DragonDebugLines.bootLine(s.watchIntervalTicks()));
        ctx.logger().info(DragonDebugLines.TAG + " scope-filename-contains=\"" + s.scopeFilenameContains()
                + "\", EliteMobs " + (hooked ? "hooked (EM_REMOVE/EM_DEATH active)" : "NOT found - EM lines off"));
    }

    private void stop() {
        if (watchTask != null) {
            watchTask.cancel();
            watchTask = null;
        }
        if (emListener != null) {
            HandlerList.unregisterAll(emListener);
            emListener = null;
        }
        if (bukkitListener != null) {
            HandlerList.unregisterAll(bukkitListener);
            bukkitListener = null;
        }
    }

    private DragonDebugSettings loadSettings() {
        ConfigurationSection sec = ctx.moduleConfig();
        if (sec == null) return DragonDebugSettings.defaults();
        Boolean enabled = sec.contains("enabled") ? sec.getBoolean("enabled") : null;
        Integer interval = sec.contains("watch-interval-ticks")
                ? sec.getInt("watch-interval-ticks", DragonDebugSettings.DEFAULT_WATCH_INTERVAL_TICKS) : null;
        String scope = sec.contains("scope-filename-contains") ? sec.getString("scope-filename-contains") : null;
        if (interval != null && interval < 1) {
            ctx.logger().warning("Dragon Vanish Debug: watch-interval-ticks " + sec.get("watch-interval-ticks")
                    + " is below 1; using 1");
        }
        return DragonDebugSettings.of(enabled, interval, scope);
    }
}
