package excelemfixes.eliteladder;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;

import excelemfixes.eliteladder.core.EliteSpeedSettings;
import excelemfixes.eliteladder.core.FileApplier;
import excelemfixes.eliteladder.core.LadderConfig;
import excelemfixes.eliteladder.core.LadderConfigException;
import excelemfixes.eliteladder.core.LadderException;
import excelemfixes.eliteladder.core.LadderStep;
import excelemfixes.eliteladder.core.LadderTable;
import excelemfixes.eliteladder.core.MobCombatFile;
import excelemfixes.eliteladder.core.StepPlan;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.HandlerList;
import java.io.InputStream;
import java.nio.file.StandardCopyOption;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * The elite-ladder module (module id elite-ladder): applies the
 * Elite Seal Ladder to EliteMobs' MobCombatSettings.yml when guild
 * seals break. Up only. Waits for an empty server, then dated .bak,
 * write, verify (restore on failure) and `em reload`.
 *
 * THE FOLD of the standalone ExcelEliteLadder 0.2.2 into this pack
 * (consolidation programme, rulings D245/D246, fold wave resumed
 * Dec 4, 2026). Behaviour is 0.2.2's, ported class for class; the
 * /eliteladder command, its status|check|retry|reload shape and
 * the exceleliteladder.admin permission node are exactly the
 * standalone's.
 *
 * WHY THIS MODULE EXISTS (the REASON): EliteMobs has no built-in
 * progression that makes the open world harder as a server's guild
 * seals break. This module is that progression: each broken seal
 * steps EliteMobs' own combat settings (spawn fraction, level cap,
 * dungeon + open-world damage multipliers) up one rung, and gives
 * natural elites a small Speed buff, so a world whose players have
 * beaten the seal bosses actually feels it.
 *
 * OWNER-USABILITY (D246): toggleable (modules.elite-ladder.enabled)
 * and config-driven (poll cadence, empty-server gate, reload
 * command, the strictly-validated ladder table in the module's own
 * ladder.yml, elite-speed settings). Shipped defaults are the
 * standalone's shipped defaults — generic tuning values any owner
 * can change; no server-specific names, paths, UUIDs or content
 * IDs appear in code or shipped defaults. WRV's live values were
 * verified identical to the shipped defaults at the fold gate
 * (Dec 4, 2026 live pull: config values equal, ladder.yml equal,
 * state appliedStep 5 of 5).
 *
 * SEAL SOURCE: the seal count is read reflectively from the guild
 * plugin's public API class when a plugin named ExcelGuildGate is
 * present and enabled — a soft seam, never a hard depend (D246
 * self-contained rule). Absent, the watch idles and the elite-speed
 * leg still works. When GuildGate itself folds into this pack
 * (the programme's LAST wave), this seam is re-pointed at the
 * pack's own guild module in that wave.
 *
 * STATE: the module's own folder plugins/ExcelEMFixes/elite-ladder/
 * (state.yml, ladder.yml, backups/, apply-log.txt). On first
 * enable it migrates state.yml + ladder.yml byte-identical from
 * the retired standalone's folder when present (see
 * migrateLegacyState). EliteMobs' MobCombatSettings.yml is the
 * only outside file it ever writes, exactly as the standalone did.
 */
public final class EliteLadderModule implements FixModule, Listener, CommandExecutor, TabCompleter {
    static final String TEST_FAULT_PROPERTY = "exceleliteladder.rigTestFault";

    private ModuleContext ctx;
    private EliteSpeedListener speedListener;
    private BukkitTask watchTask;

    private int appliedStep;
    private int lastKnownSeals = -1;
    private String lastResult = "none yet";
    private String lastApplyAt = "never";
    private String lastBackup = "none";
    private boolean failedLatch = false;
    private boolean applying = false;
    private String pendingNote = "none";
    private Method sealsMethod;
    private final Set<String> loggedOnce = new HashSet<>();

    // The active ladder table (0.2.0): loaded from ladder.yml under strict
    // validation; the built-in default table until/unless a config table loads.
    // volatile: swapped wholesale by /eliteladder reload, read by the watch tick.
    private volatile LadderTable table = LadderTable.builtin();
    private volatile String tableSource = "built-in default";
    private volatile String tableLoadNote = "not loaded yet";
    private volatile String lastLadderDefect = null;

    // Elite speed buff (0.2.1): settings from config.yml's elite-speed section,
    // re-read at enable and on /eliteladder reload. The listener itself is
    // registered only when EliteMobs is enabled (softdepend class safety).
    private volatile EliteSpeedSettings speedSettings = EliteSpeedSettings.defaults();
    private boolean speedListenerActive = false;

    @Override
    public String id() {
        return "elite-ladder";
    }

    @Override
    public String displayName() {
        return "Elite Ladder";
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        migrateLegacyState();
        loadSpeedSettings();
        loadLadder(true);
        loadState();
        String fault = System.getProperty(TEST_FAULT_PROPERTY);
        if (fault != null) {
            ctx.logger().warning("RIG TEST FAULT ACTIVE (" + TEST_FAULT_PROPERTY + "=" + fault + "). Never set this on a real server.");
        }
        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        Plugin emForSpeed = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (emForSpeed != null && emForSpeed.isEnabled()) {
            speedListener = new EliteSpeedListener(ctx.plugin(), () -> speedSettings);
            Bukkit.getPluginManager().registerEvents(speedListener, ctx.plugin());
            speedListenerActive = true;
        }
        ctx.registerCommand("eliteladder", List.of(), "/eliteladder status | check | retry | reload", this);
        long period = Math.max(5, cfgInt("poll-seconds", 30)) * 20L;
        watchTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(), this::evaluate, 100L, period);
        ctx.logger().info("Elite Ladder module enabled: applied step " + stepText(appliedStep)
                + ", ladder table: " + tableSource
                + ", watching the guild seal count every " + cfgInt("poll-seconds", 30) + "s"
                + ", reload with players online " + (allowWithPlayers() ? "ALLOWED" : "off (waits for an empty server)")
                + ", elite speed: " + speedSettings.bootText()
                + (speedSettings.enabled() && !speedListenerActive ? " (listener inactive: EliteMobs not enabled)" : ""));
    }

    // ---------- module plumbing (fold glue, not standalone behaviour) ----------

    /** The module's live config section, re-read fresh on every call so
     *  /eliteladder reload sees edits without a restart. */
    private org.bukkit.configuration.ConfigurationSection moduleCfg() {
        return ctx.plugin().getConfig().getConfigurationSection("modules.elite-ladder");
    }

    private int cfgInt(String key, int def) {
        org.bukkit.configuration.ConfigurationSection s = moduleCfg();
        return s == null ? def : s.getInt(key, def);
    }

    private boolean cfgBool(String key, boolean def) {
        org.bukkit.configuration.ConfigurationSection s = moduleCfg();
        return s == null ? def : s.getBoolean(key, def);
    }

    private String cfgStr(String key, String def) {
        org.bukkit.configuration.ConfigurationSection s = moduleCfg();
        return s == null ? def : s.getString(key, def);
    }

    private Object cfgObj(String key) {
        org.bukkit.configuration.ConfigurationSection s = moduleCfg();
        return s == null ? null : s.get(key);
    }

    /** Module data folder: plugins/ExcelEMFixes/elite-ladder/. */
    private File dataFolder() {
        return new File(ctx.plugin().getDataFolder(), "elite-ladder");
    }

    /**
     * First-enable migration (the pack's fold discipline, Expansions
     * pattern): if the module has no state.yml / ladder.yml yet and the
     * retired standalone's folder plugins/ExcelEliteLadder/ still holds
     * them, copy them BYTE-IDENTICAL and log each copy with size +
     * SHA-256. A restart never re-migrates (module copies win once
     * present). The legacy folder itself is never written or removed
     * by the module.
     */
    private void migrateLegacyState() {
        File legacy = new File(ctx.plugin().getDataFolder().getParentFile(), "ExcelEliteLadder");
        if (!legacy.isDirectory()) {
            return;
        }
        for (String name : List.of("state.yml", "ladder.yml")) {
            File dst = new File(dataFolder(), name);
            File src = new File(legacy, name);
            if (dst.exists() || !src.isFile()) {
                continue;
            }
            try {
                Files.createDirectories(dataFolder().toPath());
                Files.copy(src.toPath(), dst.toPath());
                ctx.logger().info("ELITE-LADDER MIGRATION: copied legacy " + name + " ("
                        + Files.size(dst.toPath()) + " B, sha256 " + FileApplier.shaOf(dst.toPath()) + ")");
            } catch (IOException ex) {
                ctx.logger().warning("ELITE-LADDER MIGRATION: could not copy legacy " + name + ": " + ex.getMessage());
            }
        }
    }

    // ---------- elite speed (config.yml elite-speed section, 0.2.1) ----------

    /**
     * Reads the elite-speed settings from config.yml. Leaf reads (not a
     * section read) so keys missing from an older live config.yml still fall
     * back to the bundled defaults; junk values fall back too, each named in
     * a warning — the house posture for the plugin's own config file.
     */
    private void loadSpeedSettings() {
        List<String> warnings = new ArrayList<>();
        speedSettings = EliteSpeedSettings.parse(
                cfgObj("elite-speed.enabled"),
                cfgObj("elite-speed.log-applications"),
                cfgObj("elite-speed.amplifier"),
                cfgObj("elite-speed.duration-ticks"),
                warnings);
        for (String w : warnings) {
            ctx.logger().warning("Config: " + w);
        }
    }

    @Override
    public void onDisable() {
        if (watchTask != null) {
            watchTask.cancel();
            watchTask = null;
        }
        HandlerList.unregisterAll(this);
        if (speedListener != null) {
            HandlerList.unregisterAll(speedListener);
            speedListener = null;
            speedListenerActive = false;
        }
        saveState();
    }

    @Override
    public void reload() {
        loadSpeedSettings();
        loadLadder(false);
    }

    private boolean allowWithPlayers() {
        return cfgBool("allow-reload-with-players-online", false);
    }

    private static String stepText(int n) {
        return n < 1 ? "none (no verified baseline)" : "S" + n;
    }

    // ---------- ladder table (ladder.yml, 0.2.0) ----------

    private File ladderFile() {
        return new File(dataFolder(), "ladder.yml");
    }

    /**
     * Loads (or reloads) the ladder table from ladder.yml under LadderConfig's
     * strict validation. Discipline (Mike's 2.0 trade, Nov 5, 2026): ANY defect
     * refuses the new table whole — on first boot the built-in default table
     * (the shipped values; since 0.2.1, the Nov 5, 2026 retune) runs instead;
     * on reload the last-good table keeps running. A missing file is generated
     * from the bundled default, so a fresh install needs no manual placement.
     */
    private void loadLadder(boolean initial) {
        String when = initial ? "at boot" : "on reload";
        File f = ladderFile();
        boolean generated = false;
        if (!f.exists()) {
            try (InputStream in = ctx.plugin().getResource("elite-ladder.yml")) {
                if (in == null) {
                    throw new IllegalStateException("bundled elite-ladder.yml resource missing from the jar");
                }
                Files.createDirectories(dataFolder().toPath());
                Files.copy(in, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                generated = true;
            } catch (IllegalArgumentException | IllegalStateException | IOException ex) {
                refuseLadder(when, initial, "ladder.yml is missing and the bundled default could not be generated (" + ex.getMessage() + ")");
                return;
            }
        }
        if (!f.exists()) {
            refuseLadder(when, initial, "ladder.yml is missing and the bundled default could not be generated");
            return;
        }
        try {
            YamlConfiguration y = new YamlConfiguration();
            y.load(f);
            Map<String, Object> root = new LinkedHashMap<>();
            ConfigurationSection sec = y.getConfigurationSection(LadderConfig.SECTION);
            root.put(LadderConfig.SECTION, sec == null ? null : sectionToMap(sec));
            LadderTable parsed = LadderConfig.parseRoot(root);
            table = parsed;
            tableSource = "ladder.yml (config)" + (generated ? " — default generated on first boot" : "");
            lastLadderDefect = null;
            tableLoadNote = (initial ? "loaded from ladder.yml at boot" : "reloaded from ladder.yml (accepted)")
                    + (generated ? "; the file did not exist and was generated from the bundled default" : "");
            if (!initial) {
                ctx.logger().info("Ladder table reloaded from ladder.yml and is now live ("
                        + table.step(LadderTable.MAX_STEP).label() + ": " + table.step(LadderTable.MAX_STEP).summary() + ").");
            }
        } catch (LadderConfigException ex) {
            refuseLadder(when, initial, ex.getMessage());
        } catch (InvalidConfigurationException ex) {
            refuseLadder(when, initial, "ladder.yml is not valid YAML: " + oneLine(ex.getMessage()));
        } catch (IOException ex) {
            refuseLadder(when, initial, "ladder.yml could not be read: " + ex.getMessage());
        }
    }

    /** Refusal path: keep last-good (or the built-in default at boot), name the defect loudly. */
    private void refuseLadder(String when, boolean initial, String defect) {
        if (initial) {
            table = LadderTable.builtin();
            tableSource = "built-in default";
        }
        lastLadderDefect = defect;
        tableLoadNote = "REFUSED " + when + ": " + defect
                + (initial ? " — running on the built-in default table (the Nov 5, 2026 retuned values)"
                           : " — previous table kept (" + tableSource + ")");
        ctx.logger().warning("Ladder table REFUSED " + when + ": " + defect
                + (initial ? ". Running on the built-in default table (the Nov 5, 2026 retuned table). Fix ladder.yml and run /eliteladder reload."
                           : ". The previous table stays in force; nothing was changed. Fix ladder.yml and run /eliteladder reload again."));
    }

    private static Map<String, Object> sectionToMap(ConfigurationSection sec) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (String k : sec.getKeys(false)) {
            Object v = sec.get(k);
            if (v instanceof ConfigurationSection sub) {
                v = sectionToMap(sub);
            }
            out.put(k, v);
        }
        return out;
    }

    private static String oneLine(String s) {
        if (s == null) return "unknown parse error";
        int i = s.indexOf('\n');
        return (i >= 0 ? s.substring(0, i) : s).trim();
    }

    // ---------- seal source ----------

    private Integer readSeals() {
        Plugin gg = Bukkit.getPluginManager().getPlugin("ExcelGuildGate");
        if (gg == null) {
            // Fold wave 5 (v61): GuildGate is this pack's
            // guild-gate module now - no standalone plugin
            // exists. Its API class lives in this jar; read it
            // through the pack classloader, but only while the
            // module is actually bound (sealsTotalCount() > 0
            // proves its state is loaded), so a disabled
            // guild-gate module still reads as unavailable.
            try {
                Class<?> c = Class.forName("com.winkreyes.guildgate.api.GuildGateAPI",
                        true, ctx.plugin().getClass().getClassLoader());
                if ((Integer) c.getMethod("sealsTotalCount").invoke(null) <= 0) {
                    return null;
                }
                if (sealsMethod == null) {
                    sealsMethod = c.getMethod("sealsBrokenCount");
                }
                return (Integer) sealsMethod.invoke(null);
            } catch (Exception ex) {
                sealsMethod = null;
                return null;
            }
        }
        if (!gg.isEnabled()) {
            return null;
        }
        try {
            if (sealsMethod == null) {
                Class<?> c = Class.forName("com.winkreyes.guildgate.api.GuildGateAPI", true, gg.getClass().getClassLoader());
                sealsMethod = c.getMethod("sealsBrokenCount");
            }
            return (Integer) sealsMethod.invoke(null);
        } catch (Exception ex) {
            once("seals-read-" + ex.getClass().getSimpleName(), () -> ctx.logger().warning("Could not read GuildGateAPI.sealsBrokenCount(): " + ex));
            sealsMethod = null;
            return null;
        }
    }

    // ---------- files ----------

    private Path mobCombatFile() {
        return new File(new File(ctx.plugin().getDataFolder().getParentFile(), "EliteMobs"), "MobCombatSettings.yml").toPath();
    }

    private Path backupDir() {
        return new File(dataFolder(), "backups").toPath();
    }

    private Map<String, Double> readLive() throws IOException {
        return MobCombatFile.read(new String(Files.readAllBytes(mobCombatFile()), StandardCharsets.UTF_8));
    }

    /** Adopt the live file as the baseline when it equals a ladder step. */
    private void tryBaseline() {
        Map<String, Double> live;
        try {
            live = readLive();
        } catch (IOException | LadderException ex) {
            String why = "cannot read live MobCombatSettings.yml: " + ex.getMessage();
            pendingNote = "REFUSED: " + why;
            once("baseline-" + why, () -> ctx.logger().warning("No baseline, nothing will be applied: " + why));
            return;
        }
        LadderTable active = table;
        int k = active.matchStep(live);
        if (k >= LadderTable.MIN_STEP) {
            appliedStep = k;
            lastResult = "baseline adopted: live file equals S" + k + "-norm";
            saveState();
            ctx.logger().info("Baseline adopted: live MobCombatSettings.yml equals ladder S" + k + "-norm (" + active.step(k).summary() + ").");
            return;
        }
        String why = LadderTable.describeOffLadder(live, active.step(1));
        pendingNote = "REFUSED: " + why + ". Install the S1-norm file first.";
        once("baseline-" + why, () -> ctx.logger().warning("No baseline, nothing will be applied: " + why
                + ". Install the S1-norm MobCombatSettings.yml (sha ff017c5d...) and the ladder starts from there."));
    }

    // ---------- watch ----------

    private void evaluate() {
        if (applying) {
            return;
        }
        Integer seals = readSeals();
        if (seals != null && seals != lastKnownSeals) {
            ctx.logger().info("GuildGate seals observed: " + seals + " of 5" + (lastKnownSeals >= 0 ? " (was " + lastKnownSeals + ")" : ""));
            lastKnownSeals = seals;
            saveState();
        }
        if (appliedStep < LadderTable.MIN_STEP) {
            tryBaseline();
        }
        int online = Bukkit.getOnlinePlayers().size();
        StepPlan.Decision d = StepPlan.decide(true, seals, appliedStep, online, allowWithPlayers());
        switch (d.action()) {
            case DISABLED -> pendingNote = "master switch off";
            case NO_SEAL_SOURCE -> {
                pendingNote = "ExcelGuildGate not available";
                once("no-gg", () -> ctx.logger().warning("ExcelGuildGate not found or not enabled: seal watch idle."));
            }
            case NO_BASELINE -> {
                // pendingNote set by tryBaseline
            }
            case UP_TO_DATE -> pendingNote = "none";
            case WARN_DOWNGRADE -> {
                pendingNote = "none (seal count " + seals + " is below applied S" + appliedStep + "; no step-down)";
                once("down-" + appliedStep + "-" + seals, () -> {
                    String m = "GuildGate seal count (" + seals + ") is below the applied elite step (S" + appliedStep
                            + "). Per policy the ladder never steps down by itself; S" + appliedStep + " stays live until an operator acts.";
                    ctx.logger().warning(m);
                    tellAdmins("&c[EliteLadder] &7" + m);
                });
            }
            case WAIT_FOR_EMPTY -> {
                pendingNote = "S" + d.target() + " waiting for an empty server (" + online + " online)";
                once("wait-" + d.target(), () -> ctx.logger().info("Seal " + seals + " is broken: elite step S" + d.target()
                        + " is pending and will apply when the server is empty (" + online + " online now)."));
            }
            case APPLY -> {
                if (failedLatch) {
                    pendingNote = "S" + d.target() + " BLOCKED after a failed apply; check the log, then /eliteladder retry";
                    once("latch-" + d.target(), () -> ctx.logger().severe("S" + d.target() + " not applied: a previous apply failed. Fix the cause, then /eliteladder retry."));
                    return;
                }
                doApply(d.target(), online);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        // The quitting player still counts during this event; look again one second later.
        Bukkit.getScheduler().runTaskLater(ctx.plugin(), this::evaluate, 20L);
    }

    // ---------- apply ----------

    private void doApply(int target, int online) {
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (em == null || !em.isEnabled()) {
            pendingNote = "S" + target + " waiting: EliteMobs is not enabled";
            once("no-em-" + target, () -> ctx.logger().warning("S" + target + " pending: EliteMobs is not enabled, nothing written."));
            return;
        }
        applying = true;
        int from = appliedStep;
        LadderTable active = table; // one consistent table for the whole apply
        LadderStep to = active.step(target);
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
            FileApplier.Result r = FileApplier.apply(mobCombatFile(), backupDir(), active, from, to, stamp, this::yamlCheck, faults());
            if (!r.ok()) {
                if (r.error() != null && r.error().startsWith("REFUSED")) {
                    lastResult = r.error();
                    pendingNote = "S" + target + " " + r.error();
                    once("refuse-" + target + "-" + r.error(), () -> {
                        ctx.logger().warning("S" + target + " not applied, " + r.error() + ". Nothing was changed.");
                        tellAdmins("&c[EliteLadder] &7S" + target + " not applied: live file is not the expected step. See console.");
                    });
                } else {
                    failedLatch = true;
                    lastResult = "FAILED S" + target + ": " + r.error();
                    pendingNote = "S" + target + " BLOCKED after a failed apply; /eliteladder retry";
                    ctx.logger().severe("S" + target + " apply FAILED: " + r.error() + ". File sha now " + r.shaAfter()
                            + " (before " + r.shaBefore() + "). Applied step stays S" + from + "; no reload was run.");
                    tellAdmins("&c[EliteLadder] &7S" + target + " apply failed and was rolled back. See console.");
                }
                saveState();
                return;
            }
            appliedStep = target;
            lastApplyAt = new SimpleDateFormat("yyyy-MM-dd h:mm:ss a z", Locale.US).format(new Date());
            lastBackup = r.backup() == null ? "none (file already had S" + target + " values)" : r.backup().getFileName().toString();
            lastResult = "OK S" + from + " -> S" + target + " (sha " + r.shaAfter() + ")";
            pendingNote = "none";
            saveState();
            String reload = cfgStr("reload-command", "em reload");
            String line = "EliteLadder applied S" + target + " (from S" + from + ", seals " + lastKnownSeals + ", " + online
                    + " online): " + to.summary() + ". Backup " + lastBackup + ". File sha " + r.shaAfter() + ". Running '" + reload + "'.";
            ctx.logger().info(line);
            Bukkit.getConsoleSender().sendMessage(ChatColor.GOLD + "[EliteLadder] " + ChatColor.GREEN + "Elite step S" + target
                    + " applied (" + to.summary() + ").");
            appendLog(line);
            if (online > 0) {
                tellAdmins("&6[EliteLadder] &aElite step S" + target + " applied with players online (flag on). Reloading EliteMobs.");
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), reload);
            long delay = Math.max(5, cfgInt("post-reload-check-seconds", 20)) * 20L;
            Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> postReloadCheck(to, r.shaAfter()), delay);
        } finally {
            applying = false;
        }
    }

    private FileApplier.Faults faults() {
        String f = System.getProperty(TEST_FAULT_PROPERTY);
        if ("beforeMove".equals(f)) {
            return new FileApplier.Faults() {
                @Override
                public void beforeMove(Path temp) throws IOException {
                    throw new IOException("rig test fault: write failed before move");
                }
            };
        }
        if ("afterMove".equals(f)) {
            return new FileApplier.Faults() {
                @Override
                public void afterMove(Path target) throws IOException {
                    byte[] b = Files.readAllBytes(target);
                    Files.write(target, java.util.Arrays.copyOf(b, b.length / 2));
                }
            };
        }
        return FileApplier.NONE;
    }

    /** Full YAML parse of the written text; top-level key set must be unchanged. */
    private String yamlCheck(String[] beforeAfter) {
        try {
            YamlConfiguration a = new YamlConfiguration();
            a.loadFromString(beforeAfter[0]);
            YamlConfiguration b = new YamlConfiguration();
            b.loadFromString(beforeAfter[1]);
            if (!a.getKeys(false).equals(b.getKeys(false))) {
                return "top-level key set changed";
            }
            return null;
        } catch (InvalidConfigurationException ex) {
            return "YAML parse failed: " + ex.getMessage();
        }
    }

    private void postReloadCheck(LadderStep to, String shaWritten) {
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        try {
            Map<String, Double> live = readLive();
            String sha = FileApplier.shaOf(mobCombatFile());
            boolean ok = LadderTable.matches(live, to);
            String m = "Post-reload check S" + to.step() + ": EliteMobs " + (em != null && em.isEnabled() ? "enabled" : "NOT enabled")
                    + ", file values " + (ok ? "match" : "DIFFER: " + LadderTable.differences(live, to))
                    + ", sha " + sha + (sha.equals(shaWritten) ? " (unchanged by EliteMobs)" : " (EliteMobs rewrote the file; values checked above)");
            if (ok && em != null && em.isEnabled()) {
                ctx.logger().info(m);
            } else {
                ctx.logger().severe(m);
                lastResult = "S" + to.step() + " written but post-reload check failed: " + m;
                saveState();
            }
            appendLog(m);
        } catch (IOException | LadderException ex) {
            ctx.logger().severe("Post-reload check S" + to.step() + " could not read the file: " + ex.getMessage());
        }
    }

    private void appendLog(String line) {
        try {
            Files.createDirectories(dataFolder().toPath());
            String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT).format(new Date());
            Files.writeString(new File(dataFolder(), "apply-log.txt").toPath(), ts + " " + line + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            ctx.logger().warning("Could not append apply-log.txt: " + ex.getMessage());
        }
    }

    private void tellAdmins(String msg) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("exceleliteladder.admin")) {
                p.sendMessage(color(msg));
            }
        }
    }

    private void once(String key, Runnable r) {
        if (loggedOnce.add(key)) {
            r.run();
        }
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    // ---------- state ----------

    private File stateFile() {
        return new File(dataFolder(), "state.yml");
    }

    private void loadState() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile());
        appliedStep = y.getInt("appliedStep", 0);
        lastKnownSeals = y.getInt("lastKnownSeals", -1);
        lastResult = y.getString("lastResult", "none yet");
        lastApplyAt = y.getString("lastApplyAt", "never");
        lastBackup = y.getString("lastBackup", "none");
        failedLatch = y.getBoolean("failedLatch", false);
    }

    private void saveState() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("appliedStep", appliedStep);
        y.set("lastKnownSeals", lastKnownSeals);
        y.set("lastResult", lastResult);
        y.set("lastApplyAt", lastApplyAt);
        y.set("lastBackup", lastBackup);
        y.set("failedLatch", failedLatch);
        try {
            dataFolder().mkdirs();
            y.save(stateFile());
        } catch (IOException ex) {
            ctx.logger().warning("Could not save state.yml: " + ex.getMessage());
        }
    }

    // ---------- command ----------

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        String sub = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> {
                Integer seals = readSeals();
                LadderTable active = table;
                String liveText;
                try {
                    Map<String, Double> live = readLive();
                    int k = active.matchStep(live);
                    liveText = k > 0 ? "S" + k + "-norm" : "OFF LADDER (" + LadderTable.describeOffLadder(live, active.step(Math.max(1, appliedStep))) + ")";
                } catch (IOException | LadderException ex) {
                    liveText = "unreadable (" + ex.getMessage() + ")";
                }
                s.sendMessage(color("&6EliteLadder &7status"));
                s.sendMessage(color("&7Current seals: &f" + (seals == null ? "unknown (ExcelGuildGate missing)" : seals + " of 5")));
                s.sendMessage(color("&7Applied step: &f" + stepText(appliedStep)));
                s.sendMessage(color("&7Ladder table: &f" + tableSource));
                s.sendMessage(color("&7Table load: &f" + tableLoadNote));
                for (LadderStep st : active.steps()) {
                    s.sendMessage(color("&7  " + st.label() + ": &f" + st.summary()));
                }
                s.sendMessage(color("&7Live file: &f" + liveText));
                s.sendMessage(color("&7Elite speed: &f" + speedSettings.describe()
                        + (speedSettings.enabled() && !speedListenerActive ? " (listener inactive: EliteMobs not enabled)" : "")));
                s.sendMessage(color("&7Pending: &f" + pendingNote));
                s.sendMessage(color("&7Last result: &f" + lastResult));
                s.sendMessage(color("&7Last apply: &f" + lastApplyAt + " &7backup &f" + lastBackup));
                s.sendMessage(color("&7Reload with players online: &f" + (allowWithPlayers() ? "ALLOWED" : "off")
                        + " &7| players online: &f" + Bukkit.getOnlinePlayers().size()));
                return true;
            }
            case "retry" -> {
                failedLatch = false;
                loggedOnce.clear();
                saveState();
                s.sendMessage(color("&aFailure latch cleared. Checking now."));
                evaluate();
                return true;
            }
            case "check" -> {
                loggedOnce.clear();
                evaluate();
                s.sendMessage(color("&7Checked. Pending: &f" + pendingNote));
                return true;
            }
            case "reload" -> {
                ctx.plugin().reloadConfig();
                loadSpeedSettings();
                loadLadder(false);
                if (lastLadderDefect != null) {
                    s.sendMessage(color("&c[EliteLadder] &7ladder.yml REFUSED: " + lastLadderDefect
                            + ". Previous table kept (" + tableSource + "); nothing was changed."));
                } else {
                    s.sendMessage(color("&a[EliteLadder] &7Ladder table reloaded from ladder.yml and is now live:"));
                    for (LadderStep st : table.steps()) {
                        s.sendMessage(color("&7  " + st.label() + ": &f" + st.summary()));
                    }
                    evaluate();
                    s.sendMessage(color("&7Checked against the new table. Pending: &f" + pendingNote));
                }
                return true;
            }
            default -> {
                s.sendMessage(color("&7Usage: /eliteladder status | check | retry | reload"));
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String o : List.of("status", "check", "retry", "reload")) {
                if (o.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(o);
                }
            }
        }
        return out;
    }
}
