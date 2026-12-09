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
import org.bukkit.event.player.PlayerQuitEvent;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
 *
 * V4 — DOWNED BLOCK (Mike's ruling, Nov 28, 2026:
 * while a player is in test mode, ExcelDowned must
 * never down them, not even in a mauling): v3's
 * floor did not guarantee that. ExcelDowned downs a
 * standing player when the damage event it reads at
 * HIGHEST satisfies finalDamage >= health (its
 * FixPolicy.entersDowned lethal input, verified
 * against the live ExcelDowned 1.0.5 jar — the check
 * is blind to absorption, and its DownedEnterEvent
 * is non-cancellable, so there is no veto surface to
 * hook). v3's floor handler runs at the SAME
 * priority (HIGHEST), so on any boot where
 * ExcelDowned's handler is registered first it reads
 * the unclamped number and downs a listed player at
 * the floor; and even when the clamp wins, a listed
 * player at the floor carrying absorption hearts can
 * be clamped to a pool allowance that still meets
 * their bare health. v4 pre-empts at HIGH — one full
 * priority before ExcelDowned's read, so
 * registration order can never matter — with a
 * combined cap (TestModeMath.combinedCap): the v3
 * floor allowance and a downed-safe cap (health
 * minus 1e-6) take the tighter of the two, so the
 * number ExcelDowned reads is always strictly below
 * the listed player's health and its lethal test is
 * false. The HIGHEST handler is kept and applies
 * the same cap, re-pricing anything changed between
 * the two priorities. The block is a config toggle
 * (block-downed, shipped true per the ruling);
 * turning it off restores exact v3 behavior, for a
 * session that deliberately tests ExcelDowned
 * itself while keeping gain suppression.
 *
 * V5 — THE FLOOR MUST HOLD AGAINST ELITEMOBS
 * (Nov 28, 2026, ~6:03 PM CT): v4's floor FAILED in
 * live play. .MikeExcel was mauled by level-1 elites
 * at 17:58, BEFORE test mode was toggled on, and left
 * at ~0.24-1 HP — below the 2.0 floor. He was listed
 * at 17:59:30 and sat below the floor for three
 * minutes (ExcelProtect location samples: health 1
 * at 18:00:53, 18:01:53, 18:02:53), then was KILLED
 * at 18:03:22 by the same Goblin Leader husk
 * (ENTITY_ATTACK). ExcelProtect recorded NO damage
 * incident for the killing blow — its nine incidents
 * that day are all from the 17:58 fight, and the
 * death record's damage total (19.8) is that fight's
 * exact sum. The killing damage never traversed the
 * damage-event pipeline where v4's two handlers
 * (HIGH + HIGHEST, both ignoreCancelled) could price
 * it. Three structural holes, each sufficient:
 * (1) NO LAST WORD — the clamp's final pass was
 * HIGHEST, so anything that raises, restores or
 * re-deals a listed player's damage after HIGHEST
 * (EliteMobs carries its own combat layer that
 * computes elite damage itself) lands in full;
 * (2) ignoreCancelled BLINDNESS — an event cancelled
 * before HIGH and un-cancelled later is never
 * clamped at any priority, yet still applies;
 * (3) NO BELOW-FLOOR RECOVERY — the floor only
 * trimmed future hits; a player listed while already
 * below it stayed below it, one bypassed hit from
 * death. v5 closes all three: the clamp runs at
 * HIGH, HIGHEST and MONITOR (the last word), every
 * pass checks isCancelled at its own moment instead
 * of trusting ignoreCancelled, the MONITOR pass logs
 * every trim it makes (the audit trail whose absence
 * hid the v4 failure), and a floor enforcer (config
 * toggle floor-enforcement, shipped true) lifts any
 * listed player sitting below the floor back to
 * exactly the floor — on toggle-on and on a repeating
 * 10-tick task — logging every lift. A damage
 * application that bypasses the Bukkit event system
 * entirely (a direct setHealth kill) cannot be
 * intercepted by any event plugin; the enforcer
 * shrinks that window by never leaving a listed
 * player below the floor. Full diagnosis: the v5
 * build RECORD.md.
 *
 * V6 — COMBAT MODE (Mike, Dec 8, 2026, 22:36 CT; design:
 * ~/workspace/embodiment-design-20261208/combat-mode/DESIGN.md):
 * Combat Mode is a Test Mode feature, not a body free-for-all.
 * A listed player may be ARMED for machine-style combat
 * (/testmode <player> combat on|off, /testmode <player> combat
 * accuracy <0-100>). The state is session-scoped: in-memory
 * only, never written to config, cleared when the player is
 * delisted, quits, or the plugin disables; default OFF and a
 * config-set default dial (combat-mode.default-accuracy,
 * shipped 100). Every arm / disarm / accuracy change logs one
 * line to the server log AND to combat-mode.log in the data
 * folder. Arming also sends the player a plain chat marker
 * ([ExcelTestMode] COMBATMODE ARMED accuracy=<n>); the IrisBody
 * mod reads its orders from that marker and refuses combat
 * mode without it — the server tells the body the mode is
 * armed, the body never arms itself.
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

    // v4 downed block (block-downed config key): while true, a
    // listed player cannot be downed by ExcelDowned — the HIGH
    // pre-emption handler below caps every hit below the
    // player's health before ExcelDowned's HIGHEST read.
    private volatile boolean blockDowned = true;

    // v5 floor enforcement (floor-enforcement config key):
    // while true, a listed player never SITS below the
    // floor — the enforcer task lifts them back to it.
    private volatile boolean floorEnforcement = true;
    private org.bukkit.scheduler.BukkitTask enforcerTask;

    // v6 combat mode: session-scoped per-player state (in-memory
    // only — deliberately NOT persisted; a restart disarms everyone).
    private final Map<UUID, CombatMode.Session> combatSessions = new ConcurrentHashMap<>();
    private volatile double combatDefaultAccuracy = CombatMode.DEFAULT_ACCURACY;
    private String combatLogName = "combat-mode.log";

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
        if (floorEnforcement) {
            // v5: the enforcer — every 10 ticks, any listed
            // player sitting below the floor is lifted back
            // to it (see enforceFloor). 10 ticks = twice a
            // second: fast enough that a below-floor state
            // can never sit for minutes as it did on Nov 28.
            enforcerTask = Bukkit.getScheduler().runTaskTimer(
                    this, this::enforceAllListed, 10L, 10L);
        }
        getLogger().info("Test Mode ready - listed players take full damage "
                + "but cannot drop below " + fmt(floorHp) + " HP ("
                + testPlayers.size() + " player(s) listed). "
                + (blockDowned
                        ? "ExcelDowned downing is BLOCKED for listed "
                                + "players (pre-empted at HIGH, before "
                                + "ExcelDowned's HIGHEST lethal read). "
                        : "ExcelDowned downing is NOT blocked "
                                + "(block-downed: false) - listed players "
                                + "down as stock. ")
                + (floorEnforcement
                        ? "Floor enforcement ON - a listed player "
                                + "below the floor is lifted back to "
                                + "it (checked every 10 ticks). "
                        : "Floor enforcement OFF "
                                + "(floor-enforcement: false). ")
                + "The clamp runs at HIGH, HIGHEST and MONITOR "
                + "(v5 last-word guard). "
                + "Combat Mode available for listed players "
                + "(default OFF, session-scoped, dial default "
                + CombatMode.fmt(combatDefaultAccuracy) + "%) via "
                + "/testmode <player> combat on|off|accuracy <0-100>. "
                + "Toggle with /testmode <player> on|off.");
    }

    @Override
    public void onDisable() {
        combatSessions.clear();
        active = false;
        dormant = false;
        if (enforcerTask != null) {
            enforcerTask.cancel();
            enforcerTask = null;
        }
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
        blockDowned = getConfig().getBoolean("block-downed", true);
        floorEnforcement = getConfig().getBoolean("floor-enforcement", true);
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
        combatDefaultAccuracy = CombatMode.sanitizeAccuracy(
                getConfig().getDouble("combat-mode.default-accuracy", CombatMode.DEFAULT_ACCURACY));
        String cLog = getConfig().getString("combat-mode.log-file", "combat-mode.log");
        combatLogName = (cLog == null || cLog.isBlank()) ? "combat-mode.log" : cLog.trim();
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
    // The floor + the downed block: victim-axis clamp (TrainingWheels
    // shape), applied at HIGH (v4 pre-emption) and again at HIGHEST
    // (the v3 final-price pass)
    // ------------------------------------------------------------------

    /**
     * The gates both clamp handlers share — the same gates the
     * v3 floor handler applied, unchanged: the victim is a
     * listed test player (the one GainGate predicate), in a
     * damage-taking game mode, on a cause the floor covers,
     * and currently alive.
     */
    private boolean clampEligible(EntityDamageEvent event, Player player) {
        // v3: the floor reads the SAME predicate the gain hooks
        // read (GainGate.isTestPlayer: armed + listed) — one
        // runtime state seam for the whole plugin, so the floor
        // and the suppression can never disagree about whether
        // a player is in test mode.
        if (!isTestPlayer(player.getUniqueId())) return false;
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) return false;
        if (excludedCauses.contains(event.getCause().name())) return false;
        return player.getHealth() > 0.0;
    }

    /**
     * Trims the event's damage to the applicable cap: the v3
     * floor allowance, tightened by the downed-safe cap when
     * the downed block is on (TestModeMath.combinedCap). The
     * trim is expressed on the event's BASE damage through its
     * own final/base ratio, with the settle pass v3 used: a
     * non-proportional modifier can leave the settled final a
     * hair above the cap, so the settled number is re-read and
     * scaled once more. Nothing is ever cancelled; a cap of 0
     * lands the hit as a 0-damage event, exactly as v3.
     */
    /**
     * Applies the cap; returns true when it actually trimmed
     * the event. v5: callers that must leave an audit trail
     * (the MONITOR guard) use the return value.
     */
    private boolean applyClamp(EntityDamageEvent event, Player player) {
        double health = player.getHealth();
        double absorption = player.getAbsorptionAmount();
        double finalDamage = event.getFinalDamage();
        double cap = blockDowned
                ? TestModeMath.combinedCap(health, absorption, floorHp)
                : TestModeMath.allowedDamage(health, absorption, floorHp);
        if (finalDamage <= cap) return false;
        event.setDamage(TestModeMath.scaledBaseDamage(
                event.getDamage(), finalDamage, cap));
        double settled = event.getFinalDamage();
        if (settled > cap) {
            event.setDamage(TestModeMath.scaledBaseDamage(
                    event.getDamage(), settled, cap));
        }
        if (debug) {
            getLogger().info("TEST-MODE clamp player=" + player.getName()
                    + " cause=" + event.getCause()
                    + " finalBefore=" + fmt(finalDamage)
                    + " allowed=" + fmt(cap)
                    + " floor=" + fmt(floorHp)
                    + " world=" + player.getWorld().getName());
        }
        return true;
    }

    /**
     * v4 pre-emption: runs at HIGH, one full priority BEFORE
     * ExcelDowned's HIGHEST lethal read, so the number
     * ExcelDowned sees has already been capped strictly below
     * the listed player's health (and at the floor allowance)
     * no matter which plugin registered first. Inert when the
     * downed block is toggled off — v3 behavior is then exact.
     *
     * v5: ignoreCancelled is FALSE and the pass checks the
     * cancellation state at its own moment instead. v4's
     * ignoreCancelled=true meant an event cancelled before
     * HIGH and un-cancelled later was never clamped at any
     * priority yet still applied — one of the three holes
     * behind the Nov 28, 2026 death.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onDamagePreDowned(EntityDamageEvent event) {
        try {
            if (!blockDowned) return;
            if (event.isCancelled()) return;
            if (!(event.getEntity() instanceof Player player)) return;
            if (!clampEligible(event, player)) return;
            applyClamp(event, player);
        } catch (Throwable failure) {
            logThrottled(failure);
        }
    }

    /**
     * The v3 floor handler, kept at HIGHEST: it prices the
     * FINAL hit, after armour and resistance have settled it
     * and before MONITOR observers read the settled number,
     * and re-applies the (possibly combined) cap to anything
     * a later-priority handler changed after the HIGH pass.
     * In the normal case the HIGH pass already settled the
     * number and this finds nothing to trim. v5: same
     * ignoreCancelled change as the HIGH pass.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onDamage(EntityDamageEvent event) {
        try {
            if (event.isCancelled()) return;
            if (!(event.getEntity() instanceof Player player)) return;
            if (!clampEligible(event, player)) return;
            applyClamp(event, player);
        } catch (Throwable failure) {
            logThrottled(failure);
        }
    }

    /**
     * v5 LAST WORD: runs at MONITOR, after every other
     * plugin has settled, raised, restored or un-cancelled
     * the damage — the pass v4 did not have, and the hole
     * the Nov 28, 2026 killing blow came through (it left
     * no damage incident in ExcelProtect and no clamp
     * trace: it was priced, if at all, after HIGHEST).
     * MONITOR is conventionally observe-only; this guard
     * modifies ONLY when the settled final damage still
     * breaks the cap for a listed player, and it logs
     * every trim at INFO so a post-HIGHEST raise can never
     * again pass silently. An event still cancelled here
     * applies nothing and is left alone.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onDamageMonitorGuard(EntityDamageEvent event) {
        try {
            if (event.isCancelled()) return;
            if (!(event.getEntity() instanceof Player player)) return;
            if (!clampEligible(event, player)) return;
            double before = event.getFinalDamage();
            if (applyClamp(event, player)) {
                getLogger().info("TEST-MODE monitor-guard player="
                        + player.getName()
                        + " cause=" + event.getCause()
                        + " finalBefore=" + fmt(before)
                        + " finalAfter=" + fmt(event.getFinalDamage())
                        + " floor=" + fmt(floorHp)
                        + " - a post-HIGHEST change had raised this "
                        + "hit above the cap; trimmed at MONITOR.");
            }
        } catch (Throwable failure) {
            logThrottled(failure);
        }
    }

    // ------------------------------------------------------------------
    // v5 floor enforcement: a listed player never SITS below the floor
    // ------------------------------------------------------------------

    /** Enforcer task body: lift every listed player who needs it. */
    private void enforceAllListed() {
        try {
            if (!active || !floorEnforcement) return;
            for (UUID uuid : testPlayers) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) enforceFloor(player);
            }
        } catch (Throwable failure) {
            logThrottled(failure);
        }
    }

    /**
     * Lifts one listed player back to the floor when their
     * bare health sits below it (the exact Nov 28, 2026
     * state: listed at ~1 HP under a 2.0 floor, where he
     * stayed for three minutes until a bypassed hit killed
     * him). Same gates as the clamp (listed predicate,
     * survival/adventure, alive). Absorption is untouched —
     * setHealth prices bare health only. Every lift logs
     * one line; the task runs every 10 ticks, and a player
     * parked at the floor by repeated hits is already AT
     * the target, so the log stays quiet in normal use.
     */
    private void enforceFloor(Player player) {
        if (!floorEnforcement) return;
        if (!isTestPlayer(player.getUniqueId())) return;
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) return;
        double health = player.getHealth();
        double target = TestModeMath.enforcementTarget(health, floorHp);
        if (target <= health) return;
        player.setHealth(target);
        getLogger().info("TEST-MODE floor-enforcement player="
                + player.getName()
                + " healthBefore=" + fmt(health)
                + " liftedTo=" + fmt(target)
                + " floor=" + fmt(floorHp)
                + " - a listed player never sits below the floor.");
    }


    // ------------------------------------------------------------------
    // v6 combat mode: session state, markers, log
    // ------------------------------------------------------------------

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // Session-scoped means exactly that: leaving ends the session.
        combatSessions.remove(event.getPlayer().getUniqueId());
    }

    /** The player's combat session, created on first use. */
    private CombatMode.Session combatSession(UUID uuid) {
        return combatSessions.computeIfAbsent(uuid, k -> {
            CombatMode.Session sess = new CombatMode.Session();
            sess.setAccuracy(combatDefaultAccuracy);
            return sess;
        });
    }

    public boolean isCombatArmed(UUID uuid) {
        CombatMode.Session sess = combatSessions.get(uuid);
        return active && isTestPlayer(uuid) && sess != null && sess.armed();
    }

    /** Append one line to combat-mode.log; failures fall back to the server log loudly. */
    private void combatLog(String line) {
        try {
            Path file = Path.of(getDataFolder().getPath()).resolve(combatLogName);
            java.nio.file.Files.createDirectories(file.getParent());
            java.nio.file.Files.writeString(file, line + "\n",
                    java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception failure) {
            getLogger().warning("COMBAT-MODE (log file write failed: " + failure.getMessage() + ") " + line);
        }
    }

    private void combatEvent(CommandSender sender, OfflinePlayer target, String action, Double accuracy) {
        String line = CombatMode.logLine(Instant.now(), target.getName(),
                target.getUniqueId().toString(), action, accuracy, sender.getName());
        getLogger().info("COMBAT-MODE " + line);
        combatLog(line);
        Player online = target.getPlayer();
        if (online != null) {
            CombatMode.Session sess = combatSessions.get(target.getUniqueId());
            if (sess != null && sess.armed()) {
                online.sendMessage(CombatMode.markerArmed(sess.accuracy()));
            } else if ("DISARM".equals(action)) {
                online.sendMessage(CombatMode.markerDisarmed());
            }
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
            if (verb.equals("combat")) {
                sendCombatStatus(sender, args[0]);
                return true;
            }
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("combat")) {
            combatCommand(sender, args);
            return true;
        }
        sender.sendMessage("§eUsage: /testmode <player> on|off"
                + " — /testmode <player> combat on|off"
                + " — /testmode <player> combat accuracy <0-100>"
                + " — /testmode status — /testmode <player>");
        return true;
    }


    private void combatCommand(CommandSender sender, String[] args) {
        OfflinePlayer target = resolveTarget(args[0]);
        if (target == null || target.getName() == null) {
            sender.sendMessage("§cTest Mode: no such player '" + args[0] + "'.");
            return;
        }
        UUID uuid = target.getUniqueId();
        String verb = args[2].toLowerCase(Locale.ROOT);
        if (verb.equals("off")) {
            CombatMode.Session sess = combatSessions.get(uuid);
            if (sess == null || !sess.armed()) {
                sender.sendMessage("§eCombat Mode: " + target.getName() + " is not armed.");
                return;
            }
            sess.disarm();
            combatEvent(sender, target, "DISARM", null);
            sender.sendMessage("§aCombat Mode DISARMED for " + target.getName() + ".");
            return;
        }
        // Everything below requires the player to be LISTED first:
        // Combat Mode only exists inside a Test Mode session.
        if (!testPlayers.contains(uuid)) {
            sender.sendMessage("§cCombat Mode: " + target.getName()
                    + " is not in Test Mode — /testmode " + args[0] + " on first. "
                    + "Combat Mode only exists inside a Test Mode session.");
            return;
        }
        if (verb.equals("on")) {
            CombatMode.Session sess = combatSession(uuid);
            if (args.length >= 4) {
                Double acc = parseAccuracy(sender, args[3]);
                if (acc == null) return;
                sess.setAccuracy(acc);
            }
            boolean wasArmed = sess.armed();
            sess.arm(Instant.now(), sender.getName());
            combatEvent(sender, target, wasArmed ? "REARM" : "ARM", sess.accuracy());
            sender.sendMessage("§aCombat Mode ARMED for " + target.getName()
                    + " at accuracy " + CombatMode.fmt(sess.accuracy()) + "%"
                    + (sess.accuracy() >= 100.0 ? " (terminator)" : "") + ".");
            return;
        }
        if (verb.equals("accuracy")) {
            if (args.length < 4) {
                sender.sendMessage("§eUsage: /testmode <player> combat accuracy <0-100>");
                return;
            }
            Double acc = parseAccuracy(sender, args[3]);
            if (acc == null) return;
            CombatMode.Session sess = combatSession(uuid);
            sess.setAccuracy(acc);
            combatEvent(sender, target, "ACCURACY", sess.accuracy());
            sender.sendMessage("§aCombat Mode accuracy for " + target.getName()
                    + " set to " + CombatMode.fmt(sess.accuracy()) + "%"
                    + (sess.armed() ? " (armed — new dial is live)" : " (applies when armed)") + ".");
            return;
        }
        sender.sendMessage("§eUsage: /testmode <player> combat on|off"
                + " | /testmode <player> combat accuracy <0-100>");
    }

    private Double parseAccuracy(CommandSender sender, String arg) {
        try {
            double v = Double.parseDouble(arg);
            if (Double.isNaN(v) || v < 0.0 || v > 100.0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException bad) {
            sender.sendMessage("§cCombat Mode: accuracy must be a number 0-100, got '" + arg + "'.");
            return null;
        }
    }

    private void sendCombatStatus(CommandSender sender, String nameArg) {
        OfflinePlayer target = resolveTarget(nameArg);
        if (target == null || target.getName() == null) {
            sender.sendMessage("§cTest Mode: no such player '" + nameArg + "'.");
            return;
        }
        CombatMode.Session sess = combatSessions.get(target.getUniqueId());
        if (sess == null) {
            sender.sendMessage("§eCombat Mode: " + target.getName()
                    + " — DISARMED (no session; default OFF, dial default "
                    + CombatMode.fmt(combatDefaultAccuracy) + "%).");
            return;
        }
        sender.sendMessage("§eCombat Mode: " + target.getName() + " — "
                + (sess.armed() ? "ARMED at accuracy " + CombatMode.fmt(sess.accuracy()) + "%"
                        + " since " + sess.armedAt() + " by " + sess.armedBy()
                        : "DISARMED (dial set to " + CombatMode.fmt(sess.accuracy()) + "%)")
                + ".");
    }

    private void toggle(CommandSender sender, String nameArg, boolean on) {
        OfflinePlayer target = resolveTarget(nameArg);
        if (target == null || target.getName() == null) {
            sender.sendMessage("§cTest Mode: no such player '" + nameArg + "'.");
            return;
        }
        UUID uuid = target.getUniqueId();
        if (!on) {
            // v6: leaving Test Mode ends any combat session with it.
            CombatMode.Session sess = combatSessions.get(uuid);
            if (sess != null && sess.armed()) {
                sess.disarm();
                combatEvent(sender, target, "DISARM", null);
            }
            combatSessions.remove(uuid);
        }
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
        if (on && online != null) {
            // v5: listing a player who is already below the
            // floor lifts them to it NOW, not at the next
            // enforcer tick — the Nov 28 death was a player
            // listed while below the floor.
            enforceFloor(online);
        }
        if (online != null && online != sender) {
            online.sendMessage(on
                    ? "§eTest Mode is ON for you: you take full damage "
                            + "but cannot drop below " + fmt(floorHp) + " HP."
                            + (blockDowned
                                    ? " ExcelDowned cannot down you while "
                                            + "you are listed."
                                    : "")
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
        sender.sendMessage(blockDowned
                ? "§eDowned block ON — ExcelDowned cannot down listed "
                        + "players (block-downed: true)."
                : "§eDowned block OFF — listed players down as stock "
                        + "(block-downed: false).");
        sender.sendMessage(floorEnforcement
                ? "§eFloor enforcement ON — a listed player below the "
                        + "floor is lifted back to it (floor-enforcement: "
                        + "true). Clamp passes: HIGH, HIGHEST, MONITOR."
                : "§eFloor enforcement OFF — the floor only trims hits "
                        + "(floor-enforcement: false).");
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
        for (UUID uuid : testPlayers) {
            CombatMode.Session sess = combatSessions.get(uuid);
            if (sess != null && sess.armed()) {
                OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
                String name = offline.getName() != null ? offline.getName() : uuid.toString();
                sender.sendMessage("§c- COMBAT ARMED: " + name
                        + " accuracy " + CombatMode.fmt(sess.accuracy()) + "%");
            }
        }
        sender.sendMessage("§7Combat Mode: session-scoped, default OFF; "
                + "arm with /testmode <player> combat on.");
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
        CombatMode.Session sess = combatSessions.get(target.getUniqueId());
        sender.sendMessage("§eCombat Mode: "
                + (sess != null && sess.armed()
                        ? "ARMED at accuracy " + CombatMode.fmt(sess.accuracy()) + "%"
                        : "DISARMED (default OFF)") + ".");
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
