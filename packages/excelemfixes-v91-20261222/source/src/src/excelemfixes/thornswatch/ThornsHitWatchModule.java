package excelemfixes.thornswatch;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;

/**
 * Module thorns-hit-watch (v91): logs every damage event against
 * elites with its amount, so one instrumented reproduction names the
 * event and the damage that enters EliteMobs' dragon DYING branch
 * (EliteMobDamagedByPlayerEventFilter.onEliteMobAttacked:
 * livingEntity.getHealth() - damage < 1.0). BRIEF-THORNSWATCH-001.
 *
 * - Layer A: EliteMobDamagedByPlayerEvent (the damage EliteMobs reads
 *   back for the DYING check), MONITOR.
 * - Layer B: Bukkit EntityDamageByEntityEvent / EntityDamageEvent
 *   against tracked elites (DamageCause, base/damage/final), MONITOR.
 * - THORNS-cause events are logged under every scope.
 * - A DYING_ENTRY line marks any single event whose damage meets the
 *   DYING-branch condition against the tracked HP read at that event.
 *
 * OBSERVABILITY ONLY: reads only. It never changes, cancels or re-fires
 * an event, and never sets damage, health or phase. A source-guard test
 * asserts this.
 *
 * OFF BY DEFAULT: the toggle defaults to false (enabledByDefault), and
 * the module also stays inert when its config section is missing.
 * No commands, no permissions, no data files.
 */
public final class ThornsHitWatchModule implements FixModule {

    public static final String ID = "thorns-hit-watch";

    private ModuleContext ctx;
    private volatile ThornsWatchSettings settings = ThornsWatchSettings.defaults();
    private ThornsHitListener listener;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Thorns Hit Watch";
    }

    @Override
    public boolean enabledByDefault() {
        return ThornsWatchSettings.DEFAULT_ENABLED;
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
        ThornsWatchSettings s = settings;
        if (!s.enabled()) {
            ctx.logger().info("Thorns Hit Watch: INERT (modules." + ID + ".enabled is not true)");
            return;
        }
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (em == null || !em.isEnabled()) {
            ctx.logger().info(ThornsWatchLines.inertNoEliteMobsLine());
            return;
        }
        // Only now is ThornsHitListener loaded: it is the single class
        // here that references EliteMobs API types.
        listener = new ThornsHitListener(() -> settings, ctx.logger());
        Bukkit.getPluginManager().registerEvents(listener, ctx.plugin());
        ctx.logger().info(ThornsWatchLines.bootLine(s.scope()));
    }

    private void stop() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
    }

    private ThornsWatchSettings loadSettings() {
        ConfigurationSection sec = ctx.moduleConfig();
        if (sec == null) return ThornsWatchSettings.defaults();
        Boolean enabled = sec.contains("enabled") ? sec.getBoolean("enabled") : null;
        String scope = sec.contains("scope") ? String.valueOf(sec.get("scope")) : null;
        if (ThornsWatchSettings.isBadScope(scope)) {
            ctx.logger().warning("Thorns Hit Watch: scope \"" + scope + "\" is not one of all-elites, phase-bosses, dragons;"
                    + " using " + ThornsWatchSettings.DEFAULT_SCOPE.key());
        }
        return ThornsWatchSettings.of(enabled, scope);
    }
}
