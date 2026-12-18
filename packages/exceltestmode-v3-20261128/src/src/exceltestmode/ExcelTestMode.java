package exceltestmode;

import exceltestmode.hooks.EliteMobsHook;
import exceltestmode.hooks.JobsHook;
import exceltestmode.hooks.McMmoHook;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * ExcelTestMode — a damage floor for proof and test
 * sessions. A FLEET TESTING TOOL, not a gameplay
 * feature: it exists so a staged test character can
 * be measured under real combat without dying
 * mid-measurement. Plain Bukkit/Paper plugin; no
 * EliteMobs dependency of any kind.
 *
 * HISTORY: this code shipped for one evening as the
 * test-mode module inside ExcelEMFixes v31 (Nov 27,
 * 2026). Mike's ruling the same night: ExcelEMFixes
 * is the EliteMobs fix pack, and test mode fixes
 * nothing — it is a testing tool, so it does not
 * belong in the fix pack. ExcelEMFixes v32 removed
 * the module; this standalone plugin is its home
 * from v1 on. Behavior is identical to the module's.
 *
 * WHY IT EXISTS (the creation reason): on Nov 27,
 * 2026, an EliteMobs live-proof session staged the
 * server owner's own character against a boss to
 * measure the boss's combat-end heal; the character
 * DIED mid-test (10:42 PM), the session lane was
 * then cut by a scheduler timeout, and the account
 * had to be restored from baselines before it was
 * safe to use again. Mike's proposal the same
 * night: "create a test mode where I don't take as
 * much damage or maybe can't die but still take
 * damage while testing." A proof session's whole
 * value is real numbers — real hits, real combat
 * state, real heal timings — so the mode must not
 * soften the fight; it may only refuse the death.
 *
 * WHAT IT DOES: for each player on the list,
 * incoming damage registers FULLY and normally —
 * the damage event fires unmodified, game combat
 * state, aggro and heal mechanics engage exactly
 * as stock, outgoing damage is untouched — except
 * that the portion of a hit which would carry the
 * player below the configured health floor
 * (shipped 2.0 HP = one heart) is trimmed, so the
 * hit lands them exactly ON the floor. A listed
 * player can be hurt, never killed. A player
 * already at or below the floor takes 0-damage
 * hits (the events still fire; nothing is ever
 * cancelled) until they heal back above it.
 *
 * MECHANISM — the TrainingWheels shield bones (the
 * D208 per-player mitigation precedent), reused on
 * purpose: a per-player list plus a victim-axis
 * EntityDamageEvent handler that writes the
 * event's own damage, never a cancel, never a side
 * channel, so health, death, logs and every other
 * reader see one consistent number. Two deliberate
 * divergences from the shield's shape, both
 * consequences of the job: (1) the adjustment is a
 * FLOOR CLAMP, not a factor — damage that fits
 * above the floor passes byte-for-byte untouched,
 * only the lethal excess is trimmed (a percent
 * reduction was rejected: heal and combat proofs
 * measure real damage numbers, and scaling every
 * hit would corrupt the measurement); (2) the
 * handler runs at HIGHEST, not HIGH — the floor
 * must price the FINAL hit, after armour and
 * resistance have settled it, and before MONITOR
 * observers read the settled number. There is no
 * world-scope gate: the list is explicit operator
 * intent, toggled per player from the console —
 * the list IS the scope. VOID and SUICIDE are
 * excluded by shipped default (no floor holds the
 * void; /kill is an operator's own act),
 * configurable like the rest.
 *
 * CONTROL: /testmode &lt;player&gt; on|off toggles
 * a player (console or exceltestmode.admin),
 * /testmode status lists the floor and the listed
 * players, /testmode &lt;player&gt; reads one
 * player. Toggles write through to config.yml (the
 * players list, stored as UUIDs) so the list
 * survives restarts and stays the one source of
 * truth, and every toggle logs one line: player,
 * on/off, the floor in force, an ISO timestamp,
 * and who issued it. Since v3 the plugin ships
 * armed at boot (enabled: true) with an EMPTY
 * list: nobody is protected or suppressed until
 * an operator lists them, and removing the last
 * player returns everyone to stock behavior
 * exactly. Setting enabled: false and restarting
 * is the hard off — the plugin loads dormant and
 * /testmode refuses toggles in that state (the
 * V3 note below records why).
 *
 * V2 — GAIN SUPPRESSION (Mike, Nov 28, 2026: while
 * in test mode, gain NOTHING from Jobs, mcMMO or
 * EliteMobs): the floor alone was not enough. A
 * proof session still moved the test player's real
 * progression — mcMMO and Jobs XP landed, Jobs
 * payments landed — and every session lane then had
 * to restore the drift from baselines (and one
 * store, the Jobs database, cannot be file-restored
 * at all, so its drift was permanent). From v2, a
 * listed player's gains from the three progression
 * plugins are blocked at each plugin's own
 * cancellable XP/reward events (soft dependencies,
 * hooked only when the plugin is present), and
 * every blocked gain is written with its exact
 * amount to the suppression log (suppressed-gains
 * .log in this plugin's data folder, one plain-text
 * line per gain — see GainLogFormat). The log
 * replaces before/after progression reads as the
 * measurement oracle: a proof reads the award from
 * the log, and the player's progression never
 * moves. Combat itself is untouched — damage,
 * deaths and module behavior are exactly as stock;
 * only the gains stop. The one gain family with no
 * cancellable event anywhere in its API, EliteMobs
 * kill rewards (loot items + currency), is blocked
 * by exclusion from the dead elite's damagers table
 * before EliteMobs rolls any reward; its log line
 * is marked amount=EXCLUDED because no roll ever
 * happens (full account in EliteMobsHook).
 *
 * V3 — ACTIVATION FIX (Nov 28, 2026): v2's gain
 * suppression was INERT on the live server, proven
 * by burn-down Lane 26: the server booted with the
 * shipped config (enabled: false), onEnable returned
 * before loadSettings / listener registration / hook
 * attach — but Bukkit's PluginCommand defaults its
 * executor to the plugin instance, so /testmode kept
 * accepting toggles, writing the list through to
 * config and reporting ON while nothing was running
 * (and /testmode status crashed on the never-built
 * suppression log). The floor was inert for the same
 * reason. v3 removes the trap: settings always load,
 * the command executor is registered explicitly, a
 * boot with enabled: false is DORMANT — the command
 * refuses every invocation with the reason instead
 * of pretending — and the shipped config arms the
 * machinery at boot (enabled: true) with an EMPTY
 * list, so nobody is protected or suppressed until
 * an operator lists them, and a toggle's promise is
 * true the moment it is made. The floor and the
 * hooks read the one predicate, isTestPlayer.
 */
public final class ExcelTestMode extends JavaPlugin
        implements Listener, CommandExecutor, GainGate {

    private boolean active;

    /**
     * v3: true when the plugin booted with enabled:
     * false. The machinery (floor listener, gain
     * hooks) is not registered in this state and the
     * command refuses every invocation with the
     * reason — v2's early return left the command
     * answering via Bukkit's default executor while
     * nothing was armed, which is the defect v3 fixes.
     */
    private volatile boolean dormant;

    private volatile double floorHp = TestModeMath.DEFAULT_FLOOR_HP;
    private Set<String> excludedCauses = Set.of("VOID", "SUICIDE");
    private volatile boolean debug;
    private final Set<UUID> testPlayers = new HashSet<>();

    // v2 gain suppression (suppress-gains config section)
    private volatile boolean suppressMaster = true;
    private volatile boolean suppressMcMmoXp = true;
    private volatile boolean suppressJobsXp = true;
    private volatile boolean suppressJobsMoney = true;
    private volatile boolean suppressEmSkillXp = true;
    private volatile boolean suppressEmKillRewards = true;
    private volatile boolean suppressLogToConsole;
    private SuppressionLog suppressionLog;
    private final List<Listener> hookListeners = new ArrayList<>();
    private final List<String> hookedPlugins = new ArrayList<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // v3: settings load in EVERY state (the suppression log
        // object included), and the command executor is registered
        // explicitly. v2 returned before both when disabled, yet
        // Bukkit's PluginCommand default executor (the plugin
        // instance) kept /testmode answering — toggles mutated the
        // list and reported ON while no listener and no hook was
        // registered, and sendStatus crashed on the null log.
        loadSettings();
        if (getCommand("testmode") != null) {
            getCommand("testmode").setExecutor(this);
        }
        if (!getConfig().getBoolean("enabled", false)) {
            dormant = true;
            getLogger().info("ExcelTestMode present but DISABLED "
                    + "(enabled: false in config.yml) - nobody is "
                    + "protected or suppressed, and /testmode refuses "
                    + "toggles in this state. This is a fleet testing "
                    + "tool, not a gameplay feature; set enabled: true "
                    + "and restart to arm it for a test session.");
            return;
        }
        active = true;
        Bukkit.getPluginManager().registerEvents(this, this);
        attachGainHooks();
        getLogger().info("Test Mode ready - listed players take full damage "
                + "but cannot drop below " + fmt(floorHp) + " HP ("
                + testPlayers.size() + " player(s) listed). "
                + "Toggle with /testmode <player> on|off.");
    }

    @Override
    public void onDisable() {
        active = false;
        dormant = false;
        HandlerList.unregisterAll((Listener) this);
        for (Listener hook : hookListeners) {
            HandlerList.unregisterAll(hook);
        }
        hookListeners.clear();
        hookedPlugins.clear();
    }

    private void loadSettings() {
        floorHp = TestModeMath.sanitizeFloor(
                getConfig().getDouble("floor-hp", TestModeMath.DEFAULT_FLOOR_HP));
        excludedCauses = upperSet(getConfig().getStringList("excluded-causes"),
                Set.of("VOID", "SUICIDE"));
        debug = getConfig().getBoolean("debug", false);
        Set<UUID> loaded = new HashSet<>();
        for (String entry : getConfig().getStringList("players")) {
            UUID uuid = resolveEntry(entry);
            if (uuid != null) loaded.add(uuid);
        }
        testPlayers.clear();
        testPlayers.addAll(loaded);

        // v2 gain suppression. Every toggle defaults ON inside the
        // section: the section only matters while the plugin itself
        // is enabled and the player is listed, and the shipped
        // posture is "a test session gains nothing".
        suppressMaster = getConfig().getBoolean("suppress-gains.enabled", true);
        suppressMcMmoXp = getConfig().getBoolean("suppress-gains.mcmmo-xp", true);
        suppressJobsXp = getConfig().getBoolean("suppress-gains.jobs-xp", true);
        suppressJobsMoney = getConfig().getBoolean("suppress-gains.jobs-money", true);
        suppressEmSkillXp = getConfig().getBoolean("suppress-gains.elitemobs-skill-xp", true);
        suppressEmKillRewards = getConfig().getBoolean("suppress-gains.elitemobs-kill-rewards", true);
        suppressLogToConsole = getConfig().getBoolean("suppress-gains.log-to-console", false);
        String logName = getConfig().getString("suppress-gains.log-file",
                "suppressed-gains.log");
        if (logName == null || logName.isBlank()) logName = "suppressed-gains.log";
        suppressionLog = new SuppressionLog(
                Path.of(getDataFolder().getPath()).resolve(logName.trim()));
    }

    /**
     * Attaches one hook per progression plugin that is present
     * AND enabled, each in its own try/catch: the hook classes
     * compile against the foreign APIs and are only loaded at
     * this point, after the presence check, so a server
     * without mcMMO / Jobs / EliteMobs never touches them
     * (plugin.yml softdepend). An absent plugin is normal,
     * not an error; an attach failure (an API that moved
     * under us) logs a warning and the rest still attach.
     */
    private void attachGainHooks() {
        if (!suppressMaster) {
            getLogger().info("Gain suppression OFF (suppress-gains.enabled: "
                    + "false) - listed players gain as stock.");
            return;
        }
        List<String> absent = new ArrayList<>();
        attachOne("mcMMO", () -> McMmoHook.register(this, this), absent);
        attachOne("Jobs", () -> JobsHook.register(this, this), absent);
        attachOne("EliteMobs", () -> EliteMobsHook.register(this, this), absent);
        getLogger().info("Gain suppression ON - hooks attached: "
                + (hookedPlugins.isEmpty() ? "none" : hookedPlugins.toString())
                + (absent.isEmpty() ? "" : "; absent or disabled: " + absent)
                + ". Suppressed gains are logged to "
                + suppressionLog.file().getFileName() + " in the plugin folder.");
    }

    private interface HookAttach {
        Listener run();
    }

    private void attachOne(String pluginName, HookAttach attach, List<String> absent) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
        if (plugin == null || !plugin.isEnabled()) {
            absent.add(pluginName);
            return;
        }
        try {
            hookListeners.add(attach.run());
            hookedPlugins.add(pluginName);
        } catch (Throwable failure) {
            getLogger().warning("Gain suppression: the " + pluginName
                    + " hook failed to attach (" + failure + "); gains from "
                    + pluginName + " are NOT suppressed.");
        }
    }

    // ------------------------------------------------------------------
    // GainGate: the seam the hooks read (see GainGate)
    // ------------------------------------------------------------------

    @Override
    public boolean isTestPlayer(UUID uuid) {
        return active && uuid != null && testPlayers.contains(uuid);
    }

    @Override
    public boolean masterOn() {
        return suppressMaster;
    }

    @Override
    public boolean mcMmoXpOn() {
        return suppressMcMmoXp;
    }

    @Override
    public boolean jobsXpOn() {
        return suppressJobsXp;
    }

    @Override
    public boolean jobsMoneyOn() {
        return suppressJobsMoney;
    }

    @Override
    public boolean emSkillXpOn() {
        return suppressEmSkillXp;
    }

    @Override
    public boolean emKillRewardsOn() {
        return suppressEmKillRewards;
    }

    @Override
    public void record(String playerName, UUID uuid, String source, String kind,
                       String detail, String amount, String extra) {
        try {
            String line = suppressionLog.log(Instant.now(), playerName, uuid,
                    source, kind, detail, amount, extra);
            if (suppressLogToConsole) {
                getLogger().info("SUPPRESSED " + line);
            }
        } catch (UncheckedIOException failure) {
            // The log is the measurement oracle: if the file write
            // fails, the line still reaches the server log, loudly.
            getLogger().warning("SUPPRESSED (log file write failed: "
                    + failure.getMessage() + ") "
                    + GainLogFormat.line(Instant.now(), playerName,
                            uuid == null ? null : uuid.toString(),
                            source, kind, detail, amount, extra));
        }
    }

    private static Set<String> upperSet(List<String> values, Set<String> fallback) {
        if (values == null || values.isEmpty()) return fallback;
        Set<String> out = new HashSet<>();
        for (String v : values) {
            if (v != null && !v.isBlank()) out.add(v.trim().toUpperCase(Locale.ROOT));
        }
        return out.isEmpty() ? fallback : out;
    }

    /** A config list entry: a UUID string, or a player name. */
    private static UUID resolveEntry(String entry) {
        if (entry == null || entry.isBlank()) return null;
        String trimmed = entry.trim();
        try {
            return UUID.fromString(trimmed);
        } catch (IllegalArgumentException notUuid) {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(trimmed);
            return offline == null ? null : offline.getUniqueId();
        }
    }

    // ------------------------------------------------------------------
    // The floor: victim-axis clamp at HIGHEST (TrainingWheels shape)
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        try {
            if (!(event.getEntity() instanceof Player player)) return;
            // v3: the floor reads the SAME predicate the gain hooks
            // read (GainGate.isTestPlayer: armed + listed) — one
            // runtime state seam for the whole plugin, so the floor
            // and the suppression can never disagree about whether
            // a player is in test mode.
            if (!isTestPlayer(player.getUniqueId())) return;
            GameMode mode = player.getGameMode();
            if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) return;
            if (excludedCauses.contains(event.getCause().name())) return;
            double health = player.getHealth();
            if (health <= 0.0) return;
            double absorption = player.getAbsorptionAmount();
            double finalDamage = event.getFinalDamage();
            if (!TestModeMath.wouldBreakFloor(health, absorption,
                    finalDamage, floorHp)) {
                return;
            }
            double allowed = TestModeMath.allowedDamage(health, absorption, floorHp);
            event.setDamage(TestModeMath.scaledBaseDamage(
                    event.getDamage(), finalDamage, allowed));
            // One settle pass: a non-proportional modifier can
            // leave the settled final a hair above the allowance;
            // scale once more on the settled ratio.
            double settled = event.getFinalDamage();
            if (settled > allowed) {
                event.setDamage(TestModeMath.scaledBaseDamage(
                        event.getDamage(), settled, allowed));
            }
            if (debug) {
                getLogger().info("TEST-MODE clamp player=" + player.getName()
                        + " cause=" + event.getCause()
                        + " finalBefore=" + fmt(finalDamage)
                        + " allowed=" + fmt(allowed)
                        + " floor=" + fmt(floorHp)
                        + " world=" + player.getWorld().getName());
            }
        } catch (Throwable failure) {
            logThrottled(failure);
        }
    }

    // ------------------------------------------------------------------
    // /testmode — console / operator control
    // ------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (sender instanceof Player
                && !sender.hasPermission("exceltestmode.admin")) {
            sender.sendMessage("§cYou do not have permission to use test mode.");
            return true;
        }
        if (dormant) {
            // v3: in the booted-disabled state the command refuses
            // EVERY invocation — status included — with the reason
            // and the remedy. v2 let toggles through in this state
            // (mutating the list, logging ON) while nothing was
            // armed; a refusal the operator can act on is the fix.
            sender.sendMessage("§cTest Mode is DISABLED in config "
                    + "(enabled: false) — nobody is protected or "
                    + "suppressed in this state and toggles are "
                    + "refused. Set enabled: true in "
                    + "plugins/ExcelTestMode/config.yml and restart "
                    + "the server to arm it.");
            return true;
        }
        if (args.length == 0
                || (args.length == 1 && args[0].equalsIgnoreCase("status"))) {
            sendStatus(sender);
            return true;
        }
        if (args.length == 1) {
            sendPlayerStatus(sender, args[0]);
            return true;
        }
        if (args.length == 2) {
            String verb = args[1].toLowerCase(Locale.ROOT);
            if (verb.equals("on") || verb.equals("off")) {
                toggle(sender, args[0], verb.equals("on"));
                return true;
            }
        }
        sender.sendMessage("§eUsage: /testmode <player> on|off"
                + " — /testmode status — /testmode <player>");
        return true;
    }

    private void toggle(CommandSender sender, String nameArg, boolean on) {
        OfflinePlayer target = resolveTarget(nameArg);
        if (target == null || target.getName() == null) {
            sender.sendMessage("§cTest Mode: no such player '" + nameArg + "'.");
            return;
        }
        UUID uuid = target.getUniqueId();
        boolean changed = on ? testPlayers.add(uuid) : testPlayers.remove(uuid);
        if (!changed) {
            sender.sendMessage("§eTest Mode: " + target.getName()
                    + " is already " + (on ? "ON" : "OFF") + ".");
            return;
        }
        persistPlayers();
        getLogger().info("TEST-MODE " + (on ? "ON" : "OFF")
                + ": player=" + target.getName()
                + " uuid=" + uuid
                + " floor=" + fmt(floorHp) + " HP"
                + " at=" + Instant.now()
                + " by=" + sender.getName());
        sender.sendMessage("§aTest Mode " + (on ? "ON" : "OFF") + " for "
                + target.getName() + " (floor " + fmt(floorHp) + " HP).");
        Player online = target.getPlayer();
        if (online != null && online != sender) {
            online.sendMessage(on
                    ? "§eTest Mode is ON for you: you take full damage "
                            + "but cannot drop below " + fmt(floorHp) + " HP."
                            + (suppressMaster
                                    ? " Gains from mcMMO, Jobs and EliteMobs "
                                            + "are suppressed and logged while "
                                            + "you are listed."
                                    : "")
                    : "§eTest Mode is OFF for you: damage behaves as stock.");
        }
    }

    /** A command argument: a UUID string, an online name, or a known name. */
    private static OfflinePlayer resolveTarget(String arg) {
        if (arg == null || arg.isBlank()) return null;
        String trimmed = arg.trim();
        try {
            return Bukkit.getOfflinePlayer(UUID.fromString(trimmed));
        } catch (IllegalArgumentException notUuid) {
            Player online = Bukkit.getPlayerExact(trimmed);
            if (online != null) return online;
            return Bukkit.getOfflinePlayer(trimmed);
        }
    }

    /** Write-through: the config list is the one source of truth. */
    private void persistPlayers() {
        try {
            List<String> entries = new ArrayList<>();
            for (UUID uuid : testPlayers) entries.add(uuid.toString());
            entries.sort(String::compareTo);
            getConfig().set("players", entries);
            saveConfig();
        } catch (Throwable failure) {
            getLogger().warning("Test Mode: toggle applied in memory but "
                    + "the config write-through failed (" + failure + "); "
                    + "the list will revert on restart.");
        }
    }

    private void sendStatus(CommandSender sender) {
        sender.sendMessage("§eTest Mode — floor " + fmt(floorHp) + " HP, "
                + testPlayers.size() + " player(s) listed.");
        if (suppressMaster) {
            sender.sendMessage("§eGain suppression ON — hooks: "
                    + (hookedPlugins.isEmpty() ? "none attached"
                            : String.join(", ", hookedPlugins))
                    + " — mcMMO XP " + onOff(suppressMcMmoXp)
                    + ", Jobs XP " + onOff(suppressJobsXp)
                    + ", Jobs money " + onOff(suppressJobsMoney)
                    + ", EliteMobs skill XP " + onOff(suppressEmSkillXp)
                    + ", EliteMobs kill rewards " + onOff(suppressEmKillRewards)
                    + ". Log: " + suppressionLog.file().getFileName());
        } else {
            sender.sendMessage("§eGain suppression OFF in config "
                    + "(suppress-gains.enabled: false).");
        }
        for (UUID uuid : testPlayers) {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
            String name = offline.getName() != null ? offline.getName() : uuid.toString();
            sender.sendMessage("§7- " + name + " (" + uuid + ")"
                    + (offline.isOnline() ? " — online now" : ""));
        }
        if (testPlayers.isEmpty()) {
            sender.sendMessage("§7Nobody is protected. "
                    + "/testmode <player> on lists a player.");
        }
    }

    private void sendPlayerStatus(CommandSender sender, String nameArg) {
        OfflinePlayer target = resolveTarget(nameArg);
        if (target == null || target.getName() == null) {
            sender.sendMessage("§cTest Mode: no such player '" + nameArg + "'.");
            return;
        }
        boolean on = testPlayers.contains(target.getUniqueId());
        sender.sendMessage("§eTest Mode: " + target.getName() + " is "
                + (on ? "ON (floor " + fmt(floorHp) + " HP)" : "OFF (not listed)")
                + ".");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String onOff(boolean value) {
        return value ? "on" : "off";
    }

    private long lastFailureLogNanos;

    private void logThrottled(Throwable failure) {
        long now = System.nanoTime();
        if (now - lastFailureLogNanos < 60_000_000_000L) return;
        lastFailureLogNanos = now;
        getLogger().warning("Test Mode: failure (" + failure.getClass().getSimpleName()
                + ": " + failure.getMessage() + "); plugin continues.");
    }
}
