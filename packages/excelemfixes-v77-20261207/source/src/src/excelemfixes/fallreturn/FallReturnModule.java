package excelemfixes.fallreturn;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Fall-return module (v41) — the general guard against a boss
 * falling out of its arena and softlocking its fight.
 *
 * The specimen (Nov 30, 2026, Jester's report, verified from
 * live data): in the Primis Blood Temple sanctum the final
 * boss's own fireballs break the arena floor at point-blank
 * range (that pack ships allowExplosionBlockDamage: true), the
 * boss falls through, is fall-damage-invulnerable, and ends up
 * buried under the arena — its recorded height stepped
 * y=22 -> 16, its final phase spawned seven blocks under its
 * y=23 arena, frozen, and it never died. Players cannot reach
 * it; it cannot reach players; the fight is a softlock.
 *
 * The module watches every EliteMobs elite in combat. One that
 * falls far below the point EliteMobs placed it (the custom
 * boss's persistent location — stable across phases — or the
 * elite's spawn location), stays there without navigating, and
 * has no player close enough to be fighting it where it stands
 * is teleported back to that placement point. Health, damagers,
 * target and phase state are never touched: the fight continues
 * from the top of the arena. Flying kinds, non-combat elites,
 * and owner-excluded boss files are never moved.
 *
 * It complements the leash module, which guards the HORIZONTAL
 * pull (D183): a boss falling straight down through its own
 * floor barely moves horizontally, so the leash never engages.
 * A leash return deaggroes, which drops this module's combat
 * eligibility — the two never double-handle.
 *
 * All EliteMobs imports live in EmFallReturnBridge; this class
 * is loaded only with EliteMobs present. Design record:
 * bloodtemple-fallreturn-20261130/DESIGN.md.
 */
public final class FallReturnModule implements FixModule {

    /** Immutable snapshot of this module's config, taken at enable. */
    public static final class Settings {
        public final FallReturnPolicy.Settings policy;
        public final long checkIntervalTicks;
        /** World allowlist; empty = every world. */
        public final Set<String> worlds;
        /** Boss filenames never returned (designed descents). */
        public final Set<String> excludedBossFiles;
        public final boolean logReturns;
        public final boolean debug;

        Settings(FallReturnPolicy.Settings policy, long checkIntervalTicks,
                 Set<String> worlds, Set<String> excludedBossFiles,
                 boolean logReturns, boolean debug) {
            this.policy = policy;
            this.checkIntervalTicks = checkIntervalTicks;
            this.worlds = worlds;
            this.excludedBossFiles = excludedBossFiles;
            this.logReturns = logReturns;
            this.debug = debug;
        }

        public boolean worldInScope(String worldName) {
            return worlds.isEmpty() || worlds.contains(worldName);
        }

        public boolean isExcludedBoss(String bossFilename) {
            return bossFilename != null && excludedBossFiles.contains(bossFilename);
        }
    }

    private ModuleContext ctx;
    private Settings settings;
    private EmFallReturnBridge bridge;
    private BukkitTask pollTask;

    @Override
    public String id() {
        return "fall-return";
    }

    @Override
    public String displayName() {
        return "Fall Return";
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        settings = loadSettings();
        if (Bukkit.getPluginManager().getPlugin("EliteMobs") == null) {
            ctx.logger().warning("Fall return: EliteMobs not found — module inert (the guard needs EliteMobs).");
            return;
        }
        try {
            bridge = new EmFallReturnBridge(this, settings);
        } catch (Throwable t) {
            ctx.logger().severe("Fall return: failed to link EliteMobs API — module inert. " + t);
            return;
        }
        Bukkit.getPluginManager().registerEvents(bridge, ctx.plugin());
        pollTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(), () -> {
            try {
                bridge.pollFallReturns();
            } catch (Throwable t) {
                ctx.logger().warning("Fall return: poll failed: " + t);
            }
        }, 20L, settings.checkIntervalTicks);
        ctx.logger().info("Fall return ready — an elite in combat that falls "
                + EmFallReturnBridge.trim(settings.policy.yDropThreshold)
                + "+ blocks below its placement point and stays stranded is returned to it, "
                + "health and fight untouched (max " + settings.policy.maxReturnsPerFight
                + " returns per fight).");
    }

    @Override
    public void onDisable() {
        if (pollTask != null) {
            pollTask.cancel();
            pollTask = null;
        }
        if (bridge != null) {
            HandlerList.unregisterAll(bridge);
            bridge = null;
        }
    }

    private Settings loadSettings() {
        ConfigurationSection cfg = ctx.moduleConfig();
        double threshold = cfg == null ? 6.0 : cfg.getDouble("y-drop-threshold", 6.0);
        if (!(threshold > 0)) {
            ctx.logger().warning("Fall return: y-drop-threshold " + threshold + " is not positive — using 6.");
            threshold = 6.0;
        }
        long sustain = cfg == null ? 3000L : cfg.getLong("sustain-millis", 3000L);
        if (sustain < 0) {
            ctx.logger().warning("Fall return: sustain-millis " + sustain + " is negative — using 3000.");
            sustain = 3000L;
        }
        double drift = cfg == null ? 2.5 : cfg.getDouble("drift-allowance", 2.5);
        if (drift < 0) {
            ctx.logger().warning("Fall return: drift-allowance " + drift + " is negative — using 2.5.");
            drift = 2.5;
        }
        double near = cfg == null ? 6.0 : cfg.getDouble("player-near-radius", 6.0);
        if (!(near > 0)) {
            ctx.logger().warning("Fall return: player-near-radius " + near + " is not positive — using 6.");
            near = 6.0;
        }
        long cooldown = cfg == null ? 10000L : cfg.getLong("cooldown-millis", 10000L);
        if (cooldown < 0) {
            ctx.logger().warning("Fall return: cooldown-millis " + cooldown + " is negative — using 10000.");
            cooldown = 10000L;
        }
        int maxReturns = cfg == null ? 5 : cfg.getInt("max-returns-per-fight", 5);
        if (maxReturns < 1) {
            ctx.logger().warning("Fall return: max-returns-per-fight " + maxReturns + " is below 1 — using 5.");
            maxReturns = 5;
        }
        long fightReset = cfg == null ? 30000L : cfg.getLong("fight-reset-millis", 30000L);
        if (fightReset <= 0) {
            ctx.logger().warning("Fall return: fight-reset-millis " + fightReset + " is not positive — using 30000.");
            fightReset = 30000L;
        }
        double voidMargin = cfg == null ? 2.0 : cfg.getDouble("void-margin", 2.0);
        if (voidMargin < 0) {
            ctx.logger().warning("Fall return: void-margin " + voidMargin + " is negative — using 2.");
            voidMargin = 2.0;
        }
        long interval = cfg == null ? 10L : cfg.getLong("check-interval-ticks", 10L);
        if (interval < 5) {
            ctx.logger().warning("Fall return: check-interval-ticks " + interval + " is below 5 — using 10.");
            interval = 10L;
        }
        Set<String> worlds = new HashSet<>();
        Set<String> excluded = new HashSet<>();
        if (cfg != null) {
            for (String name : cfg.getStringList("worlds")) {
                if (name != null && !name.trim().isEmpty()) worlds.add(name.trim());
            }
            for (String name : cfg.getStringList("excluded-boss-files")) {
                if (name != null && !name.trim().isEmpty()) excluded.add(name.trim());
            }
        }
        boolean logReturns = cfg == null || cfg.getBoolean("log-returns", true);
        boolean debug = cfg != null && cfg.getBoolean("debug", false);
        FallReturnPolicy.Settings policy = new FallReturnPolicy.Settings(
                threshold, sustain, drift, near, cooldown, maxReturns, fightReset, voidMargin);
        return new Settings(policy, interval, Set.copyOf(worlds), Set.copyOf(excluded), logReturns, debug);
    }

    /** Bridge logging access. */
    public Logger logger() {
        return ctx.logger();
    }

    /** Bridge access to the plugin (data folder for the returns log). */
    public JavaPlugin plugin() {
        return ctx.plugin();
    }

    public void debug(String message) {
        if (settings != null && settings.debug) ctx.logger().info("[debug] " + message);
    }
}
