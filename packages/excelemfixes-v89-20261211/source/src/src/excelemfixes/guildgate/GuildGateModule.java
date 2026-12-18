package excelemfixes.guildgate;

import com.winkreyes.excelguildgate.SealState;
import excelemfixes.FixModule;
import excelemfixes.ModuleContext;

import com.winkreyes.guildgate.api.GuildGateAPI;
import com.winkreyes.guildgate.api.RaidBreakEvent;
import com.winkreyes.guildgate.api.RaidRepeatEvent;
import com.winkreyes.guildgate.api.SealCreditEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.Raid;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Raider;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.raid.RaidFinishEvent;
import org.bukkit.event.raid.RaidSpawnWaveEvent;
import org.bukkit.event.raid.RaidTriggerEvent;
import org.bukkit.event.HandlerList;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.logging.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ExcelGuildGate: "The Road to the Guild".
 *
 * The Adventurers Guild (EliteMobs, world em_adventurers_guild, reached via
 * /ag) stays locked until the family collectively breaks five seals:
 * ender_dragon, wither, elder_guardian, warden, raid. Progress is
 * server-wide and persisted in state.yml across restarts. When every
 * enabled seal is broken the guild unlocks permanently.
 *
 * The gate only intercepts the /ag command (and its alias) and teleports
 * INTO the guild world. The guild world itself, EliteMobs and its NPCs are
 * never touched; this plugin works with EliteMobs entirely absent.
 *
 * v0.1.0: initial release.
 * v0.2.0: join catch-up. Every player's seen-stage (the highest fallen-seal
 * count they have been told about) is tracked in state.yml; a player who
 * was away when seals fell gets ONE combined personal catch-up message on
 * their next join, listing each missed beat (see CatchUpTracker for the
 * exact rules, including the silent first-sighting start and the revoke
 * clamp). /guildgate catchup shows and resets a player's mark.
 *
 * v0.3.0: narration. On the celebrated fall path, a recorded narrator
 * voice line (a custom sound from the server resource pack,
 * wrv:guildgate.seal&lt;N&gt;) plays for everyone online, followed by a
 * short staggered guide for the stage that just opened (see NarrationGuide
 * for the plan and its config semantics). The join catch-up additionally
 * replays the voice line for the returner's highest missed stage, to that
 * player only. Narration is garnish, never load-bearing: every dispatch
 * is guarded so a missing pack or an unknown sound can never break a
 * seal fall, and players without the pack still get the text.
 *
 * v0.3.1: boss-seal credits are proposed through SealCreditEvent
 * first (ExcelBossTrial may veto an unearned kill); /guildgate
 * status also shows ExcelBossTrial's credit cooldowns when that
 * plugin is installed; the elder seal is worded as what it has
 * mechanically required since ExcelBossTrial: all three elder
 * guardians of one monument, each truly fought.
 *
 * v0.3.2: the narrator pack reaches Java players the way Bedrock
 * players already get theirs. Bedrock delivery is forced by Geyser;
 * Java delivery was the one-shot server.properties prompt - a Java
 * player who declined it once was never offered the narrator again.
 * Java players are now offered the same pack (same zip, same URL,
 * same SHA-1) by the plugin itself, via Player.addResourcePack under
 * a fixed pack id, under Mike's Oct 19, 2026 offer rule: five
 * chances, the prompt shows the count ("offer N of 5") and states
 * that after 5 offers - or once they download it - it will not ask
 * again; an accept or the fifth offer ends the asking forever, and
 * Bedrock players are never offered (see NarratorPackPrompt). Offer
 * state persists in narrator-pack-state.txt. The manual escape
 * hatch is /guildgate packreset &lt;player|all&gt;: it restarts a
 * player's offers at 1 of 5, leaving players who already accepted
 * untouched. The server.properties prompt is left in place
 * untouched; this delivery supersedes it for Java joiners.
 *
 * THE FOLD (consolidation programme D245/D246, fold wave 5, Dec 4,
 * 2026): this class is the standalone ExcelGuildGate 0.4.1's main
 * class, ported class for class as this pack's guild-gate module
 * (module id guild-gate). Behaviour is 0.4.1's; the /seals (alias
 * /road) and /guildgate commands, their reply shapes and the
 * excelguildgate.admin / .bypass / .recovery permission nodes are
 * exactly the standalone's (the enable log line still reads
 * "ExcelGuildGate enabled: ...").
 *
 * OWNER-USABILITY (D246): the module ships DISABLED
 * (modules.guild-gate.enabled: false) and is turned on only by
 * the server owner. Toggleable (off means no listener, no task
 * and no command is registered) and config-driven (every key is
 * read from the modules.guild-gate section of the pack config
 * only, which nests the standalone's root keys; a missing
 * section means all defaults). No secret or credential exists
 * in this module's config.
 *
 * STATE + MIGRATION: the module's state lives in its own folder
 * plugins/ExcelEMFixes/guild-gate/ (state.yml,
 * narrator-pack-state.txt). On first enable, any of those files
 * still only in the retired standalone's folder
 * plugins/ExcelGuildGate/ is copied byte-identical (see
 * migrateLegacyState); the legacy folder is never written or
 * removed.
 *
 * API IDENTITY (stated plainly): the public API and Bukkit event
 * classes (com.winkreyes.guildgate.api.*) and SealState
 * (com.winkreyes.excelguildgate.SealState) keep their ORIGINAL
 * packages in the fold, because Bukkit event identity and the
 * reflective consumers (ExcelBossTrial's seal-credit hook,
 * ExcelBedrockMenu's gate-state reads) bind by fully-qualified
 * class name. The PlaceholderAPI expansion (identifier
 * guildgate) is registered by this module exactly as the
 * standalone registered it. One tap consequence: the
 * seal-alerts module taps plugin LOGGERS by plugin name, and
 * after this fold no plugin named ExcelGuildGate exists, so
 * that one seal-alerts tap stops attaching (its state poll
 * was re-pointed at the module folder in the same wave, and
 * reward-guard's and elite-ladder's seal reads fall back to
 * this pack's own GuildGateAPI while this module is bound);
 * the gate itself is unaffected.
 */
public class GuildGateModule implements FixModule, Listener, CommandExecutor, TabCompleter {

    static final String GUILD_WORLD = "em_adventurers_guild";
    static final List<String> SEAL_ORDER = List.of(
            "ender_dragon", "wither", "elder_guardian", "warden", "raid");
    private static final long GATE_NOTICE_THROTTLE_MS = 5000L;
    static final String VERSION = "0.4.1";
    private ModuleContext ctx;
    private volatile boolean moduleEnabled;

    private record SealDef(String id, boolean enabled, String name, String hint, String flavor) {}

    /** One catch-up beat: the Nth fallen seal (1-based) and what it carries. */
    private record BeatDef(String name, String line) {}

    /**
     * Built-in beat wording, used for any beat the config does not define.
     * The beats key on the fallen-seal COUNT, not on which boss fell: the
     * Nth seal down, in any order, carries the Nth beat (the same five
     * stages the Magic rollout unlocks behind the seals).
     */
    private static final String[][] BEAT_FALLBACKS = {
            {"The Healer",
                    "&aThe First Seal fell &7- the Adventurers Guild stirs, and &aThe Healer's"
                            + " &7magic returns to the valley."},
            {"The Pathfinder",
                    "&aThe Second Seal fell &7- &aThe Pathfinder's &7magic returns: light for"
                            + " dark places, keen sight, and the getting-around arts."},
            {"The Wonder",
                    "&aThe Third Seal fell &7- &aThe Wonder &7returns: lightning answers the"
                            + " call again, and the wild elements stir."},
            {"The Masons",
                    "&aThe Fourth Seal fell &7- &aThe Masons' &7magic returns: spells that"
                            + " place, move, and shape stone and timber."},
            {"The Guild Opens",
                    "&6The Fifth Seal fell &7- &6the Adventurers Guild is OPEN&7, and the last"
                            + " schools of magic return with it. Type &f/ag &7to visit!"},
    };

    private final Map<String, SealDef> defs = new LinkedHashMap<>();
    private final List<BeatDef> beats = new ArrayList<>();
    private final CatchUpTracker catchUp = new CatchUpTracker();
    private NarrationGuide narration = NarrationGuide.defaults(true, true, 2L);
    private SealState state;
    private boolean recoveryWriteBlocked;
    private String recoveryDiskDigest = "";
    private long recoveryGlobalRevision;
    private String recoveryLastGlobalDigest="";
    private Map<String,Map<String,Object>> recoveryJournal = new LinkedHashMap<>();
    private RecoveryEngine recovery;
    private RecoveryAtomicFile.Fault recoveryWriteProbe=phase -> {};

    private boolean gateEnabled = true;
    private boolean catchUpEnabled = true;
    private final Map<UUID, Long> lastGateNotice = new HashMap<>();
    private GuildGateExpansion expansion;

    // Java narrator pack delivery (v0.3.2). Settings are read with
    // their shipped defaults, so a live config that predates 0.3.2
    // (no narration.javaPack section at all) still gets the full
    // delivery behavior; merging the section into the live config
    // is optional polish, never a requirement.
    private boolean narratorPackEnabled = true;
    private String narratorPackUrl = NarratorPack.DEFAULT_URL;
    private String narratorPackSha1 = NarratorPack.DEFAULT_SHA1;
    private String narratorPackPromptBody = NarratorPack.DEFAULT_PROMPT_BODY;
    private int narratorPackMaxOffers = 5;
    private long narratorPackSendDelayTicks = 40L;
    private final NarratorPackPrompt narratorPackPrompt = new NarratorPackPrompt();
    private File narratorPackStateFile;

    // Mike's raid omen floor (v0.3.3, Oct 20, 2026): a raid
    // credits its seal only under the strongest omen. Read from
    // config (sealRequirements.raidOmenLevel) with the pure
    // core's constant as fallback, so a live config that predates
    // 0.3.3 (no sealRequirements section at all) still enforces
    // the full floor; merging the key in is optional polish.
    private int raidOmenRequired = RaidWinnerCheck.REQUIRED_OMEN_LEVEL;

    // Raid repeat + pressure (v0.4.0, RAID-COMPANION-SPEC): the raid
    // seal is repeatable on a 24h window judged by RaidRepeatJudge
    // over RaidRepeatBook, and tracked raids run harder under
    // RaidPressureMath. Every value below is a config key read in
    // loadRaidSettings() with the spec's settled default, so a live
    // config that predates 0.4.0 (no raid section at all) runs the
    // full settled behavior.
    private final RaidRepeatBook raidRepeatBook = new RaidRepeatBook();
    private boolean raidRepeatEnabled = true;
    private long raidRepeatWindowMs = 24L * 3_600_000L;
    private boolean raidPressureEnabled = true;
    private double raidPressureHealthMultiplier = 3.5;
    private double raidPressureAttackMultiplier = 1.25;
    private double raidPressureWaveRamp = 0.10;
    private int raidPressureExtraWaves = 0;
    private double raidPulseDamage = 2.0;
    private int raidPulseIntervalSeconds = 20;
    private int raidPulseHotSeconds = 30;
    private double raidPulseRange = 64.0;
    private int raidPulseTask = -1;
    private boolean raidExtraWavesLogged;
    private org.bukkit.damage.DamageSource raidPulseSource;

    /** One tracked raid's pressure session (companion spec section 2.2). */
    private static final class RaidSession {
        final Set<UUID> participants = new LinkedHashSet<>();
        long lastActivityMs;
        long lastPulseMs;
        int wavesSeen;
        int omenLevel;
    }

    private final Map<Raid, RaidSession> raidSessions = new java.util.IdentityHashMap<>();

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @Override
    public String id() {
        return "guild-gate";
    }

    @Override
    public String displayName() {
        return "Guild Gate";
    }

    @Override public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        this.moduleEnabled = true;
        migrateLegacyState();
        loadDefs();
        loadBeats();
        Set<String> enabled = new LinkedHashSet<>();
        for (SealDef d : defs.values()) {
            if (d.enabled()) {
                enabled.add(d.id());
            }
        }
        state = new SealState(new LinkedHashSet<>(defs.keySet()), enabled);
        loadState();
        gateEnabled = cfgBool("gateEnabled", true);
        catchUpEnabled = cfgBool("catchup.enabled", true);
        raidOmenRequired = cfgInt("sealRequirements.raidOmenLevel",
                RaidWinnerCheck.REQUIRED_OMEN_LEVEL);
        loadRaidSettings();
        narration = loadNarration();
        loadNarratorPackSettings();
        narratorPackStateFile = new File(dataFolder(), "narrator-pack-state.txt");
        try {
            narratorPackPrompt.restore(
                    NarratorPackStateStore.load(narratorPackStateFile.toPath()));
        } catch (IOException e) {
            logger().warning("Could not read narrator-pack-state.txt ("
                    + e.getMessage() + "); starting the Java pack records fresh.");
        }
        GuildGateAPI.bind(state);

        // PlaceholderAPI hook (softdepend): powers the DeluxeMenus
        // locked/open guild button variants via %guildgate_unlocked%.
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                expansion = new GuildGateExpansion(this);
                expansion.register();
                logger().info("Hooked into PlaceholderAPI (%guildgate_unlocked%, "
                        + "%guildgate_seals_broken%, %guildgate_seals_total%).");
            } catch (Exception e) {
                logger().warning("PlaceholderAPI hook failed: " + e.getMessage());
                expansion = null;
            }
        }

        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        ctx.registerCommand("seals", List.of("road"), "/seals", this);
        ctx.registerCommand("guildgate", List.of(),
                "/guildgate <status|recovery|grant|revoke|reset|open|catchup|narrate|packreset>", this);
        logger().info("ExcelGuildGate enabled: " + state.brokenCount() + " of "
                + state.requiredCount() + " seals broken, guild "
                + (state.isUnlocked() ? "OPEN" : "LOCKED")
                + (gateEnabled ? "" : " (gate disabled in config)"));
        logger().info("Join catch-up: " + (catchUpEnabled ? "on" : "off")
                + ", " + catchUp.trackedCount() + " players tracked.");
        logger().info("Narration: " + (narration.enabled()
                ? "on, catch-up replay " + (narration.catchupReplay() ? "on" : "off")
                        + ", guide delay " + narration.guideLineDelaySeconds() + "s"
                        + " (pack sounds " + NarrationGuide.SOUND_PREFIX + "1.."
                        + NarrationGuide.STAGE_COUNT + ")"
                : "off"));
        logger().info("Java narrator pack: " + (narratorPackEnabled
                ? "on (pack '" + narratorPackUrl + "', " + narratorPackMaxOffers
                        + " lifetime offers per player; an accept or the last offer "
                        + "ends the asking), "
                        + narratorPackPrompt.trackedCount() + " players with saved pack state"
                : "off"));
        if (narratorPackEnabled && NarratorPack.parseSha1(narratorPackSha1) == null) {
            logger().warning("narration.javaPack.sha1 is not a 40-character hex SHA-1; "
                    + "the pack will be offered without a pinned hash.");
        }
        logger().info("Raid omen floor: the raid seal requires Bad Omen level "
                + raidOmenRequired + " (config sealRequirements.raidOmenLevel).");
        logger().info("Raid repeat: " + (raidRepeatEnabled
                ? "on, window " + RaidRepeatBook.formatRemaining(raidRepeatWindowMs)
                        + " (repeat floor: Bad Omen level "
                        + RaidRepeatJudge.requiredOmen(raidOmenRequired) + ")"
                : "off (0.3.4 behavior: a broken raid seal is final)"));
        logger().info("Raid pressure: " + (raidPressureEnabled
                ? "on (health x" + raidPressureHealthMultiplier
                        + ", attack x" + raidPressureAttackMultiplier
                        + ", wave ramp +" + raidPressureWaveRamp + "/wave"
                        + ", pulse " + raidPulseDamage + " HP per "
                        + raidPulseIntervalSeconds + "s while hot)"
                : "off"));
        if (raidPressureEnabled) {
            raidPulseTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(
                    ctx.plugin(), this::raidPulseTick, 20L, 20L);
        }
    }

    /**
     * Raid repeat + pressure settings (v0.4.0): every key read with
     * its settled default, in the pattern of the narrator pack
     * settings - a config without the raid section runs the spec's
     * numbers exactly.
     */
    private void loadRaidSettings() {
        raidRepeatEnabled = cfgBool("raid.repeat.enabled", true);
        double windowHours = cfgDouble("raid.repeat.reset-hours", 24.0);
        raidRepeatWindowMs = (long) (Math.max(0.0, windowHours) * 3_600_000.0);
        raidPressureEnabled = cfgBool("raid.pressure.enabled", true);
        raidPressureHealthMultiplier = cfgDouble(
                "raid.pressure.health-multiplier", 3.5);
        raidPressureAttackMultiplier = cfgDouble(
                "raid.pressure.attack-multiplier", 1.25);
        raidPressureWaveRamp = cfgDouble(
                "raid.pressure.wave-ramp-per-wave", 0.10);
        raidPressureExtraWaves = Math.max(0,
                cfgInt("raid.pressure.extra-waves", 0));
        raidPulseDamage = cfgDouble("raid.pressure.pulse-damage", 2.0);
        raidPulseIntervalSeconds = Math.max(1,
                cfgInt("raid.pressure.pulse-interval-seconds", 20));
        raidPulseHotSeconds = Math.max(1,
                cfgInt("raid.pressure.pulse-hot-seconds", 30));
        raidPulseRange = Math.max(0.0, cfgDouble(
                "raid.pressure.pulse-range", 64.0));
    }

    @Override public void onDisable() {
        HandlerList.unregisterAll(this);
        moduleEnabled = false;
        if (raidPulseTask >= 0) {
            Bukkit.getScheduler().cancelTask(raidPulseTask);
            raidPulseTask = -1;
        }
        saveNarratorPackState();
        if (expansion != null) {
            try {
                expansion.unregister();
            } catch (Exception ignored) {
                // PlaceholderAPI already gone; nothing to clean up.
            }
            expansion = null;
        }
        GuildGateAPI.unbind();
    }

    // ------------------------------------------------------------------
    // Module plumbing (fold glue, not standalone behaviour).
    // ------------------------------------------------------------------

    /** The pack plugin (registration / scheduler handle). */
    public org.bukkit.plugin.java.JavaPlugin plugin() {
        return ctx.plugin();
    }

    /** The pack logger. */
    public Logger logger() {
        return ctx.logger();
    }

    /** The module's own config section (modules.guild-gate), or
     *  null. The section nests the standalone's ROOT keys
     *  (gateEnabled, seals.*, messages.*, raid.*, ...), so every
     *  read below uses the standalone's exact path and default. */
    private org.bukkit.configuration.ConfigurationSection config() {
        return ctx == null ? null : ctx.moduleConfig();
    }

    private boolean cfgBool(String key, boolean def) {
        org.bukkit.configuration.ConfigurationSection s = config();
        return s == null ? def : s.getBoolean(key, def);
    }

    private int cfgInt(String key, int def) {
        org.bukkit.configuration.ConfigurationSection s = config();
        return s == null ? def : s.getInt(key, def);
    }

    private double cfgDouble(String key, double def) {
        org.bukkit.configuration.ConfigurationSection s = config();
        return s == null ? def : s.getDouble(key, def);
    }

    private long cfgLong(String key, long def) {
        org.bukkit.configuration.ConfigurationSection s = config();
        return s == null ? def : s.getLong(key, def);
    }

    private String cfgStr(String key, String def) {
        org.bukkit.configuration.ConfigurationSection s = config();
        return s == null ? def : s.getString(key, def);
    }

    private java.util.List<java.util.Map<?, ?>> cfgMapList(String key) {
        org.bukkit.configuration.ConfigurationSection s = config();
        return s == null ? java.util.List.of() : s.getMapList(key);
    }

    /** Module data folder: plugins/ExcelEMFixes/guild-gate/. */
    private File dataFolder() {
        return new File(ctx.plugin().getDataFolder(), "guild-gate");
    }

    /** The server's plugins/ folder. */
    private File pluginsFolder() {
        return ctx.plugin().getDataFolder().getParentFile();
    }

    /**
     * First-enable migration (elite-ladder pattern): if the
     * module folder lacks state.yml / narrator-pack-state.txt
     * and the retired standalone's folder plugins/ExcelGuildGate/
     * still holds them, copy them BYTE-IDENTICAL and log each
     * copy with size + SHA-256. The legacy folder is never
     * written or removed.
     */
    private void migrateLegacyState() {
        File legacy = new File(pluginsFolder(), "ExcelGuildGate");
        if (!legacy.isDirectory()) {
            return;
        }
        for (String name : List.of("state.yml", "narrator-pack-state.txt")) {
            File dst = new File(dataFolder(), name);
            File src = new File(legacy, name);
            if (dst.exists() || !src.isFile()) {
                continue;
            }
            try {
                java.nio.file.Files.createDirectories(dataFolder().toPath());
                java.nio.file.Files.copy(src.toPath(), dst.toPath());
                logger().info("GUILD-GATE MIGRATION: copied legacy " + name + " ("
                        + java.nio.file.Files.size(dst.toPath()) + " B, sha256 " + sha256(dst.toPath()) + ")");
            } catch (java.io.IOException ex) {
                logger().warning("GUILD-GATE MIGRATION: could not copy legacy " + name + ": " + ex.getMessage());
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

    private void loadDefs() {
        defs.clear();
        Map<String, String[]> fallbacks = Map.of(
                "ender_dragon", new String[]{"The Ender Dragon",
                        "Waits in the End, past the stronghold portal.",
                        "The Ender Dragon has fallen! The End is free."},
                "wither", new String[]{"The Wither",
                        "Summon it somewhere far from anything you love.",
                        "The Wither has fallen! The sky is quiet again."},
                "elder_guardian", new String[]{"The Elder Guardians",
                        "All three guardians of ONE ocean monument, each truly fought. Bring milk for the mining fatigue.",
                        "The Elder Guardians have fallen! The monument's curse is lifted."},
                "warden", new String[]{"The Warden",
                        "Sleeps in the deep dark and hunts by sound. Sneak, or bring everyone.",
                        "The Warden has fallen! The deep dark feels safer tonight."},
                "raid", new String[]{"A Raid Victory",
                        "Bad omen, then a village. Hold the line until the horn sounds victory.",
                        "The raid is broken! The village celebrates its heroes."});
        for (String id : SEAL_ORDER) {
            String base = "seals." + id + ".";
            String[] fb = fallbacks.get(id);
            boolean enabled = cfgBool(base + "enabled", true);
            String name = cfgStr(base + "name", fb[0]);
            String hint = cfgStr(base + "hint", fb[1]);
            String flavor = cfgStr(base + "flavor", fb[2]);
            defs.put(id, new SealDef(id, enabled, name, hint, flavor));
        }
    }

    /**
     * Catch-up beat wording: the config's catchup.beats list (name + line
     * per beat, in order) over the built-in defaults. A missing or partial
     * config (including the live 0.1.0 config, which has no catchup section
     * at all) falls back per beat, so the feature works before anyone
     * bothers merging the new config in.
     */
    private void loadBeats() {
        beats.clear();
        List<Map<?, ?>> raw = cfgMapList("catchup.beats");
        for (int i = 0; i < BEAT_FALLBACKS.length; i++) {
            String name = BEAT_FALLBACKS[i][0];
            String line = BEAT_FALLBACKS[i][1];
            if (raw != null && i < raw.size() && raw.get(i) != null) {
                Object n = raw.get(i).get("name");
                Object l = raw.get(i).get("line");
                if (n != null && !String.valueOf(n).isBlank()) {
                    name = String.valueOf(n);
                }
                if (l != null && !String.valueOf(l).isBlank()) {
                    line = String.valueOf(l);
                }
            }
            beats.add(new BeatDef(name, line));
        }
    }

    /**
     * Narration plan (v0.3.0): the narration section of the config parsed
     * into a NarrationGuide. Per stage, an entry may carry a "sound"
     * override (blank silences that stage's voice line) and a "lines"
     * list that replaces the stage's guide wholesale. A config with no
     * narration section at all (including the live 0.1.0 config) yields
     * the built-in defaults, exactly like the catch-up beats.
     */
    private NarrationGuide loadNarration() {
        boolean enabled = cfgBool("narration.enabled", true);
        boolean replay = cfgBool("narration.catchupReplay", true);
        long delay = cfgLong("narration.guideLineDelaySeconds", 2L);
        List<String> soundOverrides = new ArrayList<>();
        List<List<String>> guideOverrides = new ArrayList<>();
        List<Map<?, ?>> raw = cfgMapList("narration.guides");
        for (int i = 0; i < NarrationGuide.STAGE_COUNT; i++) {
            String sound = null;
            List<String> lines = null;
            if (raw != null && i < raw.size() && raw.get(i) != null) {
                Object s = raw.get(i).get("sound");
                if (s != null) {
                    sound = String.valueOf(s);
                }
                Object l = raw.get(i).get("lines");
                if (l instanceof List<?> list) {
                    lines = new ArrayList<>();
                    for (Object item : list) {
                        lines.add(item == null ? null : String.valueOf(item));
                    }
                }
            }
            soundOverrides.add(sound);
            guideOverrides.add(lines);
        }
        return NarrationGuide.build(enabled, replay, delay, soundOverrides, guideOverrides);
    }

    /**
     * Java narrator pack settings (v0.3.2): the narration.javaPack
     * section of the config, every key read with its shipped default
     * so a config without the section behaves exactly as shipped.
     */
    private void loadNarratorPackSettings() {
        narratorPackEnabled = cfgBool("narration.javaPack.enabled", true);
        narratorPackUrl = cfgStr("narration.javaPack.url", NarratorPack.DEFAULT_URL);
        narratorPackSha1 = cfgStr("narration.javaPack.sha1", NarratorPack.DEFAULT_SHA1);
        narratorPackPromptBody = cfgStr("narration.javaPack.prompt",
                NarratorPack.DEFAULT_PROMPT_BODY);
        narratorPackMaxOffers = Math.max(1,
                cfgInt("narration.javaPack.maxOffers", 5));
        narratorPackSendDelayTicks = Math.max(0L,
                cfgLong("narration.javaPack.sendDelayTicks", 40L));
    }

    private void saveNarratorPackState() {
        if (narratorPackStateFile == null) {
            return;
        }
        try {
            NarratorPackStateStore.save(narratorPackStateFile.toPath(),
                    narratorPackPrompt.snapshot());
        } catch (IOException e) {
            logger().warning("Could not save narrator-pack-state.txt: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Persistence (state.yml)
    // ------------------------------------------------------------------

    private File stateFile() {
        return new File(dataFolder(), "state.yml");
    }

    private void loadState() {
        File file = stateFile();
        if (!file.exists()) {
            recoveryLastGlobalDigest=RecoveryEngine.digest(recoveryGlobalPayload(state));
            logger().info("No state.yml yet: starting the Road to the Guild fresh.");
            return;
        }
        try {
            YamlConfiguration y = new YamlConfiguration();
            recoveryDiskDigest = RecoveryEngine.digest(Files.readString(file.toPath(),java.nio.charset.StandardCharsets.UTF_8));
            y.load(file); // strict: malformed state must not silently become empty
            Map<String,Map<String,Object>> recovered = new LinkedHashMap<>();
            if(y.contains("admin-recovery") && (!y.isConfigurationSection("admin-recovery") || !(y.get("admin-recovery.protocol") instanceof Number protocol) || protocol.doubleValue()!=1.0))throw new IOException("unknown recovery journal protocol");
            Object rawReceipts=y.get("admin-recovery.receipts");
            if(rawReceipts!=null && !(rawReceipts instanceof List))throw new IOException("invalid recovery receipts list");
            for (Object raw : rawReceipts instanceof List<?> list?list:List.of()) {
                if(!(raw instanceof Map<?,?> row))throw new IOException("invalid recovery receipt entry");
                @SuppressWarnings("unchecked") Map<String,Object> r = (Map<String,Object>) RecoveryEngine.copy(row);
                String id = String.valueOf(r.get("caseId"));
                if (!RecoveryEngine.validReceipt(id,r) || recovered.put(id,r)!=null)
                    throw new IOException("invalid/duplicate recovery receipt");
            }
            recoveryJournal = recovered;
            Map<String, SealState.SealRecord> restored = new HashMap<>();
            ConfigurationSection sec = y.getConfigurationSection("seals");
            if (sec != null) {
                for (String id : sec.getKeys(false)) {
                    if (!defs.containsKey(id)) {
                        continue;
                    }
                    if (sec.getBoolean(id + ".broken", false)) {
                        restored.put(id, new SealState.SealRecord(
                                sec.getLong(id + ".timestamp", 0L),
                                sec.getString(id + ".killer")));
                    }
                }
            }
            state.restore(restored, y.getLong("unlockTimestamp", 0L));
            // Join catch-up records (v0.2.0). A 0.1.0 state file has no
            // "seen" section at all: everyone simply starts untracked,
            // which the join path treats as a silent start at the current
            // stage. Bad entries are skipped one by one.
            Map<UUID, Integer> seenMap = new HashMap<>();
            ConfigurationSection seenSec = y.getConfigurationSection("seen");
            if (seenSec != null) {
                for (String key : seenSec.getKeys(false)) {
                    try {
                        int stage = seenSec.getInt(key, -1);
                        if (stage >= 0) {
                            seenMap.put(UUID.fromString(key), stage);
                        }
                    } catch (IllegalArgumentException ignored) {
                        logger().warning("state.yml: skipping bad catch-up entry '" + key + "'.");
                    }
                }
            }
            catchUp.restore(seenMap);
            // Raid repeat book (v0.4.0): an additive section a
            // pre-0.4.0 state file simply lacks. Guarded separately
            // so a bad row can never trip the recovery lock above:
            // the section is reward bookkeeping, not seal state.
            try {
                long windowUntil = y.getLong("raidRepeat.windowUntil", 0L);
                Map<UUID, Integer> raidClears = new HashMap<>();
                ConfigurationSection clearsSec = y.getConfigurationSection("raidRepeat.clears");
                if (clearsSec != null) {
                    for (String key : clearsSec.getKeys(false)) {
                        try {
                            int count = clearsSec.getInt(key, 0);
                            if (count > 0) {
                                raidClears.put(UUID.fromString(key), count);
                            }
                        } catch (IllegalArgumentException ignored) {
                            logger().warning("state.yml: skipping bad raid-repeat entry '"
                                    + key + "'.");
                        }
                    }
                }
                if (raidRepeatBook != null) {
                    raidRepeatBook.restore(windowUntil, raidClears);
                }
            } catch (Exception e) {
                logger().warning("state.yml: raid repeat book unreadable ("
                        + e.getMessage() + "); starting it fresh.");
            }
            Object rawRevision=y.get("admin-recovery.global-revision");
            if(rawRevision!=null && (!(rawRevision instanceof Number revision) || revision.doubleValue()!=revision.longValue() || revision.longValue()<0))throw new IOException("invalid global revision");
            recoveryGlobalRevision=rawRevision instanceof Number revision?revision.longValue():0;
            recoveryLastGlobalDigest=RecoveryEngine.digest(recoveryGlobalPayload(state));
        } catch (Exception e) {
            recoveryWriteBlocked = true;
            logger().warning("state.yml could not be read (" + e.getMessage()
                    + "). Starting fresh: no seals are marked broken.");
        }
    }

    private void saveState() {
        if (recoveryWriteBlocked) { logger().severe("State write blocked after uncertain recovery/persistence; restart/readback required."); return; }
        try { writeStateChecked(state,recoveryJournal); }
        catch (IOException e) { recoveryWriteBlocked=true; logger().severe("State persistence uncertain; further writes blocked: "+e.getMessage()); }
    }

    private void writeStateChecked(SealState projected,Map<String,Map<String,Object>> journal) throws IOException {
        if (recoveryWriteBlocked) throw new IOException("state writes locked pending readback");
        String diskNow=stateFile().exists()?RecoveryEngine.digest(Files.readString(stateFile().toPath(),java.nio.charset.StandardCharsets.UTF_8)):"";
        if(!diskNow.equals(recoveryDiskDigest)){recoveryWriteBlocked=true;throw new IOException("state.yml changed outside current state generation");}
        YamlConfiguration y = new YamlConfiguration();
        if (stateFile().exists()) {
            try { y.load(stateFile()); } catch (Exception e) { throw new IOException("cannot preserve existing state",e); }
        }
        y.set("unlocked", projected.isUnlocked());
        y.set("unlockTimestamp", projected.unlockTimestampMillis());
        y.set("seals",null);
        for (String id : SEAL_ORDER) {
            SealState.SealRecord rec = projected.record(id);
            y.set("seals." + id + ".broken", rec != null);
            if (rec != null) {
                y.set("seals." + id + ".timestamp", rec.timestampMillis());
                if (rec.killer() != null) {
                    y.set("seals." + id + ".killer", rec.killer());
                }
            }
        }
        // Join catch-up records (v0.2.0): additive section only, so a
        // rolled-back 0.1.0 jar reads this file exactly as before (it
        // ignores unknown top-level keys). Sorted for a stable file.
        y.set("seen",null);
        Map<UUID, Integer> seenMap = catchUp.snapshot();
        List<UUID> ids = new ArrayList<>(seenMap.keySet());
        ids.sort(Comparator.comparing(UUID::toString));
        for (UUID id : ids) {
            y.set("seen." + id, seenMap.get(id));
        }
        // Raid repeat book (v0.4.0): additive section only, so a
        // rolled-back 0.3.4 jar reads this file exactly as before
        // (it ignores the unknown top-level key). Sorted for a
        // stable file, like the catch-up records above. Read
        // null-tolerantly: the recovery harness allocates this
        // class without a constructor and sets only the fields it
        // knows, so a bare instance must still write state cleanly.
        RaidRepeatBook book = raidRepeatBook;
        y.set("raidRepeat", null);
        y.set("raidRepeat.windowUntil", book == null ? 0L : book.windowUntilMs());
        Map<UUID, Integer> raidClears = book == null ? Map.of() : book.snapshotClears();
        List<UUID> raidIds = new ArrayList<>(raidClears.keySet());
        raidIds.sort(Comparator.comparing(UUID::toString));
        for (UUID id : raidIds) {
            y.set("raidRepeat.clears." + id, raidClears.get(id));
        }
        String nextGlobalDigest=RecoveryEngine.digest(recoveryGlobalPayload(projected));
        long nextRevision=recoveryGlobalRevision;
        if(!nextGlobalDigest.equals(recoveryLastGlobalDigest)){
            if(nextRevision==Long.MAX_VALUE)throw new IOException("global revision exhausted");
            nextRevision++;
        }
        y.set("admin-recovery.protocol",1);
        y.set("admin-recovery.global-revision",nextRevision);
        y.set("admin-recovery.receipts",new ArrayList<>(journal.values()));
        try { String serialized=y.saveToString(); RecoveryAtomicFile.write(stateFile().toPath(),serialized.getBytes(java.nio.charset.StandardCharsets.UTF_8),recoveryWriteProbe); recoveryDiskDigest=RecoveryEngine.digest(serialized); recoveryGlobalRevision=nextRevision; recoveryLastGlobalDigest=nextGlobalDigest; }
        catch (IOException e) { recoveryWriteBlocked=true; throw e; }
    }

    private Map<String,Object> recoveryStateFingerprint() {
        Map<String,Object> result=recoveryGlobalPayload(state);
        result.put("globalRevision",recoveryGlobalRevision);return result;
    }
    private Map<String,Object> recoveryGlobalPayload(SealState current) {
        Map<String,Object> result = new LinkedHashMap<>();
        List<String> enabled=new ArrayList<>(current.enabledSeals());java.util.Collections.sort(enabled);result.put("enabled",enabled);
        result.put("unlockTimestamp",current.unlockTimestampMillis());
        Map<String,Object> broken = new LinkedHashMap<>();
        for (String id : SEAL_ORDER) {
            SealState.SealRecord r=current.record(id);
            if (r!=null) {Map<String,Object> row=new LinkedHashMap<>();row.put("timestamp",r.timestampMillis());row.put("killer",r.killer());broken.put(id,row);}
        }
        result.put("broken",broken);return result;
    }

    private void ensureRecoveryEngine() {
        if (recovery!=null) return;
        recovery = new RecoveryEngine(new RecoveryEngine.Host() {
            public Map<String,Object> state(){return recoveryStateFingerprint();}
            @SuppressWarnings("unchecked") public Map<String,Map<String,Object>> journal(){return (Map<String,Map<String,Object>>)RecoveryEngine.copy(recoveryJournal);}
            public boolean available(){return !recoveryWriteBlocked;}
            public boolean knownEnabled(String seal){return GuildGateModule.this.state.isKnown(seal)&&GuildGateModule.this.state.isEnabled(seal);}
            public boolean broken(String seal){return GuildGateModule.this.state.isBroken(seal);}
            public Map<String,Object> bossSnapshot(String seal)throws Exception{return bossRecoveryCall("recoverySnapshot",new Class<?>[]{String.class},new Object[]{seal});}
            public Map<String,Object> bossApply(String op,String digest,String seal,Map<String,Object> expected)throws Exception{return bossRecoveryCall("recoveryApply",new Class<?>[]{String.class,String.class,String.class,Map.class},new Object[]{op,digest,seal,expected});}
            public void commit(Map<String,Map<String,Object>> journal,String seal,long now)throws IOException{
                SealState projected=new SealState(GuildGateModule.this.state.allSeals(),GuildGateModule.this.state.enabledSeals());
                projected.restore(GuildGateModule.this.state.snapshot(),GuildGateModule.this.state.unlockTimestampMillis());
                if(seal!=null&&!projected.grant(seal,now))throw new IOException("reviewed grant no longer applicable");
                try {writeStateChecked(projected,journal);} catch(IOException e){recoveryWriteBlocked=true;throw e;}
                // Publish only after the atomic replacement and durable acknowledgement.
                GuildGateModule.this.state.restore(projected.snapshot(),projected.unlockTimestampMillis());
                @SuppressWarnings("unchecked") Map<String,Map<String,Object>> copied=(Map<String,Map<String,Object>>)RecoveryEngine.copy(journal);
                recoveryJournal=copied;
            }
        });
    }

    @SuppressWarnings("unchecked")
    private Map<String,Object> bossRecoveryCall(String method,Class<?>[] types,Object[] args)throws Exception{
        org.bukkit.plugin.Plugin boss=Bukkit.getPluginManager().getPlugin("ExcelBossTrial");
        if(boss==null||!boss.isEnabled())throw new IOException("BossTrial absent/disabled");
        Object value=boss.getClass().getMethod(method,types).invoke(boss,args);
        if(!(value instanceof Map))throw new IOException("invalid BossTrial protocol reply");
        return (Map<String,Object>)RecoveryEngine.copy(value);
    }

    private boolean recoveryCommand(CommandSender sender,String[] args){
        if(!Bukkit.isPrimaryThread()){sender.sendMessage("Recovery requires the server main thread.");return true;}
        // Dedicated permission defaults false for players. The actual server console
        // is an authenticated operator surface and Bukkit otherwise reports false here.
        // Generic senders/command blocks are NOT promoted to console authority.
        boolean consoleActor=sender instanceof org.bukkit.command.ConsoleCommandSender;
        boolean allowed=consoleActor || (sender instanceof Player
                && sender.hasPermission("excelguildgate.admin")
                && sender.hasPermission("excelguildgate.recovery"));
        String actor=sender instanceof Player p?p.getUniqueId().toString():
            sender instanceof org.bukkit.command.ConsoleCommandSender?"CONSOLE":null;
        if(!allowed||actor==null){sender.sendMessage(color("&cDedicated recovery permission and player/console actor required."));return true;}
        ensureRecoveryEngine();Map<String,Object> result;
        if(args.length>=5&&args[1].equalsIgnoreCase("preview")){
            String reason=String.join(" ",java.util.Arrays.copyOfRange(args,4,args.length));
            result=recovery.preview(actor,allowed,args[2].toLowerCase(Locale.ROOT),args[3],reason,System.currentTimeMillis());
        }else if(args.length==3&&args[1].equalsIgnoreCase("confirm")){
            result=recovery.confirm(actor,allowed,args[2],System.currentTimeMillis());
        }else{sender.sendMessage(color("&e/guildgate recovery preview <seal> <case-id> <reason...> or confirm <token>"));return true;}
        sender.sendMessage(color("&eRecovery "+result.get("status")+": &f"+result.get("reason")));
        if(result.containsKey("token")){
            sender.sendMessage("Seal="+result.get("seal")+" Global="+result.get("globalAction")+" Case="+result.get("caseId")+" Resume="+result.get("resume")+" Digest="+result.get("digest"));
            sender.sendMessage("Review reason="+result.get("reviewReason")+"; currentlyBroken="+result.get("currentlyBroken")+"; grantWillChange="+result.get("grantWillChange"));
            sender.sendMessage("Boss snapshot="+result.get("bossExpected")+"; expires in 5 minutes.");
            sender.sendMessage("Confirm ONLY this reviewed win: /guildgate recovery confirm "+result.get("token"));
        }
        logger().info("[Recovery] actor="+actor+" status="+result.get("status"));
        return true;
    }

    // ------------------------------------------------------------------
    // Seal crediting
    // ------------------------------------------------------------------

    /**
     * The one path every seal break goes through. Persists immediately;
     * broadcasts the celebration for real kills (celebrate=true) and the
     * unlock when the set completes. Duplicate credits are no-ops.
     */
    private void creditSeal(String sealId, String killerName, boolean celebrate) {
        boolean wasUnlocked = state.isUnlocked();
        SealState.CreditResult result = state.credit(sealId, killerName, System.currentTimeMillis());
        if (result != SealState.CreditResult.CREDITED) {
            return;
        }
        // Everyone online is standing here for this fall (this is the
        // announced path; admin grant/open stay quiet and do NOT mark
        // anyone told). Advance their seen-stage with the moment, in the
        // same save as the seal itself.
        List<UUID> online = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            online.add(p.getUniqueId());
        }
        catchUp.advanceOnline(online, state.brokenCount());
        saveState();
        logger().info("Seal broken: " + sealId
                + (killerName != null ? " (killer: " + killerName + ")" : "")
                + " - " + state.brokenCount() + " of " + state.requiredCount() + " seals broken.");
        if (celebrate) {
            SealDef def = defs.get(sealId);
            Bukkit.broadcastMessage(color(msg("sealBrokenLine1")
                    .replace("{flavor}", def.flavor())
                    .replace("{name}", def.name())));
            Bukkit.broadcastMessage(color(msg("sealBrokenLine2")
                    .replace("{broken}", String.valueOf(state.brokenCount()))
                    .replace("{total}", String.valueOf(state.requiredCount()))));
            // The narrator speaks for the stage this fall just opened
            // (v0.3.0): voice line first, then the staggered guide.
            runNarrationMoment(state.brokenCount());
        }
        if (!wasUnlocked && state.isUnlocked()) {
            logger().info("All seals broken: the Adventurers Guild is now OPEN.");
            if (celebrate) {
                Bukkit.broadcastMessage(color(msg("unlockLine1")));
                Bukkit.broadcastMessage(color(msg("unlockLine2")));
            }
        }
    }

    // ------------------------------------------------------------------
    // Detection
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        String sealId = null;
        if (entity instanceof EnderDragon) {
            sealId = "ender_dragon";
        } else if (entity instanceof Wither) {
            sealId = "wither";
        } else if (entity instanceof ElderGuardian) {
            sealId = "elder_guardian";
        } else if (entity instanceof Warden) {
            sealId = "warden";
        }
        if (sealId == null) {
            return;
        }
        Player killer = entity.getKiller();
        // Forgiving by design, but never credit with nobody around: a seal
        // counts if a player landed the kill OR any player was online.
        if (killer == null && Bukkit.getOnlinePlayers().isEmpty()) {
            return;
        }
        // 0.3.1: a boss seal is PROPOSED before it is decided. A
        // gatekeeper listener (ExcelBossTrial) may veto a credit the
        // valley's rules judge unearned; the boss still died and
        // dropped its loot, only the seal is withheld. With no
        // listener registered this is exactly the 0.3.0 behavior.
        SealCreditEvent proposal = new SealCreditEvent(sealId, entity,
                killer != null ? killer.getName() : null);
        Bukkit.getPluginManager().callEvent(proposal);
        if (proposal.isCancelled()) {
            logger().info("Seal credit VETOED for " + sealId + " (killer: "
                    + (killer != null ? killer.getName() : "none")
                    + ") - a gatekeeper plugin judged the kill unearned.");
            return;
        }
        creditSeal(sealId, killer != null ? killer.getName() : null, true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidFinish(RaidFinishEvent event) {
        if (event.getRaid() == null) {
            return;
        }
        // The pressure session ends with the raid, whatever the ending.
        raidSessions.remove(event.getRaid());
        if (event.getRaid().getStatus() != Raid.RaidStatus.VICTORY) {
            return;
        }
        // Mike's raid floors (Oct 19 + Oct 20, 2026): the seal
        // credits only when at least one player stands among the
        // raid's winners - the heroes vanilla itself crowns (see
        // RaidWinnerCheck for the verified semantics) - AND the
        // victory came under the strongest omen. A raid that fell
        // to golems, traps or an AFK kill chamber crowns nobody;
        // a raid honestly fought under a lesser omen is still only
        // a lesser omen. BOTH denials are stateless: NO credit and
        // NO cooldown, and a qualifying raid later still earns it.
        // The winner floor is judged first, so each denied raid
        // hears its true reason. Credit-only - the raid, its drops
        // and Hero of the Village are never touched.
        //
        // 0.4.0 (RAID-COMPANION-SPEC section 1): the 0.3.4 early
        // return on a broken seal is replaced by RaidRepeatJudge.
        // Pre-break, the path below is 0.3.4's verbatim - same
        // floors (the configured one), same lines, same creditSeal.
        // On a broken seal the judge reads the floors against the
        // REPEAT floor (never weaker than the vanilla cap) plus the
        // repeat book's window, and the outcomes land in
        // onRaidRepeatJudged.
        long now = System.currentTimeMillis();
        boolean broken = state.isBroken("raid");
        int badOmenLevel = event.getRaid().getBadOmenLevel();
        int floor = broken && raidRepeatEnabled
                ? RaidRepeatJudge.requiredOmen(raidOmenRequired)
                : raidOmenRequired;
        RaidWinnerCheck.Decision raidDecision =
                RaidWinnerCheck.decide(event.getWinners(), badOmenLevel, floor);
        RaidRepeatJudge.Outcome outcome = RaidRepeatJudge.judge(broken, raidDecision,
                raidRepeatBook.windowActive(now), raidRepeatEnabled);
        if (outcome != RaidRepeatJudge.Outcome.FIRST_BREAK_PATH) {
            onRaidRepeatJudged(outcome, event, badOmenLevel, floor, now);
            return;
        }
        if (raidDecision == RaidWinnerCheck.Decision.NO_PLAYER_WINNER) {
            logger().info("Raid victory with NO player among its winners"
                    + " - raid seal NOT credited (no cooldown; a raid won"
                    + " with one of our own among its heroes still earns it).");
            Bukkit.broadcastMessage(color(msg("raidNoWinnerLine")));
            return;
        }
        if (raidDecision == RaidWinnerCheck.Decision.OMEN_TOO_LOW) {
            logger().info("Raid victory under Bad Omen level " + badOmenLevel
                    + " - raid seal NOT credited (the seal requires Bad Omen level "
                    + raidOmenRequired + "; no cooldown; a raid won at that"
                    + " omen still earns it).");
            Bukkit.broadcastMessage(color(msg("raidLowOmenLine")
                    .replace("{level}", String.valueOf(badOmenLevel))
                    .replace("{required}", String.valueOf(raidOmenRequired))));
            return;
        }
        String winner = null;
        List<UUID> winnerIds = new ArrayList<>();
        Map<UUID, String> winnerNames = new LinkedHashMap<>();
        for (Player p : event.getWinners()) {
            if (p != null) {
                if (winner == null) {
                    winner = p.getName();
                }
                winnerIds.add(p.getUniqueId());
                winnerNames.put(p.getUniqueId(), p.getName());
            }
        }
        creditSeal("raid", winner, true);
        if (raidRepeatEnabled && state.isBroken("raid")) {
            // The break also opens the repeat era (companion spec
            // section 2.2 of the BossTrial spec): the window starts
            // NOW and the winners seed at one clear each, persisted
            // before RaidBreakEvent fires - the same pay-order rule
            // the repeat path follows. The reward layer hears the
            // break and mints the raid signature (spec section 3.3,
            // settled option B); GuildGate itself pays nothing.
            raidRepeatBook.startWindow(now, raidRepeatWindowMs);
            raidRepeatBook.recordClear(winnerIds);
            saveState();
            Bukkit.getPluginManager().callEvent(new RaidBreakEvent(
                    "raid", winnerIds, winnerNames, badOmenLevel, now));
            logger().info("Raid seal broken: repeat window open until "
                    + new Date(raidRepeatBook.windowUntilMs()) + ", "
                    + winnerIds.size() + " winner(s) seeded at 1 clear.");
        }
    }

    /**
     * The repeat outcomes of {@link #onRaidFinish} (0.4.0): every
     * branch is one log line plus at most one broadcast, and only
     * REPEAT_CREDIT writes anything - the window restart and the
     * clear counts go through the checked state write BEFORE
     * RaidRepeatEvent fires (the pay-order rule: a crash can lose
     * a payout, never double one).
     */
    private void onRaidRepeatJudged(RaidRepeatJudge.Outcome outcome, RaidFinishEvent event,
                                    int badOmenLevel, int floor, long now) {
        switch (outcome) {
            case REPEAT_NO_WINNER -> {
                logger().info("Raid victory (repeat attempt) with NO player among"
                        + " its winners - no repeat credit (stateless; the window"
                        + " and the counts are unchanged).");
                Bukkit.broadcastMessage(color(msg("raidRepeatNoWinnerLine")));
            }
            case REPEAT_OMEN_LOW -> {
                logger().info("Raid victory (repeat attempt) under Bad Omen level "
                        + badOmenLevel + " - no repeat credit (repeats answer to"
                        + " Bad Omen level " + floor + "; stateless).");
                Bukkit.broadcastMessage(color(msg("raidRepeatLowOmenLine")
                        .replace("{level}", String.valueOf(badOmenLevel))
                        .replace("{required}", String.valueOf(floor))));
            }
            case DENY_REPEAT_WINDOW -> {
                String left = RaidRepeatBook.formatRemaining(
                        raidRepeatBook.remainingMs(now));
                logger().info("Raid victory inside the repeat window - no repeat"
                        + " credit (" + left + " left; stateless).");
                Bukkit.broadcastMessage(color(msg("raidRepeatWindowLine")
                        .replace("{left}", left)));
            }
            case REPEAT_CREDIT -> {
                List<UUID> winnerIds = new ArrayList<>();
                Map<UUID, String> winnerNames = new LinkedHashMap<>();
                for (Player p : event.getWinners()) {
                    if (p != null) {
                        winnerIds.add(p.getUniqueId());
                        winnerNames.put(p.getUniqueId(), p.getName());
                    }
                }
                raidRepeatBook.startWindow(now, raidRepeatWindowMs);
                raidRepeatBook.recordClear(winnerIds);
                saveState();
                Bukkit.getPluginManager().callEvent(new RaidRepeatEvent(
                        "raid", winnerIds, winnerNames, badOmenLevel,
                        raidRepeatBook.snapshotClears(),
                        raidRepeatBook.windowUntilMs(), now));
                logger().info("Raid REPEAT credited: " + winnerIds.size()
                        + " winner(s); next repeat at "
                        + new Date(raidRepeatBook.windowUntilMs()) + ".");
                Bukkit.broadcastMessage(color(msg("raidRepeatCreditLine")));
            }
            case FIRST_BREAK_PATH -> {
                // Unreachable: the caller routes FIRST_BREAK_PATH itself.
            }
        }
    }

    // ------------------------------------------------------------------
    // Raid pressure (v0.4.0, companion spec section 2)
    // ------------------------------------------------------------------

    /**
     * A raid over a qualifying omen opens a pressure session. The
     * omen floor is the trigger's own qualifying condition - a
     * tracked session exists exactly for raids that could credit
     * (or repeat-credit), so the difficulty Mike demanded guards
     * exactly the fights that pay.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidTrigger(RaidTriggerEvent event) {
        if (!raidPressureEnabled || event.getRaid() == null) {
            return;
        }
        int omen = event.getRaid().getBadOmenLevel();
        if (omen < raidOmenRequired) {
            return;
        }
        RaidSession session = new RaidSession();
        session.omenLevel = omen;
        session.lastActivityMs = System.currentTimeMillis();
        if (event.getPlayer() != null) {
            session.participants.add(event.getPlayer().getUniqueId());
        }
        raidSessions.put(event.getRaid(), session);
        applyExtraWaves(event.getRaid());
        logger().info("Raid pressure session opened (omen " + omen
                + ", health x" + raidPressureHealthMultiplier
                + ", attack x" + raidPressureAttackMultiplier + ").");
    }

    /**
     * Extra waves ride vanilla's own wave count (companion spec
     * section 2.1, rig gate R0): Raid.setTotalWaves is not part of
     * the published API surface this build compiles against, so
     * the count is raised reflectively and any failure is logged
     * once and the raid runs its stock waves - pressure never
     * breaks a raid. The settled default is 0 (no extra waves).
     */
    private void applyExtraWaves(Raid raid) {
        if (raidPressureExtraWaves <= 0) {
            return;
        }
        try {
            int current = raid.getTotalWaves();
            raid.getClass().getMethod("setTotalWaves", int.class)
                    .invoke(raid, current + raidPressureExtraWaves);
            logger().info("Raid pressure: total waves raised " + current
                    + " -> " + (current + raidPressureExtraWaves) + ".");
        } catch (ReflectiveOperationException | LinkageError e) {
            if (!raidExtraWavesLogged) {
                raidExtraWavesLogged = true;
                logger().warning("Raid pressure: extra waves unavailable"
                        + " (Raid.setTotalWaves not exposed); raids run stock"
                        + " wave counts. " + e.getClass().getSimpleName());
            }
        }
    }

    /**
     * Each spawning wave's raiders are scaled as they appear
     * (companion spec section 2.1): health by the wave's scale,
     * attack by the flat scale. Attribute bases are multiplied
     * from the raider's CURRENT base (its stock value), and health
     * refills to the new maximum - a raider enters at its scaled
     * strength, it is not pre-wounded by the scaling.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidSpawnWave(RaidSpawnWaveEvent event) {
        if (!raidPressureEnabled || event.getRaid() == null) {
            return;
        }
        RaidSession session = raidSessions.get(event.getRaid());
        if (session == null) {
            return;
        }
        int waveIndex = session.wavesSeen++;
        double healthScale = RaidPressureMath.waveHealthScale(waveIndex,
                raidPressureHealthMultiplier, raidPressureWaveRamp);
        double attackScale = RaidPressureMath.attackScale(raidPressureAttackMultiplier);
        for (Raider raider : event.getRaiders()) {
            if (raider == null) {
                continue;
            }
            try {
                AttributeInstance health = raider.getAttribute(Attribute.MAX_HEALTH);
                if (health != null) {
                    health.setBaseValue(health.getBaseValue() * healthScale);
                    raider.setHealth(health.getValue());
                }
                AttributeInstance attack = raider.getAttribute(Attribute.ATTACK_DAMAGE);
                if (attack != null) {
                    attack.setBaseValue(attack.getBaseValue() * attackScale);
                }
            } catch (Exception e) {
                logger().fine("Raid pressure: could not scale a raider: "
                        + e.getMessage());
            }
        }
        session.lastActivityMs = System.currentTimeMillis();
    }

    /**
     * Fight evidence for the pulse (companion spec section 2.1):
     * a participant is anyone who dealt damage to a raider of a
     * tracked raid or took damage from one; either blow refreshes
     * the session's activity stamp.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidCombat(EntityDamageByEntityEvent event) {
        if (!raidPressureEnabled) {
            return;
        }
        Raider raider = null;
        Player player = null;
        if (event.getEntity() instanceof Raider r
                && event.getDamager() instanceof Player p) {
            raider = r;
            player = p;
        } else if (event.getEntity() instanceof Raider r
                && event.getDamager() instanceof Projectile proj
                && proj.getShooter() instanceof Player p) {
            raider = r;
            player = p;
        } else if (event.getDamager() instanceof Raider r
                && event.getEntity() instanceof Player p) {
            raider = r;
            player = p;
        }
        if (raider == null || player == null || raider.getRaid() == null) {
            return;
        }
        RaidSession session = raidSessions.get(raider.getRaid());
        if (session == null) {
            return;
        }
        session.participants.add(player.getUniqueId());
        session.lastActivityMs = System.currentTimeMillis();
    }

    /**
     * The attrition pulse (companion spec section 2.1): while a
     * tracked raid is hot, every participant standing near the
     * raid takes the pulse as real MAGIC damage through the normal
     * pipeline (armor, resistance and shields answer it as they
     * answer any spell - the pulse never writes health directly).
     * Sessions whose raid has ended are pruned by onRaidFinish;
     * a session gone quiet for fifteen minutes is abandoned here.
     */
    private void raidPulseTick() {
        if (raidSessions.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        long intervalMs = raidPulseIntervalSeconds * 1000L;
        long hotMs = raidPulseHotSeconds * 1000L;
        List<Raid> stale = new ArrayList<>();
        for (Map.Entry<Raid, RaidSession> e : raidSessions.entrySet()) {
            Raid raid = e.getKey();
            RaidSession session = e.getValue();
            if (raid.getStatus() != Raid.RaidStatus.ONGOING
                    || now - session.lastActivityMs > 15L * 60_000L) {
                stale.add(raid);
                continue;
            }
            if (!RaidPressureMath.pulseDue(session.lastActivityMs, session.lastPulseMs,
                    now, intervalMs, hotMs)) {
                continue;
            }
            session.lastPulseMs = now;
            Location center = raid.getLocation();
            if (center == null || center.getWorld() == null) {
                continue;
            }
            double rangeSq = raidPulseRange * raidPulseRange;
            for (UUID id : session.participants) {
                Player player = Bukkit.getPlayer(id);
                if (player == null || player.isDead()
                        || (player.getGameMode() != org.bukkit.GameMode.SURVIVAL
                                && player.getGameMode() != org.bukkit.GameMode.ADVENTURE)) {
                    continue;
                }
                Location at = player.getLocation();
                if (at.getWorld() == null || !at.getWorld().equals(center.getWorld())
                        || at.distanceSquared(center) > rangeSq) {
                    continue;
                }
                try {
                    player.damage(raidPulseDamage, raidPulseSource());
                } catch (Throwable t) {
                    player.damage(raidPulseDamage);
                }
            }
        }
        for (Raid raid : stale) {
            raidSessions.remove(raid);
        }
    }

    /** The MAGIC damage source for the pulse, built once. */
    private org.bukkit.damage.DamageSource raidPulseSource() {
        if (raidPulseSource == null) {
            raidPulseSource = org.bukkit.damage.DamageSource.builder(
                    io.papermc.paper.registry.RegistryAccess.registryAccess()
                            .getRegistry(io.papermc.paper.registry.RegistryKey.DAMAGE_TYPE)
                            .getOrThrow(io.papermc.paper.registry.keys.DamageTypeKeys.MAGIC))
                    .build();
        }
        return raidPulseSource;
    }

    // ------------------------------------------------------------------
    // Join catch-up (v0.2.0)
    // ------------------------------------------------------------------

    /**
     * A few seconds after a player joins (so the message is not buried in
     * the join spam), settle their seen-stage against the campaign: send
     * the ONE combined catch-up if they missed any beats, start them
     * silently if they are new, clamp silently if a revoke dropped the
     * stage under them. The exact rules live in CatchUpTracker.
     *
     * If a seal falls while the delayed check is still pending, the fall
     * path advances every online player (this one included) first, so the
     * check then finds nothing to say: they heard it live.
     */
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!catchUpEnabled) {
            return;
        }
        Player player = event.getPlayer();
        long delaySeconds = Math.max(0L, cfgLong("catchup.joinDelaySeconds", 5L));
        Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
            if (!player.isOnline()) {
                return;
            }
            int current = state.brokenCount();
            CatchUpTracker.JoinResult result = catchUp.evaluateJoin(player.getUniqueId(), current);
            if (result.changed()) {
                saveState();
            }
            if (!result.missedBeats().isEmpty()) {
                sendCatchUp(player, result.missedBeats());
                // The narrator replays the voice line for the highest
                // missed stage, to this player only (v0.3.0). evaluateJoin
                // has already advanced the seen-stage, so this join is the
                // one and only delivery.
                narration.replaySound(result.missedBeats()).ifPresent(sound -> {
                    playNarrationSound(player, sound);
                    logger().info("Narration catch-up replay: " + sound
                            + " for " + player.getName() + ".");
                });
            }
        }, delaySeconds * 20L);
    }

    // ------------------------------------------------------------------
    // Java narrator pack delivery (v0.3.2)
    // ------------------------------------------------------------------

    /**
     * Offer the narrator pack to a freshly joined player, a couple of
     * seconds in (the server.properties pack prompt gets the login
     * moment to itself, and the catch-up check runs on its own clock).
     * Only confirmed-Java players are ever offered: Bedrock players
     * already receive the narrator through Geyser's forced pack, and
     * an unknown platform means no send. The NarratorPackPrompt
     * discipline decides who is asked at all. Independent of the
     * catch-up toggle: this is delivery, not messaging.
     */
    @EventHandler
    public void onPlayerJoinNarratorPack(PlayerJoinEvent event) {
        if (!narratorPackEnabled) {
            return;
        }
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> offerNarratorPack(player),
                narratorPackSendDelayTicks);
    }

    private void offerNarratorPack(Player player) {
        if (!narratorPackEnabled || !player.isOnline()) {
            return;
        }
        Boolean bedrock = GateForms.bedrockOrNull(player, logger());
        NarratorPackPrompt.Platform platform = bedrock == null
                ? NarratorPackPrompt.Platform.UNKNOWN
                : bedrock
                        ? NarratorPackPrompt.Platform.BEDROCK
                        : NarratorPackPrompt.Platform.JAVA;
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        NarratorPackPrompt.Record record = narratorPackPrompt.record(uuid);
        if (NarratorPackPrompt.decideOffer(platform, record, narratorPackMaxOffers)
                != NarratorPackPrompt.Action.SEND) {
            return;
        }
        int offerNumber = NarratorPackPrompt.nextOfferNumber(record);
        String prompt = NarratorPack.buildPrompt(
                narratorPackPromptBody, offerNumber, narratorPackMaxOffers);
        try {
            player.addResourcePack(NarratorPack.PACK_ID, narratorPackUrl,
                    NarratorPack.parseSha1(narratorPackSha1), prompt, false);
        } catch (Exception e) {
            logger().fine("Could not offer the narrator pack to "
                    + player.getName() + ": " + e.getMessage());
            return;
        }
        narratorPackPrompt.applySend(uuid, now);
        saveNarratorPackState();
        logger().info("Narrator pack offered to " + player.getName()
                + " (Java delivery, offer " + offerNumber + " of "
                + narratorPackMaxOffers + ").");
    }

    /**
     * Track the fate of OUR pack offer only: the event also fires for
     * the server.properties narrator copy, the Quartermaster pack, and
     * any other pack, and those are matched out by the pack id before
     * anything is read into our records.
     */
    @EventHandler
    public void onNarratorPackStatus(PlayerResourcePackStatusEvent event) {
        if (!NarratorPack.PACK_ID.equals(event.getID())) {
            return;
        }
        NarratorPack.Status status = NarratorPack.mapStatus(event.getStatus().name());
        if (narratorPackPrompt.applyStatus(event.getPlayer().getUniqueId(), status,
                System.currentTimeMillis())) {
            saveNarratorPackState();
            logger().info("Narrator pack " + status + " for "
                    + event.getPlayer().getName() + " (Java delivery).");
        }
    }

    // ------------------------------------------------------------------
    // Narration (v0.3.0)
    // ------------------------------------------------------------------

    /**
     * The narrator's moment for a stage that just opened: the stage's
     * voice line plays for everyone online, then the stage's guide lines
     * are broadcast one at a time, staggered by the configured delay.
     *
     * Everything here is guarded: narration is garnish on the seal fall,
     * never load-bearing. A missing resource pack is invisible server-side
     * (the client simply has no such sound and stays silent), and any
     * unexpected failure is caught and logged so the fall path completes
     * exactly as it did before 0.3.0.
     */
    private void runNarrationMoment(int stage) {
        if (!narration.enabled()) {
            return;
        }
        try {
            narration.momentSound(stage).ifPresent(sound -> {
                int targets = 0;
                for (Player p : Bukkit.getOnlinePlayers()) {
                    playNarrationSound(p, sound);
                    targets++;
                }
                logger().info("Narration: voice line " + sound + " dispatched to "
                        + targets + " online player(s) (stage " + stage + ").");
            });
            List<String> guide = narration.guideLines(stage);
            long stepTicks = narration.guideLineDelaySeconds() * 20L;
            for (int i = 0; i < guide.size(); i++) {
                final String line = guide.get(i);
                final int index = i + 1;
                final int total = guide.size();
                Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
                    Bukkit.broadcastMessage(color(line));
                    logger().info("Narration guide (stage " + stage + ", line "
                            + index + " of " + total + ") sent.");
                }, stepTicks * (i + 1));
            }
        } catch (Exception e) {
            logger().warning("Narration moment failed (stage " + stage + "): "
                    + e.getMessage());
        }
    }

    /**
     * Send one custom sound to one player. The string-keyed playsound is
     * a client-side lookup: an unknown or unloaded sound name can never
     * throw here in practice, but the guard keeps the promise that
     * narration cannot break a seal fall or a join.
     */
    private void playNarrationSound(Player player, String sound) {
        try {
            player.playSound(player.getLocation(), sound, SoundCategory.MASTER, 1.0f, 1.0f);
        } catch (Exception e) {
            logger().fine("Narration sound " + sound + " could not be sent to "
                    + player.getName() + ": " + e.getMessage());
        }
    }

    /** The combined catch-up: one header, then one line per missed beat. */
    private void sendCatchUp(Player player, List<Integer> missedBeats) {
        player.sendMessage(color(msg("catchupHeader")
                .replace("{broken}", String.valueOf(state.brokenCount()))
                .replace("{total}", String.valueOf(state.requiredCount()))));
        for (int beat : missedBeats) {
            if (beat >= 1 && beat <= beats.size()) {
                player.sendMessage(color(beats.get(beat - 1).line()));
            }
        }
        logger().info("Catch-up sent to " + player.getName()
                + ": beats " + missedBeats + " (stage " + state.brokenCount() + ").");
    }

    // ------------------------------------------------------------------
    // The gate
    // ------------------------------------------------------------------

    private boolean gateActive() {
        return gateEnabled && !state.isUnlocked();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        if (!gateActive()) {
            return;
        }
        Player player = event.getPlayer();
        if (player.hasPermission("excelguildgate.bypass")) {
            return;
        }
        String body = event.getMessage();
        if (body.startsWith("/")) {
            body = body.substring(1);
        }
        String token = body.split("\\s+")[0].toLowerCase(Locale.ROOT);
        int colon = token.lastIndexOf(':');
        if (colon >= 0) {
            token = token.substring(colon + 1);
        }
        if (token.equals("ag") || token.equals("adventurersguild")) {
            event.setCancelled(true);
            notifyLocked(player, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!gateActive()) {
            return;
        }
        Location to = event.getTo();
        if (to == null || to.getWorld() == null) {
            return;
        }
        if (!GUILD_WORLD.equals(to.getWorld().getName())) {
            return;
        }
        Player player = event.getPlayer();
        if (player.hasPermission("excelguildgate.bypass")) {
            return;
        }
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        Long last = lastGateNotice.get(player.getUniqueId());
        if (last == null || now - last >= GATE_NOTICE_THROTTLE_MS) {
            lastGateNotice.put(player.getUniqueId(), now);
            notifyLocked(player, false);
        }
    }

    /**
     * Locked-gate feedback: the one-line notice, then the quest view.
     *
     * openView=true (the /ag command path) opens the full quest view, the
     * exact renderer /seals uses: a Cumulus form for Bedrock players, the
     * chat panel for Java. If a form cannot be opened in the player's
     * current state (Geyser hiccup, form send failure), showSeals falls
     * back to the chat panel on its own, so the player always gets the
     * quest either way.
     *
     * openView=false (the teleport path) sends the chat panel only: a
     * teleport event can refire repeatedly (portals), and popping a form
     * from inside one is unreliable, so the notice plus panel is the safe
     * channel there. This path is throttled per player.
     */
    private void notifyLocked(Player player, boolean openView) {
        player.sendMessage(color(msg("lockedCommandMessage")));
        if (openView) {
            showSeals(player);
        } else {
            sendQuestPanel(player);
        }
    }

    // ------------------------------------------------------------------
    // Presentation: /seals quest page
    // ------------------------------------------------------------------

    /** Colored chat lines (Java panel and fallbacks). */
    private List<String> questLines() {
        List<String> lines = new ArrayList<>();
        lines.add(color(msg("lockedHeader")));
        for (SealDef def : defs.values()) {
            if (!def.enabled()) {
                continue;
            }
            if (state.isBroken(def.id())) {
                lines.add(color("&a✔ " + def.name()));
            } else {
                lines.add(color("&7✘ " + def.name() + ": &8" + def.hint()));
            }
        }
        if (state.isUnlocked()) {
            lines.add(color(msg("questFooterOpen")));
        } else {
            lines.add(color(msg("progressLine")
                    .replace("{broken}", String.valueOf(state.brokenCount()))
                    .replace("{total}", String.valueOf(state.requiredCount()))));
            lines.add(color(msg("questFooterLocked")));
        }
        return lines;
    }

    /** Plain-text lines for the Bedrock form body (no color codes). */
    private List<String> questLinesPlain() {
        List<String> lines = new ArrayList<>();
        for (SealDef def : defs.values()) {
            if (!def.enabled()) {
                continue;
            }
            if (state.isBroken(def.id())) {
                lines.add("✔ " + def.name() + " - broken");
            } else {
                lines.add("✘ " + def.name() + ": " + def.hint());
            }
        }
        if (state.isUnlocked()) {
            lines.add("");
            lines.add("The guild is open! Type /ag to visit.");
        } else {
            lines.add("");
            lines.add("Progress: " + state.brokenCount() + " of " + state.requiredCount()
                    + " seals broken.");
            lines.add("The guild opens when every seal is broken.");
        }
        return lines;
    }

    private void sendQuestPanel(Player player) {
        for (String line : questLines()) {
            player.sendMessage(line);
        }
    }

    private void showSeals(Player player) {
        if (GateForms.isBedrockPlayer(player, logger())) {
            String content = String.join("\n", questLinesPlain());
            boolean sent = GateForms.sendSimpleForm(player, msg("questTitle"), content,
                    SealsNav.BUTTONS,
                    id -> { if (SealsNav.isBack(id)) openServerMenu(player); },
                    logger());
            if (sent) {
                return;
            }
        }
        sendQuestPanel(player);
    }

    /** BB-16 (0.4.1): the fleet-standard Server Menu opener — the
     *  "menu" command (ExcelMenu's /menu, the same opener the other
     *  back-button fixes use). Pure navigation: it reads and writes
     *  no guild or seal state. A failed open tells the player and
     *  logs; it never throws. */
    private void openServerMenu(Player player) {
        if (!player.performCommand(SealsNav.SERVER_MENU_COMMAND)) {
            player.sendMessage(color("&cThe main menu could not open."));
            logger().warning("GuildGate: /menu failed for " + player.getName());
        }
    }

    // ------------------------------------------------------------------
    // Commands
    // ------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("seals")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Only players can use /seals.");
                return true;
            }
            showSeals((Player) sender);
            return true;
        }
        if (cmd.getName().equalsIgnoreCase("guildgate")) {
            return guildGate(sender, args);
        }
        return false;
    }

    private boolean guildGate(CommandSender sender, String[] args) {
        if (args.length>0 && args[0].equalsIgnoreCase("recovery")) return recoveryCommand(sender,args);
        if (!sender.hasPermission("excelguildgate.admin")) {
            sender.sendMessage(color("&cYou do not have permission to use /guildgate."));
            return true;
        }
        if (args.length == 0) {
            sendAdminUsage(sender);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status":
                sendStatus(sender);
                return true;
            case "grant":
            case "revoke": {
                if (args.length < 2) {
                    sender.sendMessage(color("&cUsage: /guildgate " + args[0].toLowerCase(Locale.ROOT)
                            + " <seal>. Valid seals: " + String.join(", ", SEAL_ORDER)));
                    return true;
                }
                String sealId = args[1].toLowerCase(Locale.ROOT);
                if (!state.isKnown(sealId)) {
                    sender.sendMessage(color("&cUnknown seal '" + args[1]
                            + "'. Valid seals: " + String.join(", ", SEAL_ORDER)));
                    return true;
                }
                boolean changed;
                if (args[0].equalsIgnoreCase("grant")) {
                    boolean wasUnlocked = state.isUnlocked();
                    changed = state.grant(sealId, System.currentTimeMillis());
                    if (changed) {
                        saveState();
                        logger().info("[GuildGate] " + sender.getName() + " granted seal " + sealId
                                + " (" + state.brokenCount() + " of " + state.requiredCount() + ").");
                        if (!wasUnlocked && state.isUnlocked()) {
                            logger().info("All seals broken: the Adventurers Guild is now OPEN.");
                        }
                    }
                    sender.sendMessage(color(changed
                            ? "&aSeal granted: &f" + defs.get(sealId).name()
                            : "&7Seal already broken: &f" + defs.get(sealId).name()));
                } else {
                    changed = state.revoke(sealId);
                    if (changed) {
                        saveState();
                        logger().info("[GuildGate] " + sender.getName() + " revoked seal " + sealId
                                + " (" + state.brokenCount() + " of " + state.requiredCount() + ").");
                    }
                    sender.sendMessage(color(changed
                            ? "&aSeal revoked: &f" + defs.get(sealId).name() + " &7(the guild relocks if it was open)"
                            : "&7Seal was not broken: &f" + defs.get(sealId).name()));
                }
                sender.sendMessage(color("&7Guild is now &f" + (state.isUnlocked() ? "OPEN" : "LOCKED")
                        + " &7(" + state.brokenCount() + " of " + state.requiredCount() + " seals broken)."));
                return true;
            }
            case "reset": {
                state.reset();
                saveState();
                logger().info("[GuildGate] " + sender.getName()
                        + " reset the Road to the Guild. All seals restored, guild LOCKED.");
                sender.sendMessage(color("&aRoad to the Guild reset. All seals restored, guild is LOCKED."));
                return true;
            }
            case "open": {
                boolean changed = state.openAll(System.currentTimeMillis());
                saveState();
                logger().info("[GuildGate] " + sender.getName()
                        + " opened the guild with /guildgate open. All seals marked broken.");
                sender.sendMessage(color(changed
                        ? "&aAll seals marked broken. The guild is OPEN."
                        : "&7The guild was already open."));
                return true;
            }
            case "catchup":
                return guildGateCatchup(sender, args);
            case "narrate":
                return guildGateNarrate(sender, args);
            case "packreset":
                return guildGatePackReset(sender, args);
            default:
                sendAdminUsage(sender);
                return true;
        }
    }

    /**
     * /guildgate packreset &lt;player|all&gt;: the manual escape hatch
     * for the narrator pack's five-chances rule (v0.3.2). Clears a
     * player's offer record so their offers start again at 1 of 5 -
     * for the player who swears they never saw the prompt. A player
     * who already accepted the pack is left untouched and reported
     * as such; "all" resets every non-accepted player and reports
     * the counts. The target is a player name (anyone who has played
     * here resolves, online or off) or a raw UUID for offline
     * players. Console-usable; like every /guildgate subcommand it
     * sits behind the excelguildgate.admin permission.
     */
    private boolean guildGatePackReset(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /guildgate packreset <player|all>"));
            return true;
        }
        if (args[1].equalsIgnoreCase("all")) {
            NarratorPackPrompt.ResetSummary summary = narratorPackPrompt.resetAll();
            if (summary.resetCount() > 0) {
                saveNarratorPackState();
            }
            logger().info("[GuildGate] " + sender.getName() + " reset narrator pack offers"
                    + " for all: " + summary.resetCount() + " reset, "
                    + summary.keptAcceptedCount() + " already had the pack.");
            sender.sendMessage(color("&aNarrator pack offers reset for &f"
                    + summary.resetCount() + " &aplayer(s)."
                    + (summary.keptAcceptedCount() > 0
                            ? " &7(" + summary.keptAcceptedCount()
                                    + " already have the pack - left untouched.)"
                            : "")));
            return true;
        }
        UUID targetId = null;
        String display = args[1];
        try {
            targetId = UUID.fromString(args[1]);
        } catch (IllegalArgumentException notUuid) {
            OfflinePlayer known = resolveKnownPlayer(args[1]);
            if (known != null) {
                targetId = known.getUniqueId();
                if (known.getName() != null) {
                    display = known.getName();
                }
            }
        }
        if (targetId == null) {
            sender.sendMessage(color("&cNo player named '" + args[1]
                    + "' has been seen on this server. For an offline player, "
                    + "use their UUID."));
            return true;
        }
        Player online = Bukkit.getPlayer(targetId);
        if (online != null) {
            display = online.getName();
        }
        NarratorPackPrompt.ResetResult result = narratorPackPrompt.reset(targetId);
        switch (result) {
            case RESET -> {
                saveNarratorPackState();
                logger().info("[GuildGate] " + sender.getName()
                        + " reset narrator pack offers for " + display + ".");
                sender.sendMessage(color("&aNarrator pack offers reset for &f" + display
                        + "&a: their next join offers &f1 of " + narratorPackMaxOffers
                        + " &aagain."));
            }
            case ALREADY_HAS_PACK -> sender.sendMessage(color("&e" + display
                    + " &7already has the narrator pack - nothing to reset."));
            case NO_RECORD -> sender.sendMessage(color("&e" + display
                    + " &7has no narrator pack offer record - nothing to reset."));
        }
        return true;
    }

    /**
     * /guildgate narrate &lt;1-5&gt;: preview a stage's narration moment
     * (voice line + staggered guide) for everyone online, WITHOUT touching
     * the campaign: no seal is credited and no seen-stage moves. This is
     * how the narrator gets auditioned and how a stage's guide wording is
     * checked in game; the real moment fires on the celebrated fall path.
     * Console-usable (with nobody online, the guide still broadcasts and
     * the sound dispatch is logged at 0 targets).
     */
    private boolean guildGateNarrate(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /guildgate narrate <stage 1-"
                    + NarrationGuide.STAGE_COUNT + ">"));
            return true;
        }
        int stage;
        try {
            stage = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(color("&cUsage: /guildgate narrate <stage 1-"
                    + NarrationGuide.STAGE_COUNT + ">"));
            return true;
        }
        if (stage < 1 || stage > NarrationGuide.STAGE_COUNT) {
            sender.sendMessage(color("&cStage must be 1-" + NarrationGuide.STAGE_COUNT + "."));
            return true;
        }
        if (!narration.enabled()) {
            sender.sendMessage(color("&7Narration is off (narration.enabled is false);"
                    + " nothing to preview."));
            return true;
        }
        logger().info("[GuildGate] " + sender.getName()
                + " triggered a narration preview for stage " + stage + ".");
        runNarrationMoment(stage);
        sender.sendMessage(color("&aNarration preview fired for stage &f" + stage
                + " &a(voice line + guide, everyone online). Campaign state untouched."));
        return true;
    }

    /**
     * /guildgate catchup &lt;player&gt; [reset]: show a player's seen-stage,
     * or set it to 0 so their next join replays every catch-up beat up to
     * the current stage. Console-usable (the sender only needs the admin
     * permission the whole command already requires).
     */
    private boolean guildGateCatchup(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /guildgate catchup <player> [reset]"));
            return true;
        }
        OfflinePlayer target = resolveKnownPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(color("&cNo player named '" + args[1]
                    + "' has been seen on this server."));
            return true;
        }
        String display = target.getName() != null ? target.getName() : args[1];
        int current = state.brokenCount();
        if (args.length >= 3) {
            if (!args[2].equalsIgnoreCase("reset")) {
                sender.sendMessage(color("&cUsage: /guildgate catchup <player> [reset]"));
                return true;
            }
            if (catchUp.setSeen(target.getUniqueId(), 0)) {
                saveState();
            }
            logger().info("[GuildGate] " + sender.getName() + " reset catch-up for "
                    + display + " to stage 0.");
            sender.sendMessage(color("&aCatch-up reset for &f" + display
                    + "&a: their next join replays "
                    + (current == 0
                            ? "nothing (the campaign is at stage 0)."
                            : "every beat up to stage &f" + current + "&a.")));
            return true;
        }
        Integer seenStage = catchUp.seenStage(target.getUniqueId());
        if (seenStage == null) {
            sender.sendMessage(color("&e" + display + " &7has no catch-up record yet; they start"
                    + " silently at the current stage (&f" + current + "&7)."));
        } else if (seenStage < current) {
            sender.sendMessage(color("&e" + display + " &7has been told through stage &f" + seenStage
                    + " &7of &f" + current + "&7; the missed beats arrive on their next join."));
        } else if (seenStage > current) {
            sender.sendMessage(color("&e" + display + " &7has been told through stage &f" + seenStage
                    + " &7, past the current &f" + current + " &7(a revoke dropped it); the mark"
                    + " clamps silently on their next join."));
        } else {
            sender.sendMessage(color("&e" + display + " &7has been told through stage &f" + seenStage
                    + " &7of &f" + current + "&7. Fully caught up."));
        }
        return true;
    }

    /**
     * Resolve a player name for the catch-up admin commands: an online
     * player first, then anyone who has played here before. A name that
     * has never been seen resolves to null (no phantom records under
     * made-up UUIDs).
     *
     * The last-resort route reads the server's own usercache.json:
     * current Paper does not enumerate cache-only players through
     * getOfflinePlayers(), and hasPlayedBefore() misses them too
     * (scratch-verified on Paper 26.2), while the vanilla whitelist —
     * which reads the same cache — resolves them fine. A cache entry is
     * only accepted with proof the player was actually here: a
     * playerdata or stats file, or an existing catch-up record.
     */
    private OfflinePlayer resolveKnownPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
            if (p.getName() != null && p.getName().equalsIgnoreCase(name)) {
                return p;
            }
        }
        OfflinePlayer named = Bukkit.getOfflinePlayer(name);
        if (named.hasPlayedBefore() || named.isOnline()) {
            return named;
        }
        UUID cached = lookupUserCache(name);
        if (cached != null && (catchUp.seenStage(cached) != null || hasPlayedHere(cached))) {
            return Bukkit.getOfflinePlayer(cached);
        }
        return null;
    }

    private static final Pattern CACHE_NAME =
            Pattern.compile("\"name\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern CACHE_UUID =
            Pattern.compile("\"uuid\"\\s*:\\s*\"([0-9a-fA-F-]{36})\"");

    /** Name to UUID from the server root's usercache.json, or null. */
    private UUID lookupUserCache(String name) {
        try {
            File cacheFile = new File(Bukkit.getWorldContainer(), "usercache.json");
            if (!cacheFile.isFile()) {
                return null;
            }
            String json = Files.readString(cacheFile.toPath());
            for (String entry : json.split("\\},\\s*\\{")) {
                Matcher nm = CACHE_NAME.matcher(entry);
                Matcher um = CACHE_UUID.matcher(entry);
                if (nm.find() && um.find()
                        && nm.group(1).equalsIgnoreCase(name)) {
                    return UUID.fromString(um.group(1));
                }
            }
        } catch (Exception e) {
            logger().fine("usercache.json lookup failed: " + e.getMessage());
        }
        return null;
    }

    /** True when a playerdata or stats file exists for the UUID. */
    private boolean hasPlayedHere(UUID id) {
        if (Bukkit.getWorlds().isEmpty()) {
            return false;
        }
        World first = Bukkit.getWorlds().get(0);
        // Playerdata lives at the level root (world container + world
        // name) in both the classic layout and Paper 26.2's
        // dimension-folder layout, where getWorldFolder() points into
        // dimensions/... instead; check both bases.
        File levelRoot = new File(Bukkit.getWorldContainer(), first.getName());
        for (File base : new File[]{levelRoot, first.getWorldFolder()}) {
            if (base != null && (new File(base, "playerdata/" + id + ".dat").isFile()
                    || new File(base, "stats/" + id + ".json").isFile())) {
                return true;
            }
        }
        return false;
    }

    private void sendAdminUsage(CommandSender sender) {
        sender.sendMessage(color("&6/guildgate &7- Road to the Guild admin"));
        sender.sendMessage(color("&e/guildgate status &7- seals and lock state"));
        sender.sendMessage(color("&e/guildgate grant <seal> &7- mark a seal broken"));
        sender.sendMessage(color("&e/guildgate revoke <seal> &7- un-break a seal"));
        sender.sendMessage(color("&e/guildgate reset &7- clear all seals and relock"));
        sender.sendMessage(color("&e/guildgate open &7- break all seals and open the guild (quiet)"));
        sender.sendMessage(color("&e/guildgate catchup <player> &7- show a player's catch-up stage"));
        sender.sendMessage(color("&e/guildgate catchup <player> reset &7- replay their catch-ups next join"));
        sender.sendMessage(color("&e/guildgate narrate <1-5> &7- preview a stage's narration (no state change)"));
        sender.sendMessage(color("&e/guildgate packreset <player|all> &7- reset narrator pack offers (accepted players untouched)"));
        sender.sendMessage(color("&7Valid seals: &f" + String.join(", ", SEAL_ORDER)));
    }

    private void sendStatus(CommandSender sender) {
        SimpleDateFormat fmt = new SimpleDateFormat("MMM d, h:mm a", Locale.US);
        sender.sendMessage(color("&6— Road to the Guild: status —"));
        sender.sendMessage(color("&7Gate: &f" + (gateEnabled ? "enabled" : "DISABLED in config")
                + " &7| Guild: &f" + (state.isUnlocked() ? "OPEN" : "LOCKED")
                + " &7| Progress: &f" + state.brokenCount() + " of " + state.requiredCount()));
        if (state.isUnlocked() && state.unlockTimestampMillis() > 0L) {
            sender.sendMessage(color("&7Unlocked: &f" + fmt.format(new Date(state.unlockTimestampMillis()))));
        }
        for (SealDef def : defs.values()) {
            SealState.SealRecord rec = state.record(def.id());
            StringBuilder line = new StringBuilder();
            line.append(rec != null ? "&a✔ " : "&7✘ ");
            line.append(def.name()).append(" &8(").append(def.id()).append(")");
            if (!def.enabled()) {
                line.append(" &7- disabled in config, not required");
            }
            if (rec != null) {
                line.append(" &7- ").append(fmt.format(new Date(rec.timestampMillis())));
                if (rec.killer() != null) {
                    line.append(" by ").append(rec.killer());
                }
            }
            sender.sendMessage(color(line.toString()));
        }
        if (state.isBroken("raid")) {
            long left = raidRepeatBook.remainingMs(System.currentTimeMillis());
            sender.sendMessage(color("&7Raid repeat: &f" + (left > 0L
                    ? "next repeat in " + RaidRepeatBook.formatRemaining(left)
                    : "ready - win a raid at the strongest omen to earn the spoils again")));
        }
        for (String extra : bossTrialStatusLines()) {
            sender.sendMessage(color(extra));
        }
    }

    /**
     * ExcelBossTrial's status lines (its credit cooldowns), read by
     * reflection so this plugin keeps no hard dependency on it:
     * absent plugin, absent API, or any failure simply means no
     * extra lines - the status output is then exactly 0.3.0's.
     */
    private List<String> bossTrialStatusLines() {
        try {
            Class<?> api = Class.forName("com.winkreyes.excelbosstrial.api.BossTrialAPI");
            Object lines = api.getMethod("statusLines").invoke(null);
            if (lines instanceof List<?> list) {
                List<String> out = new ArrayList<>();
                for (Object o : list) {
                    if (o != null) {
                        out.add(o.toString());
                    }
                }
                return out;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // BossTrial not installed (or its API moved): no lines.
        }
        return List.of();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("guildgate")) {
            return null;
        }
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("status", "grant", "revoke", "reset", "open", "catchup", "narrate", "packreset")) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(sub);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("narrate")) {
            for (int s = 1; s <= NarrationGuide.STAGE_COUNT; s++) {
                if (String.valueOf(s).startsWith(args[1])) {
                    out.add(String.valueOf(s));
                }
            }
        } else if (args.length == 2
                && (args[0].equalsIgnoreCase("grant") || args[0].equalsIgnoreCase("revoke"))) {
            for (String id : SEAL_ORDER) {
                if (id.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(id);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("catchup")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT)
                        .startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(p.getName());
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("packreset")) {
            if ("all".startsWith(args[1].toLowerCase(Locale.ROOT))) {
                out.add("all");
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT)
                        .startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(p.getName());
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("catchup")) {
            if ("reset".startsWith(args[2].toLowerCase(Locale.ROOT))) {
                out.add("reset");
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String msg(String key) {
        String fallback = switch (key) {
            case "questTitle" -> "The Road to the Guild";
            case "lockedCommandMessage" -> "&cThe Adventurers Guild is still sealed.";
            case "lockedHeader" -> "&6— The Road to the Guild —";
            case "sealBrokenLine1" -> "&6Seal broken: &f{flavor}";
            case "raidNoWinnerLine" -> "&eThe raid is broken and the village is safe - but no champion stood among its winners, so the raid seal does not break. A raid won with one of our own among its heroes will count.";
            case "raidLowOmenLine" -> "&eThe raid is broken and the village is safe - but the omen behind it reached only level {level}, and the raid seal answers only to the strongest omen: level {required}. Win a raid at Bad Omen level {required} and the seal will break.";
            case "raidRepeatCreditLine" -> "&aThe raid is broken AGAIN - the village's heroes earn the repeat spoils! The raid seal stands, and its spoils can be earned again in a day.";
            case "raidRepeatWindowLine" -> "&eThe raid is broken and the village is safe - but the raid seal's spoils were earned too recently. They can be earned again in {left}.";
            case "raidRepeatNoWinnerLine" -> "&eThe raid is broken and the village is safe - but no champion stood among its winners, so no repeat spoils are earned. Win with one of our own among the heroes and the spoils pay.";
            case "raidRepeatLowOmenLine" -> "&eThe raid is broken and the village is safe - but repeat spoils answer only to the strongest omen: the raid reached level {level}, and repeats take level {required}. Win at Bad Omen level {required} and the spoils pay.";
            case "sealBrokenLine2" -> "&7Road to the Guild: &a{broken} of {total} &7seals broken.";
            case "unlockLine1" -> "&6&lThe Road to the Guild is complete!";
            case "unlockLine2" -> "&eEvery seal is broken. The Adventurers Guild is open! Type /ag to visit.";
            case "progressLine" -> "&7Progress: &a{broken} of {total} &7seals broken.";
            case "catchupHeader" -> "&6&lWhile you were away:";
            case "questFooterLocked" -> "&7The guild opens when every seal is broken.";
            case "questFooterOpen" -> "&aThe guild is open! &7Type &f/ag &7to visit.";
            default -> "";
        };
        return cfgStr("messages." + key, fallback);
    }

    private static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}

// ExcelGuildGate - a Wink Reyes Valley Excel plugin.
