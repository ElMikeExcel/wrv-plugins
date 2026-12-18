/* Excel WRV maintained source; original attribution and license preserved. */ // Excel — WRV custom plugin source; original identity and credits preserved.
package excelemfixes.sealalerts;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import excelemfixes.shared.SealLogFeed;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.logging.Logger;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

/**
 * ExcelSealAlerts: the server pushes seal events to the seal watch webhook.
 * Sources: console taps on ExcelSealLog / ExcelGuildGate / ExcelBossTrial
 * (their own log lines, as they happen), plus an off-thread re-read of the
 * GuildGate and BossTrial state files every statePollSeconds. Never changes
 * gameplay, never cancels events, never posts on the main thread.
 *
 * THE FOLD (consolidation programme D245/D246, fold wave 4, Dec 4,
 * 2026): this class is the standalone ExcelSealAlerts 0.1.3's main
 * class, ported class for class as this pack's seal-alerts module
 * (module id seal-alerts). Behaviour is 0.1.3's; the /sealalerts
 * command, its reply shapes and the excelsealalerts.admin
 * permission node are exactly the standalone's (the status reply's
 * version is the fold source version, kept in the VERSION
 * constant, so it still reads "ExcelSealAlerts 0.1.3").
 *
 * OWNER-USABILITY (D246): this is an INTERNAL module - it ships
 * DISABLED (modules.seal-alerts.enabled: false) and is turned on
 * only by the server owner. Toggleable (off means no listener,
 * no tap, no task and no command is registered) and
 * config-driven (every key is read from the modules.seal-alerts
 * section of the pack config only, which nests the standalone's
 * root keys; a missing section means all defaults).
 * SECRETS (D246): the shipped webhook.url and webhook.key are
 * EMPTY - no credential ships in the pack. The live values are
 * supplied only through the live server config at install time
 * (the standalone's live config on the server already holds
 * them; they are never written into the pack, its repo or any
 * record). While either value is empty or a placeholder, the
 * module runs but holds every event in outbox.jsonl and posts
 * nothing - the standalone's own placeholder behaviour.
 *
 * STATE + MIGRATION: the module's state lives in its own folder
 * plugins/ExcelEMFixes/seal-alerts/ (data.yml, outbox.jsonl).
 * On first enable, any of those files still only in the retired
 * standalone's folder plugins/ExcelSealAlerts/ is copied
 * byte-identical (see migrateLegacyState); the legacy folder is
 * never written or removed. The state poll still reads the
 * ExcelGuildGate / ExcelBossTrial state files from the plugins
 * folder, exactly as the standalone did.
 *
 * TAP NOTE (fold consequence, stated plainly): the standalone
 * tapped the loggers of the ExcelEMSealLog, ExcelGuildGate and
 * ExcelBossTrial PLUGINS by name. ExcelBossTrial is still a
 * standalone plugin and is tapped exactly as before. WAVE 5
 * UPDATE (v61): ExcelGuildGate is now this pack's guild-gate
 * module, so the ExcelGuildGate tap likewise no longer
 * attaches - the module's lines ride the pack logger, not a
 * GuildGate plugin logger - while its state poll reads the
 * module's state file (plugins/ExcelEMFixes/guild-gate/state.yml)
 * first, exactly the data the tap used to corroborate.
 * WAVE 4B UPDATE (v62): ExcelEMSealLog is now this pack's
 * seal-log module. There is no standalone plugin logger to
 * tap, so the seal-log module publishes every line it logs,
 * raw, to the in-pack SealLogFeed (excelemfixes.shared) and
 * this module subscribes under the SAME tap name
 * "ExcelEMSealLog": the READY line, /sealalerts status and
 * the heartbeat list it in taps/Watching exactly as before,
 * the SealParser receives byte-identical lines, and
 * server_started plugins_ok counts it. (If a standalone
 * ExcelEMSealLog plugin is somehow also present, its logger
 * tap is used and the feed tap stands down.) The BossTrial
 * feed, the state poll and the heartbeat are unaffected.
 */
public final class SealAlertsModule implements FixModule, Listener, CommandExecutor {
    static final List<String> TAPPED = List.of("ExcelEMSealLog", "ExcelGuildGate", "ExcelBossTrial");
    static final String VERSION = "0.1.3";
    private ModuleContext ctx;
    private volatile boolean moduleEnabled;
    private final Map<String, Handler> taps = new LinkedHashMap<>();
    /** Wave 4b (v62): the in-pack seal-log feed tap, subscribed
     *  under the ExcelEMSealLog name while the seal-log module
     *  is the line source (see the TAP NOTE above). */
    private boolean sealLogFeedTap;
    private final BiConsumer<String, Long> sealLogFeedSub = (msg, ms) -> onSealLogLine(msg, ms);

    /** One raw seal-log line from the in-pack feed tap. */
    private void onSealLogLine(String msg, long ms) {
        if (parser != null && sender != null) parser.accept("ExcelEMSealLog", msg, ms, sender::enqueue);
    }

    /** Every source currently watched, in TAPPED order: plugin
     *  logger taps plus the in-pack seal-log feed tap. */
    private List<String> watching() {
        List<String> w = new ArrayList<>();
        for (String n : TAPPED) {
            if (taps.containsKey(n) || (n.equals("ExcelEMSealLog") && sealLogFeedTap)) w.add(n);
        }
        return w;
    }
    private WebhookSender sender; private SealParser parser; private StateWatch watch; private Names names;
    private ZoneId zone; private LocalTime hbTime; private boolean hbEnabled;
    private final List<BukkitTask> tasks = new ArrayList<>();
    private YamlConfiguration data; private File dataFile;
    private long startedMs; private boolean wasUnclean; private String lastAliveBefore;
    private volatile boolean firstPollDone;
    private boolean firstRun;

    @Override
    public String id() {
        return "seal-alerts";
    }

    @Override
    public String displayName() {
        return "Seal Alerts";
    }

    @Override public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        this.moduleEnabled = true;
        migrateLegacyState();
        startedMs = System.currentTimeMillis();
        dataFile = new File(dataFolder(), "data.yml");
        firstRun = !dataFile.exists();
        data = YamlConfiguration.loadConfiguration(dataFile);
        wasUnclean = data.getBoolean("running", false);
        lastAliveBefore = data.getString("lastAlive");
        sender = new WebhookSender(readSettings(), new File(dataFolder(), "outbox.jsonl"), logger());
        applyConfig();
        watch.baseline(data.contains("baseline.broken") ? data.getStringList("baseline.broken") : null,
                       data.contains("baseline.cooling") ? data.getStringList("baseline.cooling") : null);
        sender.start();
        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        for (String n : TAPPED) { Plugin p = Bukkit.getPluginManager().getPlugin(n); if (p != null && p.isEnabled()) tap(p); }
        sealLogFeedTap = !taps.containsKey("ExcelEMSealLog") && SealLogFeed.publisherActive();
        if (sealLogFeedTap) SealLogFeed.subscribe(sealLogFeedSub);
        setData("running", true);
        long poll = 20L * Math.max(30, Math.min(60, cfgInt("statePollSeconds", 30)));
        tasks.add(Bukkit.getScheduler().runTaskTimerAsynchronously(ctx.plugin(), this::pollState, 40L, poll));
        tasks.add(Bukkit.getScheduler().runTaskTimerAsynchronously(ctx.plugin(), this::minuteTick, 600L, 600L)); // every 30 s
        ctx.registerCommand("sealalerts", List.of(), "/sealalerts <status|test|flush|reload|diagnostics>", this);
        logger().info("READY version=" + VERSION + " taps=" + watching()
                + " webhook=" + (WebhookSender.problem(sender.settings()) == null ? "configured" : "NOT configured (" + WebhookSender.problem(sender.settings()) + ")")
                + " batch=" + sender.settings().batchSeconds + "s heartbeat=" + (hbEnabled ? hbTime + " " + zone : "off"));
    }

    @Override public void onDisable() {
        HandlerList.unregisterAll(this);
        if (sealLogFeedTap) { SealLogFeed.unsubscribe(sealLogFeedSub); sealLogFeedTap = false; }
        moduleEnabled = false;
        for (BukkitTask t : tasks) t.cancel(); tasks.clear();
        untapAll();
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("type", "server_stopping"); ev.put("time", now());
        ev.put("uptime", StateWatch.left(System.currentTimeMillis() - startedMs));
        List<String> open = parser == null ? List.of() : parser.openFights();
        if (!open.isEmpty()) ev.put("open_fights", open);
        if (sender != null) sender.shutdown(ev);
        if (data != null) synchronized (data) {
            data.set("running", false); data.set("lastAlive", now());
            if (watch != null) { data.set("baseline.broken", new ArrayList<>(watch.brokenNow())); data.set("baseline.cooling", new ArrayList<>(watch.coolingNow())); }
            try { data.save(dataFile); } catch (Exception e) { logger().warning("Could not save data.yml: " + e.getMessage()); }
        }
    }

    private WebhookSender.Settings readSettings() {
        WebhookSender.Settings s = new WebhookSender.Settings();
        s.url = cfgStr("webhook.url", ""); s.key = cfgStr("webhook.key", "");
        s.header = cfgStr("webhook.header", "Authorization");
        s.prefix = cfgStr("webhook.prefix", "Authorization".equalsIgnoreCase(s.header) ? "Bearer " : "");
        s.timeoutSeconds = Math.max(2, Math.min(30, cfgInt("webhook.timeoutSeconds", 10)));
        s.maxAttempts = Math.max(1, Math.min(10, cfgInt("webhook.maxAttempts", 5)));
        List<Integer> bo = cfgIntList("webhook.backoffSeconds"); if (!bo.isEmpty()) s.backoffSeconds = bo;
        s.batchSeconds = Math.max(0, cfgInt("batchSeconds", 600));
        List<String> im = cfgStrList("immediateTypes"); if (!im.isEmpty()) s.immediate = new HashSet<>(im);
        s.source = cfgStr("source", "wrv-sealwatch");
        s.sender = "ExcelSealAlerts 0.1.0 (server plugin)"; // Excel: preserve deployed wire identity during diagnostics.
        try { s.zone = ZoneId.of(cfgStr("heartbeat.zone", "America/Chicago")); } catch (Exception e) { s.zone = ZoneId.of("America/Chicago"); }
        return s;
    }
    private void applyConfig() {
        WebhookSender.Settings s = sender.settings(); zone = s.zone;
        hbEnabled = cfgBool("heartbeat.enabled", true);
        try { hbTime = LocalTime.parse(cfgStr("heartbeat.time", "08:00")); } catch (Exception e) { hbTime = LocalTime.of(8, 0); }
        Map<String, String> labels = new HashMap<>();
        ConfigurationSection ls = cfgSection("players.labels");
        if (ls != null) for (String k : ls.getKeys(false)) labels.put(k, ls.getString(k));
        names = new Names(cfgStr("players.mode", "gamertag"), labels);
        if (parser == null) parser = new SealParser(names, zone); else parser.names(names);
        if (watch == null) watch = new StateWatch(names, zone); else watch.names(names);
    }

    // ------------------------------------------------------------------
    // Module plumbing (fold glue, not standalone behaviour).
    // ------------------------------------------------------------------

    /** The pack plugin (registration / scheduler handle). */
    public JavaPlugin plugin() {
        return ctx.plugin();
    }

    /** The pack logger. */
    public Logger logger() {
        return ctx.logger();
    }

    /** The module's own config section (modules.seal-alerts), or
     *  null. The section nests the standalone's ROOT keys
     *  (webhook.*, batchSeconds, ...), so every read below uses
     *  the standalone's exact path and default. */
    private ConfigurationSection config() {
        return ctx == null ? null : ctx.moduleConfig();
    }

    private String cfgStr(String key, String def) {
        ConfigurationSection s = config();
        return s == null ? def : s.getString(key, def);
    }

    private int cfgInt(String key, int def) {
        ConfigurationSection s = config();
        return s == null ? def : s.getInt(key, def);
    }

    private boolean cfgBool(String key, boolean def) {
        ConfigurationSection s = config();
        return s == null ? def : s.getBoolean(key, def);
    }

    private List<Integer> cfgIntList(String key) {
        ConfigurationSection s = config();
        return s == null ? List.of() : s.getIntegerList(key);
    }

    private List<String> cfgStrList(String key) {
        ConfigurationSection s = config();
        return s == null ? List.of() : s.getStringList(key);
    }

    private ConfigurationSection cfgSection(String key) {
        ConfigurationSection s = config();
        return s == null ? null : s.getConfigurationSection(key);
    }

    /** Module data folder: plugins/ExcelEMFixes/seal-alerts/. */
    private File dataFolder() {
        return new File(ctx.plugin().getDataFolder(), "seal-alerts");
    }

    /** The server's plugins/ folder (state files of the still-
     *  standalone ExcelGuildGate / ExcelBossTrial live there). */
    private File pluginsFolder() {
        return ctx.plugin().getDataFolder().getParentFile();
    }

    /**
     * First-enable migration (elite-ladder pattern): if the
     * module folder lacks data.yml / outbox.jsonl and the
     * retired standalone's folder plugins/ExcelSealAlerts/
     * still holds them, copy them BYTE-IDENTICAL and log each
     * copy with size + SHA-256. The legacy folder is never
     * written or removed.
     */
    private void migrateLegacyState() {
        File legacy = new File(pluginsFolder(), "ExcelSealAlerts");
        if (!legacy.isDirectory()) {
            return;
        }
        for (String name : List.of("data.yml", "outbox.jsonl")) {
            File dst = new File(dataFolder(), name);
            File src = new File(legacy, name);
            if (dst.exists() || !src.isFile()) {
                continue;
            }
            try {
                java.nio.file.Files.createDirectories(dataFolder().toPath());
                java.nio.file.Files.copy(src.toPath(), dst.toPath());
                logger().info("SEAL-ALERTS MIGRATION: copied legacy " + name + " ("
                        + java.nio.file.Files.size(dst.toPath()) + " B, sha256 " + sha256(dst.toPath()) + ")");
            } catch (java.io.IOException ex) {
                logger().warning("SEAL-ALERTS MIGRATION: could not copy legacy " + name + ": " + ex.getMessage());
            }
        }
    }

    private static String sha256(java.nio.file.Path path) throws java.io.IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(java.nio.file.Files.readAllBytes(path)));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            return "unavailable";
        }
    }

    // ---------------------------------------------------------------- taps
    private void tap(Plugin p) {
        String name = p.getName();
        if (!TAPPED.contains(name) || taps.containsKey(name)) return;
        Handler h = new Handler() {
            @Override public void publish(LogRecord r) {
                try {
                    String msg = r.getMessage();
                    if (msg == null) return;
                    if (r.getParameters() != null && r.getParameters().length > 0) msg = java.text.MessageFormat.format(msg, r.getParameters());
                    parser.accept(name, msg, r.getMillis(), sender::enqueue);
                } catch (Throwable ignored) { } // never disturb the tapped plugin's logging
            }
            @Override public void flush() { }
            @Override public void close() { }
        };
        h.setLevel(java.util.logging.Level.ALL);
        p.getLogger().addHandler(h);
        taps.put(name, h);
    }
    private void untap(String name) {
        Handler h = taps.remove(name); if (h == null) return;
        Plugin p = Bukkit.getPluginManager().getPlugin(name);
        if (p != null) p.getLogger().removeHandler(h);
    }
    private void untapAll() { for (String n : new ArrayList<>(taps.keySet())) untap(n); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginEnable(PluginEnableEvent e) { if (TAPPED.contains(e.getPlugin().getName())) tap(e.getPlugin()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginDisable(PluginDisableEvent e) { if (TAPPED.contains(e.getPlugin().getName())) untap(e.getPlugin().getName()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerLoad(ServerLoadEvent e) {
        if (e.getType() != ServerLoadEvent.LoadType.STARTUP) return;
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("type", "server_started"); ev.put("time", now());
        ev.put("previous_stop", wasUnclean ? "unclean: the server stopped without shutting this plugin down (crash, kill or host restart); last seen alive "
                + (lastAliveBefore == null ? "unknown" : lastAliveBefore) : (firstRun ? "none (first start with ExcelSealAlerts)" : "clean"));
        ev.put("plugins_ok", watching().containsAll(TAPPED));
        List<String> missing = new ArrayList<>(TAPPED); missing.removeAll(watching());
        if (!missing.isEmpty()) ev.put("not_watching", missing);
        Bukkit.getScheduler().runTaskLaterAsynchronously(ctx.plugin(), () -> {
            pollState(); // fills seal counts
            StateWatch.Snapshot s = watch.latest;
            if (s != null && s.broken != null) ev.put("seals_broken", s.broken.size() + "/" + s.total);
            sender.enqueue(ev);
        }, 20L);
    }

    // ---------------------------------------------------------------- state poll (async)
    private synchronized void pollState() {
        try {
            // Fold wave 5 (v61): the guild-gate module's state
            // lives in the pack data folder; the legacy
            // standalone path is the fallback when the module
            // file does not exist.
            File gg = new File(pluginsFolder(), "ExcelEMFixes/guild-gate/state.yml");
            if (!gg.isFile()) {
                gg = new File(pluginsFolder(), "ExcelGuildGate/state.yml");
            }
            File bt = new File(pluginsFolder(), "ExcelBossTrial/state.yml");
            Map<String, String> broken = null; int total = 5;
            if (gg.isFile()) {
                YamlConfiguration y = new YamlConfiguration(); y.load(gg);
                ConfigurationSection seals = y.getConfigurationSection("seals");
                if (seals != null) {
                    broken = new TreeMap<>(); total = Math.max(1, seals.getKeys(false).size());
                    for (String k : seals.getKeys(false)) {
                        Object b = seals.get(k + ".broken");
                        if (Boolean.TRUE.equals(b) || (b instanceof Number n && n.intValue() != 0)) broken.put(k, seals.getString(k + ".killer"));
                    }
                }
            }
            Map<String, Long> cds = null;
            if (bt.isFile()) {
                YamlConfiguration y = new YamlConfiguration(); y.load(bt);
                cds = new TreeMap<>();
                ConfigurationSection c = y.getConfigurationSection("cooldowns");
                if (c != null) for (String k : c.getKeys(false)) cds.put(k, c.getLong(k));
            }
            long now = System.currentTimeMillis();
            boolean whileOff = !firstPollDone;
            watch.observe(new StateWatch.Snapshot(broken, cds, total), now,
                    now - parser.lastSealBrokeMs < 180_000L, now - parser.lastAdminMs < 180_000L,
                    parser.cooldownAnnounced, whileOff, sender::enqueue);
            firstPollDone = true;
        } catch (Exception ex) {
            logger().fine("state poll skipped: " + ex.getMessage()); // a file mid-write; next poll catches up
        }
    }

    // ---------------------------------------------------------------- every 30 s (async)
    private void minuteTick() {
        long now = System.currentTimeMillis();
        parser.sweep(now, sender::enqueue);
        setData("lastAlive", now());
        if (!hbEnabled) return;
        ZonedDateTime z = ZonedDateTime.now(zone);
        String today = z.toLocalDate().toString(); String lastHb; synchronized (data) { lastHb = data.getString("lastHeartbeatDate"); }
        if (z.toLocalTime().isBefore(hbTime) || today.equals(lastHb)) return;
        setData("lastHeartbeatDate", today);
        boolean late = z.toLocalTime().isAfter(hbTime.plusMinutes(5));
        Bukkit.getScheduler().runTask(ctx.plugin(), () -> { // read the online count / TPS on the main thread, then post off it
            int online = Bukkit.getOnlinePlayers().size(); double tps = Bukkit.getTPS()[0];
            Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> sender.enqueue(heartbeat(online, tps, late)));
        });
    }
    Map<String, Object> heartbeat(int online, double tps, boolean late) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("type", "heartbeat"); ev.put("time", now());
        if (late) ev.put("note", "sent late: the server was not running at " + hbTime);
        StateWatch.Snapshot s = watch.latest;
        if (s != null && s.broken != null) { ev.put("seals_broken", s.broken.size() + "/" + s.total); ev.put("broken", new ArrayList<>(s.broken.keySet())); ev.put("guild", s.broken.size() >= s.total ? "OPEN" : "LOCKED"); }
        if (s != null && s.cooldowns != null) {
            Map<String, Object> cd = new TreeMap<>(); long n = System.currentTimeMillis();
            s.cooldowns.forEach((k, v) -> { if (v != null && v > n) cd.put(SealParser.fightKey(k), StateWatch.left(v - n) + " left"); });
            ev.put("cooldowns", cd);
        }
        ev.put("open_fights", parser.openFights());
        ev.put("players_online", online); ev.put("tps", Math.round(tps * 10) / 10.0);
        ev.put("uptime", StateWatch.left(System.currentTimeMillis() - startedMs));
        ev.put("watching", watching());
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("posts_ok", sender.postsOk); h.put("posts_failed", sender.postsFailed); h.put("held_events", sender.heldCount());
        if (sender.lastError != null) h.put("last_error", sender.lastError);
        ev.put("alerts_health", h);
        ev.put("next_heartbeat", ZonedDateTime.now(zone).toLocalDate().plusDays(1).atTime(hbTime).atZone(zone).format(DateTimeFormatter.ofPattern("h:mm a z MMM d", Locale.US)));
        return ev;
    }

    private String now() { return ZonedDateTime.now(zone).format(DateTimeFormatter.ofPattern("h:mm a z MMM d", Locale.US)); }
    private void setData(String k, Object v) {
        String snapshot; synchronized (data) { data.set(k, v); snapshot = data.saveToString(); }
        Runnable w = () -> { synchronized (dataFile) { try { java.nio.file.Files.writeString(dataFile.toPath(), snapshot); } catch (Exception ignored) { } } };
        if (moduleEnabled && Bukkit.isPrimaryThread()) Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), w); else w.run();
    }

    // ---------------------------------------------------------------- command
    @Override public boolean onCommand(CommandSender cs, Command cmd, String label, String[] a) {
        String sub = a.length == 0 ? "status" : a[0].toLowerCase(Locale.ROOT);
        if (sub.equals("diagnostics")) {
            // Console only, not players, command blocks, or remote-console senders.
            if (!(cs instanceof ConsoleCommandSender)) {
                cs.sendMessage("ExcelSealAlerts diagnostics is console-only."); return true;
            }
            if (a.length != 2 || !Set.of("enable", "disable", "status").contains(a[1].toLowerCase(Locale.ROOT))) {
                cs.sendMessage("Usage: sealalerts diagnostics <enable|disable|status>"); return true;
            }
            String action = a[1].toLowerCase(Locale.ROOT);
            if (action.equals("enable")) sender.diagnostics(true);
            if (action.equals("disable")) sender.diagnostics(false);
            cs.sendMessage("ExcelSealAlerts response hints: " + (sender.diagnosticsEnabled() ? "ON" : "OFF")
                    + " (runtime only; no send, flush, replay or config write).");
            return true;
        }
        switch (sub) {
            case "test" -> {
                Map<String, Object> ev = new LinkedHashMap<>(); ev.put("type", "test"); ev.put("detail", "manual test from /sealalerts test"); ev.put("time", now());
                sender.enqueue(ev); cs.sendMessage("§aTest event queued; it posts within a few seconds. Check /sealalerts status.");
            }
            case "flush" -> { sender.requestFlush(); cs.sendMessage("§aFlush requested."); }
            case "reload" -> {
                sender.settings(readSettings()); applyConfig(); // fold: reloadConfig() -> re-read of the module section
                String p = WebhookSender.problem(sender.settings());
                cs.sendMessage(p == null ? "§aReloaded. Webhook configured; held events will go out now." : "§eReloaded. Not posting: " + p + ".");
                if (p == null) sender.requestFlush();
            }
            default -> {
                String p = WebhookSender.problem(sender.settings());
                cs.sendMessage("§6ExcelSealAlerts " + VERSION);
                cs.sendMessage("§7Webhook: " + (p == null ? "§aconfigured" : "§c" + p));
                cs.sendMessage("§7Watching: §f" + watching() + "§7, open fights: §f" + parser.openFights());
                cs.sendMessage("§7Queued: §f" + sender.pendingCount() + "§7, held: §f" + sender.heldCount() + "§7, posts ok/failed: §f" + sender.postsOk + "/" + sender.postsFailed
                        + (sender.lastOkMs > 0 ? "§7, last ok " + sender.fmt(sender.lastOkMs) : ""));
                if (sender.lastError != null) cs.sendMessage("§7Last error: §f" + sender.lastError);
                cs.sendMessage("§7Heartbeat: §f" + (hbEnabled ? hbTime + " " + zone : "off") + "§7, batch: §f" + sender.settings().batchSeconds + "s");
            }
        }
        return true;
    }
}
