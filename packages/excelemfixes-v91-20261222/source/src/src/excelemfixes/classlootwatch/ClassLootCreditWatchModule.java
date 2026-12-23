package excelemfixes.classlootwatch;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;

/**
 * Module class-loot-credit-watch (v90): makes EliteMobs' silent
 * class-loot contribution gate visible in the server log.
 *
 * THE DEFECT (EliteMobs 10.9.29, traced from its code for upstream
 * issue #257): ClassLootCoverage.dropLoot only counts a damager whose
 * recorded damage is at least 10% of the boss's encounter max health
 * (boss.getDamagers().get(player) / boss.getEncounterMaxHealth() >= 0.1).
 * Every skip in that path is silent, and the dungeon lockout is
 * written for every damager by a different handler with no such test,
 * so a player can pay a lockout for a kill that could never roll class
 * loot for them and learn nothing.
 *
 * THIS MODULE: on each instanced class-loot boss death it writes one
 * log line per damager (boss, player, recorded damage, encounter max
 * health, share, PASS/FAIL against gate-share, lockout state), and,
 * only if warn-players is on, tells each freshly-locked damager who
 * failed the gate their exact share versus the required one.
 *
 * OBSERVABILITY ONLY: it generates, moves and duplicates no loot,
 * changes no loot, damage or lockout behavior, and never cancels or
 * modifies any event.
 *
 * OFF BY DEFAULT: the toggle defaults to false (enabledByDefault), and
 * the module also stays inert when its config section is missing.
 * No commands, no permissions, no data files.
 */
public final class ClassLootCreditWatchModule implements FixModule {

    public static final String ID = "class-loot-credit-watch";

    private ModuleContext ctx;
    private volatile CreditWatchSettings settings = CreditWatchSettings.defaults();
    private CreditWatchListener listener;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Class Loot Credit Watch";
    }

    @Override
    public boolean enabledByDefault() {
        return CreditWatchSettings.DEFAULT_ENABLED;
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        settings = loadSettings();
        boolean hooked = false;
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (em != null && em.isEnabled()) {
            // Only now is CreditWatchListener loaded: it is the single
            // class here that references EliteMobs API types.
            listener = new CreditWatchListener(() -> settings, ctx.logger());
            Bukkit.getPluginManager().registerEvents(listener, ctx.plugin());
            hooked = true;
        }
        ctx.logger().info("Class Loot Credit Watch ready: "
                + (settings.enabled() ? "watching" : "INERT (modules." + ID + ".enabled is not true)")
                + ", gate " + ShareMath.percent(settings.gateShare())
                + ", player warnings " + (settings.warnPlayers() ? "ON" : "off")
                + (hooked
                    ? ", EliteMobs hooked" + (CreditWatchListener.encounterMaxAvailable()
                        ? "" : " (this EliteMobs has no getEncounterMaxHealth: shares will log as unavailable)")
                    : ", EliteMobs NOT found - inert"));
    }

    @Override
    public void onDisable() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
    }

    @Override
    public void reload() {
        settings = loadSettings();
    }

    private CreditWatchSettings loadSettings() {
        ConfigurationSection sec = ctx.moduleConfig();
        if (sec == null) return CreditWatchSettings.defaults();
        Boolean enabled = sec.contains("enabled") ? sec.getBoolean("enabled") : null;
        Double gate = sec.contains("gate-share") ? sec.getDouble("gate-share", Double.NaN) : null;
        Boolean warn = sec.contains("warn-players") ? sec.getBoolean("warn-players") : null;
        String msg = sec.contains("warn-message") ? sec.getString("warn-message") : null;
        if (CreditWatchSettings.gateShareRejected(gate)) {
            ctx.logger().warning("Class Loot Credit Watch: gate-share " + sec.get("gate-share")
                    + " is not a number in (0, 1]; using " + CreditWatchSettings.DEFAULT_GATE_SHARE);
        }
        return CreditWatchSettings.of(enabled, gate, warn, msg);
    }
}
