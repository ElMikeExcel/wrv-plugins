package excelemfixes.arenacheckpoints;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import excelemfixes.shared.Views;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * The arena-checkpoints module (module id arena-checkpoints;
 * command /arenacheckpoint): let a player who has already
 * fought deep into an EliteMobs arena START a later run at
 * a checkpoint wave instead of replaying every early wave.
 *
 * WHY THIS MODULE EXISTS (the REASON — player request,
 * Nov 30, 2026): Jester asked in a Discord DM whether League
 * arena rounds can be skipped. Verified against the live
 * arena configs the same night: the League arenas are
 * EliteMobs arenas with waveCount 50 and intermission waves
 * every 5, and stock EliteMobs (read from the live 10.9.17
 * jar's bytecode — RESEARCH.md in the build record) has NO
 * starting-wave, checkpoint or skip setting of any kind:
 * every match starts at wave 1, always. Mike approved the
 * custom build Nov 30, 2026 with three terms:
 *  1. checkpoints sit on the arenas' intermission waves
 *     (every 5 waves);
 *  2. a checkpoint unlocks per player, per arena, only
 *     after that player has REACHED that wave in a previous
 *     run of that arena — first-time runs start at wave 1;
 *  3. skipped waves pay NOTHING — rewards begin with the
 *     first wave actually fought.
 *
 * HOW IT WORKS: the module remembers each player's highest
 * wave reached per arena (observed from EliteMobs' own
 * arena instances; nothing in EliteMobs' files or data is
 * ever written). When a player with an unlocked checkpoint
 * joins an arena that has not started, a picker (one shared
 * view rendered as a Java chest GUI or a Bedrock form by
 * the pack's MenuRenderer) offers wave 1 or any unlocked
 * checkpoint. At ArenaStartEvent the bridge computes the
 * group's start wave — the MINIMUM of the starting
 * players' picks, each capped by that player's own unlock,
 * so nobody is carried past a checkpoint they have not
 * earned and an unpicked starter keeps the match at wave 1
 * — and, one tick later, repositions the match's wave
 * counter to that wave, before EliteMobs' delayed first
 * spawn reads it. Term 3 holds by construction: EliteMobs
 * pays, on entering a wave, the rewards keyed to the wave
 * just finished, so the stock first wave transition of a
 * checkpoint run pays wave 0 (exactly what a normal start
 * pays), the first wave FOUGHT is the checkpoint wave, and
 * its clear pays its own full table. Skipped waves — the
 * seam wave just before the checkpoint included — are
 * never entered and never paid. There is deliberately NO
 * reward-suppression code in this module. (v43 wrote the
 * counter inside the event instead, which made the first
 * transition pay the seam wave in solo matches — the
 * contributor gate is skipped when a match has one
 * player; fixed in v44 after the Dec 1, 2026 live
 * self-test caught it. See FIX-SEAMLEAK-RECORD.md.)
 *
 * OWNER-USABILITY: toggleable
 * (modules.arena-checkpoints.enabled) and config-driven
 * (fallback checkpoint interval, picker delay, reach poll,
 * save throttle). It scopes to EliteMobs arenas GENERALLY:
 * arenas are discovered from EliteMobs' own loaded arena
 * configs at runtime and checkpoint waves come from each
 * arena's own intermission list — no arena, world or pack
 * is named in code or shipped defaults. EliteMobs is the
 * pack's existing softdepend: absent, or if a future
 * EliteMobs renames the one private field the seam writes,
 * the module logs one line and stands down — arenas behave
 * exactly as stock. With the module off, /arenacheckpoint
 * does not exist and the unlock data file is left in place
 * so re-enabling restores unlocks.
 */
public final class ArenaCheckpointsModule implements FixModule, CommandExecutor, TabCompleter {

    public static final String HANDLER_PREFIX = "arenacheckpoints";
    private static final String DATA_FILE = "arena-checkpoints.yml";

    private ModuleContext ctx;
    private volatile ArenaCheckpointSettings settings = ArenaCheckpointSettings.defaults();
    private volatile UnlockBook book = new UnlockBook();
    private EmArenaBridge bridge;
    private BukkitTask pollTask;
    private BukkitTask saveTask;
    private volatile boolean dirty = false;
    private boolean seamWarned = false;

    @Override
    public String id() {
        return "arena-checkpoints";
    }

    @Override
    public String displayName() {
        return "Arena Checkpoints";
    }

    // ------------------------------------------------ lifecycle

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        settings = loadSettings();
        loadBook();
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (em == null || !em.isEnabled()) {
            ctx.logger().info("[arena-checkpoints] EliteMobs not present; module idles.");
            return;
        }
        // Only now is EmArenaBridge loaded — it is the only
        // class in this package that imports EliteMobs types.
        bridge = new EmArenaBridge(this);
        if (!bridge.seamAvailable()) {
            ctx.logger().warning("[arena-checkpoints] EliteMobs ArenaInstance has no "
                    + "currentWave field (version drift?); checkpoint starts stand down, "
                    + "arenas run stock.");
            bridge = null;
            return;
        }
        Bukkit.getPluginManager().registerEvents(bridge, ctx.plugin());
        ctx.renderer().registerHandler(HANDLER_PREFIX, this::onMenuAction);
        ctx.registerCommand("arenacheckpoint", List.of("arenacp"),
                "/arenacheckpoint [status]", this);
        int poll = settings.reachPollTicks();
        pollTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(),
                () -> { bridge.pollReach(); bridge.prune(); }, poll, poll);
        int throttle = settings.saveThrottleSeconds();
        if (throttle > 0) {
            long period = Math.max(20L, throttle * 20L);
            saveTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(),
                    () -> { if (dirty) saveBook(); }, period, period);
        }
        ctx.logger().info("[arena-checkpoints] enabled: checkpoint starts on, "
                + book.size() + " reach record(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (pollTask != null) { pollTask.cancel(); pollTask = null; }
        if (saveTask != null) { saveTask.cancel(); saveTask = null; }
        if (bridge != null) {
            HandlerList.unregisterAll(bridge);
            bridge = null;
        }
        if (ctx != null) ctx.renderer().unregisterHandler(HANDLER_PREFIX);
        saveBook();
    }

    @Override
    public void reload() {
        settings = loadSettings();
        loadBook();
    }

    // ------------------------------------------------ accessors for the bridge

    ArenaCheckpointSettings settings() { return settings; }

    UnlockBook book() { return book; }

    JavaPlugin plugin() { return ctx.plugin(); }

    Logger logger() { return ctx.logger(); }

    void logSeamFailure(Exception e) {
        if (!seamWarned) {
            seamWarned = true;
            ctx.logger().warning("[arena-checkpoints] could not set the arena wave "
                    + "counter (" + e.getClass().getSimpleName() + "); checkpoint "
                    + "starts stand down for this boot, arenas run stock.");
        }
    }

    /** Record a reach; persists (throttled) when the record rose. */
    void recordReach(UUID player, String arena, int wave) {
        if (book.recordReach(player, arena, wave)) dirty = true;
    }

    // ------------------------------------------------ picker

    /** Open the checkpoint picker for a player waiting in an arena. */
    void openPicker(Player player) {
        if (bridge == null) return;
        Views.View view = pickerView(player);
        if (view != null) ctx.renderer().open(player, view);
    }

    private Views.View pickerView(Player player) {
        EmArenaBridge.ArenaFacts facts = bridge.factsOf(player);
        if (facts == null) return null;
        List<Integer> checkpoints = facts.checkpoints();
        int reach = book.reach(player.getUniqueId(), facts.key());
        List<Integer> unlocked = CheckpointMath.unlocked(reach, checkpoints);
        if (unlocked.isEmpty()) return null;
        String arena = facts.name();
        int current = bridge.selectionOf(player);
        List<Views.Button> buttons = new ArrayList<>();
        buttons.add(Views.Button.content(HANDLER_PREFIX + ":pick:1",
                (current == 1 ? "§a▶ " : "") + "Start at Wave 1", "WOODEN_SWORD",
                List.of("§7The full run, from the top.",
                        "§7Every wave pays as normal.")));
        for (int cp : unlocked) {
            buttons.add(Views.Button.content(HANDLER_PREFIX + ":pick:" + cp,
                    (current == cp ? "§a▶ " : "") + "Start at Wave " + cp, "IRON_SWORD",
                    List.of("§7You reached wave " + reach + " here before.",
                            "§7Waves before " + cp + " are skipped —",
                            "§7skipped waves pay no rewards.")));
        }
        buttons.add(Views.Button.nav("core:close", "§cBack — keep current choice", "BARRIER"));
        return new Views.View("§6" + arena + " — start wave", buttons,
                "Pick the wave this match starts at. In a group, the match starts "
                        + "at the lowest pick among the starting players, and nobody "
                        + "can pick a checkpoint they have not reached before.");
    }

    private void onMenuAction(Player player, String action) {
        if (bridge == null || !action.startsWith(HANDLER_PREFIX + ":pick:")) return;
        int wave;
        try {
            wave = Integer.parseInt(action.substring((HANDLER_PREFIX + ":pick:").length()));
        } catch (NumberFormatException e) {
            return;
        }
        EmArenaBridge.ArenaFacts facts = bridge.factsOf(player);
        if (facts == null || bridge.hasStarted(player)) {
            player.sendMessage("§6[Arena] §fThat match has already started — "
                    + "the pick no longer applies.");
            return;
        }
        // Re-validate against the player's own unlock at click time.
        int reach = book.reach(player.getUniqueId(), facts.key());
        int capped = CheckpointMath.cappedPick(wave, reach, facts.checkpoints());
        bridge.select(player, capped);
        player.sendMessage(capped > 1
                ? "§6[Arena] §fYou picked Wave " + capped + ". The match starts at the "
                        + "lowest pick among the starting players."
                : "§6[Arena] §fYou picked Wave 1 — the full run.");
        ctx.renderer().open(player, pickerView(player));
    }

    // ------------------------------------------------ command

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Arena checkpoints are a player feature.");
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("status")) {
            sendStatus(player);
            return true;
        }
        if (bridge == null) {
            player.sendMessage("§6[Arena] §fCheckpoint starts are unavailable right now "
                    + "(EliteMobs seam not reachable); arenas run as normal.");
            return true;
        }
        if (bridge.factsOf(player) == null) {
            sendStatus(player);
            return true;
        }
        if (bridge.hasStarted(player)) {
            player.sendMessage("§6[Arena] §fThis match has already started — "
                    + "checkpoints are picked before the first wave.");
            return true;
        }
        Views.View view = pickerView(player);
        if (view == null) {
            player.sendMessage("§6[Arena] §fNo checkpoints unlocked here yet — "
                    + "reach a checkpoint wave in a run to unlock it.");
            return true;
        }
        ctx.renderer().open(player, view);
        return true;
    }

    private void sendStatus(Player player) {
        List<String> arenas = book.arenasOf(player.getUniqueId());
        if (arenas.isEmpty()) {
            player.sendMessage("§6[Arena Checkpoints] §fNo arena reach recorded yet. "
                    + "Fight in an arena and your deepest wave is remembered; "
                    + "checkpoints unlock every 5 waves you have reached.");
            return;
        }
        player.sendMessage("§6[Arena Checkpoints] §fYour arena reach:");
        for (String arena : arenas) {
            int reach = book.reach(player.getUniqueId(), arena);
            player.sendMessage("§7- §f" + arena + "§7: deepest wave §f" + reach
                    + "§7 — start a run there to pick an unlocked checkpoint.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command,
                                       String alias, String[] args) {
        return args.length == 1 ? List.of("status") : List.of();
    }

    // ------------------------------------------------ settings + persistence

    private ArenaCheckpointSettings loadSettings() {
        ConfigurationSection sec = ctx.moduleConfig();
        if (sec == null) return ArenaCheckpointSettings.defaults();
        return ArenaCheckpointSettings.clamped(
                sec.getInt("checkpoint-interval", ArenaCheckpointSettings.DEFAULT_CHECKPOINT_INTERVAL),
                sec.getInt("picker-delay-ticks", ArenaCheckpointSettings.DEFAULT_PICKER_DELAY_TICKS),
                sec.getInt("reach-poll-ticks", ArenaCheckpointSettings.DEFAULT_REACH_POLL_TICKS),
                sec.getInt("save-throttle-seconds", ArenaCheckpointSettings.DEFAULT_SAVE_THROTTLE_SECONDS));
    }

    private File dataFile() {
        return new File(ctx.plugin().getDataFolder(), DATA_FILE);
    }

    private void loadBook() {
        File file = dataFile();
        if (!file.exists()) { book = new UnlockBook(); return; }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        book = UnlockBook.fromLines(yaml.getStringList("reach"));
        dirty = false;
    }

    private void saveBook() {
        if (ctx == null) return;
        try {
            File file = dataFile();
            file.getParentFile().mkdirs();
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("reach", book.toLines());
            yaml.save(file);
            dirty = false;
        } catch (IOException e) {
            ctx.logger().warning("[arena-checkpoints] could not save " + DATA_FILE
                    + ": " + e.getMessage());
        }
    }
}
