package com.winkreyes.exceltrainingwheels;

import com.winkreyes.exceltrainingwheels.core.BossDivision;
import com.winkreyes.exceltrainingwheels.core.CompensationTable;
import com.winkreyes.exceltrainingwheels.core.CopperDoors;
import com.winkreyes.exceltrainingwheels.core.DoorHoldRule;
import com.winkreyes.exceltrainingwheels.core.ProtectedRegistry;
import com.winkreyes.exceltrainingwheels.core.RaidDivision;
import com.winkreyes.exceltrainingwheels.core.ShieldRule;
import com.winkreyes.exceltrainingwheels.core.SiegeBook;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.ComplexEntityPart;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreakDoorEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * ExcelTrainingWheels — the Training Wheels Protocol (Mike's design,
 * approved Oct 19, 2026; named for Stark's suit protocol in
 * Spider-Man: Homecoming: limits in place until the wearer is
 * ready, and Mike holds the switch).
 *
 * Three pieces, one principle: PROTECTION FOLLOWS THE CHILD.
 *  1. KID SHIELD — listed players take reduced damage from hostile
 *     mobs only (melee / mob-shot projectiles / creeper blasts),
 *     scaled at HIGH priority on the victim axis. Invisible: no
 *     messages, titles, particles or sounds, ever.
 *     0.1.1 adds SEAL COMPENSATION (Mike's absolute line): the
 *     factor holds against the mob's UNSCALED damage, so for
 *     ELITE damagers (EliteMobs gateway seam) the player's base
 *     factor is divided by the current ladder damage-dealt
 *     multiplier (seal count read reflectively from GuildGate,
 *     cached; config table mirrors the ladder). Non-elite mobs
 *     always use the flat base factor. See core/CompensationTable.
 *     0.1.2 adds RAID COMPENSATION (Mike's rule, Oct 21, 2026 —
 *     the same absolute line, against ExcelRaidBuff): a raid
 *     buff raises a raider's damage through its attack
 *     ATTRIBUTE, so on MELEE causes only (ENTITY_ATTACK /
 *     ENTITY_SWEEP_ATTACK) the effective factor is divided by
 *     the buff factor stored on the damager (reflective
 *     ExcelRaidBuffAPI read, mirroring the EliteMobs seam).
 *     The read is 1.0 for unbuffed damagers, for elites (never
 *     raid-buffed), and whenever the seam is unbound — the only
 *     states where 1.0 is correct, because there nothing is
 *     buffed. Projectiles and potions were never attribute-
 *     scaled and are never divided, or the protected player
 *     would drop BELOW the guaranteed quarter. See
 *     core/RaidDivision.
 *     0.1.3 adds BOSSTRIAL COMPENSATION (Mike's absolute line,
 *     restated Nov 2, 2026 — the TW-PRESSURE-CHECK found the
 *     third seam missing): ExcelBossTrial scales a seal boss's
 *     outgoing damage by chapter multiplier x attrition ramp,
 *     so on TW-admitted causes from a seal boss the effective
 *     factor is divided by the boss's CURRENT outgoing scale,
 *     read reflectively from ExcelBossTrialAPI.outgoingScaleFor
 *     (BossTrial 0.3.7's contract; 1.0 when no encounter is
 *     open). The division runs only where that number is the
 *     scaler that touched the event — the boss itself as
 *     damager (the pressure handler's domain). The 0.3.7 getter
 *     reports the pressure axis only, NOT the dragon chapter's
 *     phase-2 factor, so the dragon's part / fireball / breath
 *     shapes are admitted at the flat factor and never divided
 *     by it (a bounded x1.5 phase-2 residual, named in
 *     core/BossDivision); Wither skulls carry no BossTrial
 *     scaler on any path and are never divided either. Any seam
 *     failure returns 1.0 and the flat factor applies — exactly
 *     the pre-0.1.3 behavior (modularity law: TW works
 *     standalone). 0.1.3 also admits three previously uncovered
 *     boss paths into the shield: Wither SKULL EXPLOSIONS (the
 *     explosion arm gains the projectile-shooter test, mirroring
 *     the PROJECTILE arm) and, for seal-boss damagers ONLY, the
 *     Warden's SONIC_BOOM and the dragon's DRAGON_BREATH
 *     (attributed through the breath cloud's source) and dragon
 *     body-part contact (attributed through the part's parent).
 *     The Wither effect ticks stay uncovered: they carry no
 *     damager entity and are unattributable by construction.
 *     Config toggle: compensate.bosstrial (default true). See
 *     core/BossDivision and core/ShieldRule.
 *     0.1.4 SUPERSEDES THE ADMISSION SCOPE ABOVE (Mike's direct,
 *     Nov 20, 2026 — decision D158): "Just cover everything."
 *     Admission is now the CAUSE ALONE: every cause scales except
 *     the environmental family (fall, suffocation, drowning,
 *     starvation, fire / fire-tick / lava, contact, hot floor,
 *     freeze, cramming, void, fly-into-wall, and the world/block
 *     tail), from ANY damager kind — the hostile-mob test is gone
 *     entirely. What forced it: EliteMobs' Primis rabbit bosses
 *     are Animals, never Enemies, and hit a protected player
 *     completely unshielded under the old gate (live-verified
 *     Nov 20, 2026). MAGIC, POISON, WITHER, THORNS, BLOCK_EXPLOSION,
 *     LIGHTNING, FALLING_BLOCK and non-boss SONIC_BOOM /
 *     DRAGON_BREATH are covered now; unattributed events (poison /
 *     wither ticks) are reached by a second handler at the flat
 *     factor. The three compensation seams above are NOT admission
 *     and are unchanged: they still divide the factor for the
 *     damager shapes that arrive pre-scaled, so the take stays
 *     factor x UNSCALED. See core/ShieldRule for the rule and the
 *     exclusion set.
 *  2. DOOR HOLD — a mob breaking a door to get at a listed player
 *     is stopped (EntityBreakDoorEvent cancelled when the mob's
 *     target is protected). Every other break proceeds: veterans
 *     keep vanilla Hard's door drama.
 *  2b. DOOR TIERS — the better the door, the longer it buys you
 *     (Mike's ladder): wood = vanilla pace, copper = ~45s, iron =
 *     the 60s siege. Copper rides the same bespoke siege machinery
 *     as iron at a shorter threshold: vanilla NEVER completes a
 *     copper break on its own (the completion is suppressed in
 *     the door handler), so a copper door falls only to an
 *     accumulated ~45s of at-the-door hunting, cracks and banging
 *     included. (An earlier draft stretched vanilla instead —
 *     holding each completed break a counted number of times —
 *     but the rig proved a cancelled zombie does not reliably
 *     re-attempt, so the deterministic siege won; see BUILD.md.)
 *     Tiers are a property of the door, not the mob or its
 *     target — but the door hold above outranks them absolutely.
 *  3. IRON SIEGE — vanilla zombies never touch iron doors, so this
 *     is bespoke: a zombie-family mob hunting an UNPROTECTED player
 *     and path-blocked by an iron door besieges it (crack stages +
 *     banging as warning); at the threshold the door is destroyed
 *     with no drop. Sieges never start or continue against a
 *     protected target.
 *
 * The protected list lives in config.yml (UUID -> factor + name) so
 * it survives restarts; /trainingwheels edits persist immediately.
 */
public final class ExcelTrainingWheels extends JavaPlugin implements Listener {

    private boolean enabledMaster;
    private boolean debug;
    private double defaultFactor;
    // Seal compensation (0.1.1): config table + cached GuildGate state.
    private CompensationTable compTable = CompensationTable.of(CompensationTable.DEFAULT_DEALT);
    private boolean compEnabled;
    private int assumeSeal;
    private java.util.Set<String> compExcludedWorlds = java.util.Set.of();
    private volatile int cachedSeals;
    private volatile boolean sealCountKnown;
    private boolean sealStateLoggedOnce;
    // EliteMobs gateway seam (reflective; resolved lazily, guarded).
    private Method eliteCheckMethod;
    private boolean eliteSeamDead;
    private boolean eliteSeamLogged;
    // ExcelRaidBuff compensation seam (0.1.2; reflective; resolved
    // at enable for the boot-verify line, guarded on every read).
    private Method raidDivisorMethod;
    private boolean raidSeamDead;
    private boolean raidSeamLogged;
    // ExcelBossTrial compensation seam (0.1.3; reflective; resolved
    // at enable for the boot-verify line, guarded on every read).
    private boolean bossCompEnabled;
    private Method bossScaleMethod;
    private boolean bossSeamDead;
    private boolean bossSeamLogged;
    private int siegeThresholdSeconds;
    private int siegeGraceSeconds;
    private int siegeMaxConcurrent;
    private int cadenceTicks;
    private ProtectedRegistry registry = new ProtectedRegistry();
    private SiegeBook siegeBook;
    private int copperTargetSeconds;
    private SiegeBook copperSiegeBook;
    private long tickCounter = 0L;
    private final Map<String, Location> siegeDoors = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        readSettings();
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::siegeTick, cadenceTicks, cadenceTicks);
        getLogger().info("ExcelTrainingWheels enabled: shield " + (enabledMaster ? "ON" : "OFF (config)")
                + " (" + registry.size() + " protected), door hold ON, iron siege ON (threshold "
                + siegeThresholdSeconds + "s, cap " + siegeMaxConcurrent + "), door tiers "
                + (copperTargetSeconds > 0 ? "ON (copper " + copperTargetSeconds + "s)" : "OFF") + ".");
        logCompensationState();
        logRaidCompensationState();
        logBossCompensationState();
        // Slow seal-count refresh (join events refresh it too); the
        // cached value is all the damage handler ever reads.
        Bukkit.getScheduler().runTaskTimer(this, this::refreshSealCount, 600L, 600L);
    }

    // ---------- settings / registry ----------

    private void readSettings() {
        enabledMaster = getConfig().getBoolean("enabled", true);
        debug = getConfig().getBoolean("debug", false);
        bossCompEnabled = getConfig().getBoolean("compensate.bosstrial", true);
        defaultFactor = getConfig().getDouble("shield.default-factor", 0.5);
        if (!ProtectedRegistry.validFactor(defaultFactor)) {
            getLogger().warning("shield.default-factor " + defaultFactor + " is out of [0,1] - using 0.5");
            defaultFactor = 0.5;
        }
        siegeThresholdSeconds = Math.max(1, getConfig().getInt("siege.threshold-seconds", 60));
        siegeGraceSeconds = Math.max(0, getConfig().getInt("siege.grace-seconds", 3));
        siegeMaxConcurrent = Math.max(1, getConfig().getInt("siege.max-concurrent", 8));
        cadenceTicks = Math.max(1, getConfig().getInt("siege.cadence-ticks", 10));
        long steps = Math.max(1L, Math.round(siegeThresholdSeconds * 20.0 / cadenceTicks));
        siegeBook = new SiegeBook(siegeMaxConcurrent, steps, siegeGraceSeconds * 20L);
        copperTargetSeconds = Math.max(0, getConfig().getInt("doors.copper-target-seconds", 45));
        long copperSteps = Math.max(1L, Math.round(copperTargetSeconds * 20.0 / cadenceTicks));
        copperSiegeBook = new SiegeBook(siegeMaxConcurrent, copperSteps, siegeGraceSeconds * 20L);
        siegeDoors.clear();
        tickCounter = 0L;

        Map<String, String[]> raw = new LinkedHashMap<>();
        ConfigurationSection section = getConfig().getConfigurationSection("protected.players");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                Object factor = section.get(key + ".factor");
                Object name = section.get(key + ".name");
                raw.put(key, new String[]{
                        factor == null ? null : String.valueOf(factor),
                        name == null ? null : String.valueOf(name)});
            }
        }
        ProtectedRegistry.ParseResult parsed = ProtectedRegistry.fromRaw(raw);
        registry = parsed.registry();
        for (String error : parsed.errors()) getLogger().warning(error);

        // Seal compensation (0.1.1): table + fallback, then a fresh
        // seal read so a reload picks up a seal that just fell.
        compEnabled = getConfig().getBoolean("shield.compensation.enabled", true);
        Map<String, String> rawTable = new HashMap<>();
        ConfigurationSection tableSection = getConfig().getConfigurationSection("shield.compensation.dealt-multipliers");
        if (tableSection != null) {
            for (String key : tableSection.getKeys(false)) {
                Object value = tableSection.get(key);
                rawTable.put(key, value == null ? null : String.valueOf(value));
            }
        }
        CompensationTable.ParseResult parsedTable =
                CompensationTable.fromRaw(rawTable, CompensationTable.DEFAULT_DEALT);
        compTable = parsedTable.table();
        for (String error : parsedTable.errors()) getLogger().warning(error);
        int rawAssume = getConfig().getInt("shield.compensation.assume-seal", 0);
        assumeSeal = Math.max(0, Math.min(rawAssume, compTable.size() - 1));
        if (assumeSeal != rawAssume) {
            getLogger().warning("shield.compensation.assume-seal " + rawAssume
                    + " is outside the table (0.." + (compTable.size() - 1) + ") - using " + assumeSeal);
        }
        // Worlds where the flat factor governs (content there is
        // not ladder-scaled — the future EM guild world; see config).
        compExcludedWorlds = new java.util.HashSet<>(
                getConfig().getStringList("shield.compensation.excluded-worlds"));
        refreshSealCount();
    }

    // ---------- seal state (GuildGate reflective read, cached) ----------

    /**
     * Refresh the cached seal count from ExcelGuildGate's public API
     * (the same reflective read ExcelBedrockMenu uses). On any
     * failure the cache falls back to the config's assume-seal and
     * the transition is logged — the shield never silently runs on
     * a guessed-weaker state.
     */
    private void refreshSealCount() {
        Integer read = readSealsFromGuildGate();
        if (read != null) {
            int seals = Math.max(0, Math.min(read, compTable.size() - 1));
            if (!sealCountKnown && sealStateLoggedOnce) {
                getLogger().info("shield compensation: GuildGate seal count reachable again (seal "
                        + seals + ")");
            }
            cachedSeals = seals;
            sealCountKnown = true;
        } else {
            if (sealCountKnown || !sealStateLoggedOnce) {
                getLogger().warning("shield compensation: GuildGate seal count unavailable - using assume-seal "
                        + assumeSeal + " (dealt x" + String.format("%.2f", compTable.dealtMultiplier(assumeSeal))
                        + ", elite factor " + String.format("%.4f", compTable.eliteFactor(defaultFactor, assumeSeal))
                        + " for base factor " + String.format("%.2f", defaultFactor) + ")");
            }
            cachedSeals = assumeSeal;
            sealCountKnown = false;
        }
        sealStateLoggedOnce = true;
    }

    /** GuildGateAPI.sealsBrokenCount() via the plugin's own classloader; null on any failure. */
    private Integer readSealsFromGuildGate() {
        try {
            Plugin guildGate = Bukkit.getPluginManager().getPlugin("ExcelGuildGate");
            if (guildGate != null && guildGate.isEnabled()) {
                Class<?> apiClass = Class.forName("com.winkreyes.guildgate.api.GuildGateAPI",
                        true, guildGate.getClass().getClassLoader());
                Object count = apiClass.getMethod("sealsBrokenCount").invoke(null);
                return count instanceof Number number ? number.intValue() : null;
            }
        } catch (Throwable t) {
            return null;
        }
        // Fold wave 5 companion (guild-gate fold): no standalone
        // ExcelGuildGate plugin exists - GuildGate is now the
        // guild-gate module inside ExcelEMFixes. Read the same API
        // class through ExcelEMFixes' classloader, but only while
        // the module is actually bound (sealsTotalCount() > 0
        // proves its state is loaded), so a disabled guild-gate
        // module still reads as unavailable (assume-seal fallback).
        // Route used: reflective GuildGateAPI via ExcelEMFixes.
        try {
            Plugin emf = Bukkit.getPluginManager().getPlugin("ExcelEMFixes");
            if (emf == null || !emf.isEnabled()) return null;
            Class<?> apiClass = Class.forName("com.winkreyes.guildgate.api.GuildGateAPI",
                    true, emf.getClass().getClassLoader());
            Object total = apiClass.getMethod("sealsTotalCount").invoke(null);
            if (!(total instanceof Number totalNum) || totalNum.intValue() <= 0) return null;
            Object count = apiClass.getMethod("sealsBrokenCount").invoke(null);
            return count instanceof Number number ? number.intValue() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** The compensation state in force, for the enable log (packet verifies this line). */
    private void logCompensationState() {
        if (!compEnabled) {
            getLogger().info("shield compensation: OFF (config) - flat base factor against all damagers.");
            return;
        }
        getLogger().info("shield compensation: seal " + cachedSeals + ", elite factor "
                + String.format("%.4f", compTable.eliteFactor(defaultFactor, cachedSeals))
                + " (dealt x" + String.format("%.2f", compTable.dealtMultiplier(cachedSeals))
                + ", base factor " + String.format("%.2f", defaultFactor) + ", source: "
                + (sealCountKnown ? "GuildGate" : "assume-seal fallback") + ")");
    }

    @EventHandler
    public void onJoinRefreshSeals(PlayerJoinEvent event) {
        refreshSealCount();
    }

    // ---------- EliteMobs gateway seam (elite detection) ----------

    /**
     * True when EliteMobs itself tags this entity as an elite
     * (PersistentTagger.isEliteEntity, resolved reflectively
     * against the EliteMobs classloader and cached). ANY failure —
     * plugin absent, class moved, invoke error — is treated as
     * NON-elite (the flat base factor then applies, exactly the
     * 0.1.0 behavior) and logged once; the seam never throws into
     * the damage handler.
     */
    private boolean isElite(Entity entity) {
        if (entity == null || eliteSeamDead) return false;
        try {
            Method method = eliteCheckMethod;
            if (method == null) {
                Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
                if (em == null || !em.isEnabled()) {
                    markEliteSeamDead("EliteMobs plugin not present");
                    return false;
                }
                Class<?> tagger = Class.forName("com.magmaguy.elitemobs.tagger.PersistentTagger",
                        true, em.getClass().getClassLoader());
                method = tagger.getMethod("isEliteEntity", Entity.class);
                eliteCheckMethod = method;
            }
            return Boolean.TRUE.equals(method.invoke(null, entity));
        } catch (Throwable t) {
            markEliteSeamDead("EliteMobs elite check failed: " + t);
            return false;
        }
    }

    private void markEliteSeamDead(String reason) {
        eliteSeamDead = true;
        if (!eliteSeamLogged) {
            eliteSeamLogged = true;
            getLogger().warning("shield compensation: elite detection unavailable (" + reason
                    + ") - elite damagers will be treated as non-elite (flat base factor)");
        }
    }

    // ---------- ExcelRaidBuff compensation seam (raid divisor) ----------

    /**
     * The raid-buff damage factor stored on this damager
     * (ExcelRaidBuffAPI.damageMultiplierOf, resolved reflectively
     * against the ExcelRaidBuff classloader and cached — the same
     * seam shape as the EliteMobs elite check above). ANY failure —
     * plugin absent, class moved, invoke error — returns 1.0 and
     * is logged once; the seam never throws into the damage
     * handler. 1.0 is the CORRECT divisor in every state where
     * the read can fail, because there nothing is buffed: the
     * plugin's absence means no raider carries a buff. The read
     * is also 1.0 for unbuffed damagers and for elites (never
     * raid-buffed), so their shield math is numerically today's.
     */
    private double raidDamageDivisor(Entity entity) {
        if (entity == null || raidSeamDead) return 1.0;
        try {
            Method method = raidDivisorMethod;
            if (method == null) {
                Plugin rb = Bukkit.getPluginManager().getPlugin("ExcelRaidBuff");
                if (rb == null || !rb.isEnabled()) {
                    markRaidSeamDead("ExcelRaidBuff plugin not present");
                    return 1.0;
                }
                Class<?> api = Class.forName("com.winkreyes.excelraidbuff.api.ExcelRaidBuffAPI",
                        true, rb.getClass().getClassLoader());
                method = api.getMethod("damageMultiplierOf", Entity.class);
                raidDivisorMethod = method;
            }
            Object value = method.invoke(null, entity);
            return value instanceof Number number ? RaidDivision.sanitize(number.doubleValue()) : 1.0;
        } catch (Throwable t) {
            markRaidSeamDead("ExcelRaidBuff damage read failed: " + t);
            return 1.0;
        }
    }

    private void markRaidSeamDead(String reason) {
        raidSeamDead = true;
        if (!raidSeamLogged) {
            raidSeamLogged = true;
            getLogger().warning("shield raid compensation: divisor read unavailable (" + reason
                    + ") - buffed-raider melee will NOT be divided (divisor 1.0)");
        }
    }

    /**
     * The raid seam state, for the enable log (the pair install's
     * boot-verify reads this line): BOUND when ExcelRaidBuff is
     * present and its API resolves NOW, UNBOUND when the plugin
     * is absent — the healthy standalone state, divisor 1.0 with
     * nothing buffed. A present-but-unresolvable API is routed
     * through markRaidSeamDead instead: its warning stands in for
     * this line, and the verify fails on the missing BOUND.
     */
    private void logRaidCompensationState() {
        Plugin rb = Bukkit.getPluginManager().getPlugin("ExcelRaidBuff");
        if (rb == null || !rb.isEnabled()) {
            getLogger().info("raid compensation: ExcelRaidBuff seam UNBOUND (plugin not present)"
                    + " - raid divisor 1.0; nothing is buffed, so the flat shield is exact.");
            return;
        }
        try {
            Class<?> api = Class.forName("com.winkreyes.excelraidbuff.api.ExcelRaidBuffAPI",
                    true, rb.getClass().getClassLoader());
            raidDivisorMethod = api.getMethod("damageMultiplierOf", Entity.class);
            getLogger().info("raid compensation: ExcelRaidBuff seam BOUND - buffed-raider melee"
                    + " is divided by the stored buff factor (the quarter holds at every omen level).");
        } catch (Throwable t) {
            markRaidSeamDead("ExcelRaidBuff API not resolvable at enable: " + t);
        }
    }

    // ---------- ExcelBossTrial compensation seam (boss scale) ----------

    /**
     * Seal-boss attribution, mirroring ExcelBossTrial's own
     * Attribution.kindOf: an entity IS a seal boss when it is a
     * Wither, ElderGuardian, Warden or EnderDragon. Type-only —
     * whether an encounter is open (and so whether any scale
     * above 1.0 applies) is the API read's business, not this
     * test's.
     */
    private static boolean isSealBoss(Entity entity) {
        return entity instanceof Wither || entity instanceof ElderGuardian
                || entity instanceof Warden || entity instanceof EnderDragon;
    }

    /**
     * Maps an admitted event to the BossDivision shape the glue
     * owes the division decision. {@code damager} is the event's
     * direct damager; {@code source} is the responsible entity the
     * glue resolved (the damager itself, a projectile's shooter,
     * a breath cloud's source, or a dragon part's parent).
     * Mirrors BossTrial's own scaler classification (its pressure
     * handler's LivingEntity-damager domain + DragonChapter's
     * CONTACT / FIREBALL / BREATH): skull-shaped events are
     * WITHER_PROJECTILE and never divide, because no BossTrial
     * scaler touches them on any path.
     */
    private static BossDivision.Shape bossShape(Entity damager, Entity source) {
        if (!isSealBoss(source)) return BossDivision.Shape.NON_BOSS;
        if (damager == source) return BossDivision.Shape.DIRECT_BOSS;
        if (damager instanceof ComplexEntityPart) return BossDivision.Shape.DRAGON_PART;
        if (damager instanceof Projectile) {
            return source instanceof EnderDragon
                    ? BossDivision.Shape.DRAGON_PROJECTILE
                    : BossDivision.Shape.WITHER_PROJECTILE;
        }
        if (damager instanceof AreaEffectCloud) return BossDivision.Shape.DRAGON_BREATH;
        return BossDivision.Shape.NON_BOSS;
    }

    /**
     * The boss's current outgoing scale (ExcelBossTrialAPI.
     * outgoingScaleFor, BossTrial 0.3.7's contract, resolved
     * reflectively against the ExcelBossTrial classloader and
     * cached — the same seam shape as the raid divisor above;
     * the existing BossTrialAPI class is tried as a fallback in
     * case the getter lands there). 1.0 when no encounter is
     * open for the damager. ANY failure — plugin absent, class
     * moved, invoke error — returns 1.0 and is logged once; the
     * seam never throws into the damage handler. 1.0 is the
     * CORRECT divisor in every state where the read can fail:
     * an absent or older BossTrial applies no pressure scale
     * this seam compensates (0.3.7's pulse-side seam is its own
     * half of that contract), so the flat factor is exact —
     * precisely the pre-0.1.3 behavior.
     */
    private double bossOutgoingScale(LivingEntity boss) {
        if (boss == null || bossSeamDead) return 1.0;
        try {
            Method method = bossScaleMethod;
            if (method == null) {
                Plugin bt = Bukkit.getPluginManager().getPlugin("ExcelBossTrial");
                if (bt == null || !bt.isEnabled()) {
                    markBossSeamDead("ExcelBossTrial plugin not present");
                    return 1.0;
                }
                method = resolveBossScaleMethod(bt);
                if (method == null) {
                    markBossSeamDead("ExcelBossTrial outgoing-scale API not resolvable");
                    return 1.0;
                }
                bossScaleMethod = method;
            }
            Object value = method.invoke(null, boss);
            return value instanceof Number number ? BossDivision.sanitize(number.doubleValue()) : 1.0;
        } catch (Throwable t) {
            markBossSeamDead("ExcelBossTrial scale read failed: " + t);
            return 1.0;
        }
    }

    /** outgoingScaleFor(LivingEntity) on the 0.3.7 API class, else on the existing API class; null if neither carries it. */
    private static Method resolveBossScaleMethod(Plugin bossTrial) {
        ClassLoader loader = bossTrial.getClass().getClassLoader();
        for (String className : new String[]{
                "com.winkreyes.excelbosstrial.api.ExcelBossTrialAPI",
                "com.winkreyes.excelbosstrial.api.BossTrialAPI"}) {
            try {
                Class<?> api = Class.forName(className, true, loader);
                return api.getMethod("outgoingScaleFor", LivingEntity.class);
            } catch (Throwable ignored) {
                // try the next candidate class
            }
        }
        return null;
    }

    private void markBossSeamDead(String reason) {
        bossSeamDead = true;
        if (!bossSeamLogged) {
            bossSeamLogged = true;
            getLogger().warning("shield boss compensation: scale read unavailable (" + reason
                    + ") - seal-boss takes stay PROPORTIONAL (flat factor, no division)");
        }
    }

    /**
     * The boss seam state, for the enable log (the emergency
     * window's boot-verify reads this line): BOUND when
     * ExcelBossTrial is present and its outgoing-scale API
     * resolves NOW, UNBOUND when the plugin is absent — the
     * healthy standalone state, divisor 1.0 with nothing scaled.
     * A present-but-unresolvable API is routed through
     * markBossSeamDead instead: its warning stands in for this
     * line, and the verify fails on the missing BOUND.
     */
    private void logBossCompensationState() {
        if (!bossCompEnabled) {
            getLogger().info("boss compensation: OFF (config) - flat factor against seal bosses"
                    + " (proportional takes, the pre-0.1.3 behavior).");
            return;
        }
        Plugin bt = Bukkit.getPluginManager().getPlugin("ExcelBossTrial");
        if (bt == null || !bt.isEnabled()) {
            getLogger().info("boss compensation: ExcelBossTrial seam UNBOUND (plugin not present)"
                    + " - boss divisor 1.0; nothing is pressure-scaled, so the flat shield is exact.");
            return;
        }
        try {
            Method method = resolveBossScaleMethod(bt);
            if (method == null) {
                markBossSeamDead("ExcelBossTrial API not resolvable at enable");
                return;
            }
            bossScaleMethod = method;
            getLogger().info("boss compensation: ExcelBossTrial seam BOUND - seal-boss takes are"
                    + " divided by the boss's current outgoing scale (the quarter holds at every ramp point).");
        } catch (Throwable t) {
            markBossSeamDead("ExcelBossTrial API not resolvable at enable: " + t);
        }
    }

    private void persistRegistry() {
        getConfig().set("protected.players", null);
        for (Map.Entry<String, String[]> e : registry.toRaw().entrySet()) {
            getConfig().set("protected.players." + e.getKey() + ".factor",
                    Double.parseDouble(e.getValue()[0]));
            if (e.getValue()[1] != null) {
                getConfig().set("protected.players." + e.getKey() + ".name", e.getValue()[1]);
            }
        }
        saveConfig();
    }

    // ---------- 1. kid shield ----------

    /**
     * Exhaustive Bukkit -> ShieldRule cause mapping (0.1.4): every
     * DamageCause in the API has a named arm, so admission never
     * depends on a default. OTHER is only for a cause a future API
     * adds faster than this map learns it.
     */
    private static ShieldRule.Cause mapCause(EntityDamageEvent event) {
        return switch (event.getCause()) {
            case ENTITY_ATTACK -> ShieldRule.Cause.ENTITY_ATTACK;
            case ENTITY_SWEEP_ATTACK -> ShieldRule.Cause.ENTITY_SWEEP_ATTACK;
            case PROJECTILE -> ShieldRule.Cause.PROJECTILE;
            case ENTITY_EXPLOSION -> ShieldRule.Cause.ENTITY_EXPLOSION;
            case BLOCK_EXPLOSION -> ShieldRule.Cause.BLOCK_EXPLOSION;
            case SONIC_BOOM -> ShieldRule.Cause.SONIC_BOOM;
            case DRAGON_BREATH -> ShieldRule.Cause.DRAGON_BREATH;
            case MAGIC -> ShieldRule.Cause.MAGIC;
            case POISON -> ShieldRule.Cause.POISON;
            case WITHER -> ShieldRule.Cause.WITHER;
            case THORNS -> ShieldRule.Cause.THORNS;
            case LIGHTNING -> ShieldRule.Cause.LIGHTNING;
            case FALLING_BLOCK -> ShieldRule.Cause.FALLING_BLOCK;
            case CUSTOM -> ShieldRule.Cause.CUSTOM;
            case KILL -> ShieldRule.Cause.KILL;
            case SUICIDE -> ShieldRule.Cause.SUICIDE;
            case FALL -> ShieldRule.Cause.FALL;
            case SUFFOCATION -> ShieldRule.Cause.SUFFOCATION;
            case DROWNING -> ShieldRule.Cause.DROWNING;
            case STARVATION -> ShieldRule.Cause.STARVATION;
            case FIRE -> ShieldRule.Cause.FIRE;
            case FIRE_TICK -> ShieldRule.Cause.FIRE_TICK;
            case LAVA -> ShieldRule.Cause.LAVA;
            case CONTACT -> ShieldRule.Cause.CONTACT;
            case HOT_FLOOR -> ShieldRule.Cause.HOT_FLOOR;
            case FREEZE -> ShieldRule.Cause.FREEZE;
            case CRAMMING -> ShieldRule.Cause.CRAMMING;
            case VOID -> ShieldRule.Cause.VOID;
            case FLY_INTO_WALL -> ShieldRule.Cause.FLY_INTO_WALL;
            case WORLD_BORDER -> ShieldRule.Cause.WORLD_BORDER;
            case CAMPFIRE -> ShieldRule.Cause.CAMPFIRE;
            case DRYOUT -> ShieldRule.Cause.DRYOUT;
            case MELTING -> ShieldRule.Cause.MELTING;
            default -> ShieldRule.Cause.OTHER;
        };
    }

    /**
     * HIGH: scale damage taken by a listed player. Never cancels.
     * 0.1.4 (D158): admission is the CAUSE alone (ShieldRule) —
     * the hostile-mob gate is gone; any damager kind scales.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShieldDamage(EntityDamageByEntityEvent event) {
        if (!enabledMaster) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        OptionalDouble factor = registry.factor(victim.getUniqueId());
        if (factor.isEmpty()) return;
        if (event.getDamage() <= 0.0) return;
        ShieldRule.Cause cause = mapCause(event);
        if (!ShieldRule.shouldScale(cause)) return;
        Entity damager = event.getDamager();
        // The damage SOURCE for the compensation seams: the melee
        // attacker, a projectile's shooter (never the arrow), a
        // dragon part's parent, a breath cloud's source. Source
        // resolution no longer admits or excludes anything — it
        // only steers WHICH division applies below. 0.1.0
        // early-exited at factor >= 1.0 before this point; 0.1.1
        // exits on the EFFECTIVE factor below instead, so a listed
        // player at base 1.0 (graduated) still gets the elite
        // compensation — never more than the mob's normal damage.
        Entity source = damager;
        if (damager instanceof Projectile projectile) {
            if (projectile.getShooter() instanceof Entity shooter) source = shooter;
        }
        // 0.1.3 source resolution, mirroring BossTrial's own
        // Attribution.bossOf: a dragon body PART answers to its
        // parent dragon, and a breath CLOUD answers to its source
        // (the dragon that breathed it).
        if (damager instanceof ComplexEntityPart part && part.getParent() instanceof LivingEntity parent) {
            source = parent;
        }
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Entity cloudSource) {
            source = cloudSource;
        }
        boolean elite = compEnabled
                && !compExcludedWorlds.contains(victim.getWorld().getName())
                && isElite(source);
        double effective = compEnabled
                ? compTable.effectiveFactor(factor.getAsDouble(), elite, cachedSeals)
                : factor.getAsDouble();
        // RAID COMPENSATION (0.1.2): on melee causes only,
        // divide by the damager's stored raid-buff factor so
        // the composed take stays base x VANILLA damage at
        // every omen level. Elites read 1.0 (never buffed),
        // unbuffed damagers read 1.0, an unbound seam reads
        // 1.0 — the division is then a no-op by construction.
        // Projectiles and explosions never reach this line
        // with a melee cause, so they are never divided. Runs
        // BEFORE the >= 1.0 exit for the same reason the elite
        // division does: a graduated (base 1.0) player still
        // gets the compensation against a buffed raider.
        double raidDivisor = 1.0;
        if (RaidDivision.isMelee(cause)) {
            raidDivisor = raidDamageDivisor(source);
            effective = RaidDivision.dividedFactor(effective, cause, raidDivisor);
        }
        // BOSSTRIAL COMPENSATION (0.1.3): where the API's
        // pressure scale is the scaler that touched the
        // event (the boss itself as damager), divide by the
        // boss's CURRENT outgoing scale (chapter x ramp,
        // read through the seam) so the composed take stays
        // base x VANILLA at every ramp point. The shape gate
        // is BossDivision's: only DIRECT_BOSS divides —
        // skull-shaped events and the dragon's phase-2-axis
        // shapes never divide by the pressure number (it is
        // not their scaler; dividing would drop the player
        // BELOW the guaranteed quarter on unbuffed paths),
        // and non-boss sources never reach the read. Runs
        // before the >= 1.0 exit for the same reason the
        // other divisions do: a graduated (base 1.0) player
        // still gets the compensation against a ramped boss.
        // A dead or absent seam reads 1.0 — the division is
        // then a no-op by construction, exactly the
        // pre-0.1.3 proportional behavior.
        double bossDivisor = 1.0;
        BossDivision.Shape shape = bossShape(damager, source);
        if (bossCompEnabled && BossDivision.divides(shape)
                && source instanceof LivingEntity bossEntity) {
            bossDivisor = bossOutgoingScale(bossEntity);
            effective = BossDivision.dividedFactor(effective, bossDivisor);
        }
        if (effective >= 1.0) return;
        double before = event.getDamage();
        event.setDamage(ShieldRule.scaled(before, effective));
        if (debug) getLogger().info("SHIELD " + victim.getName() + ": " + event.getCause()
                + " from " + damager.getType() + " " + before + " -> " + event.getDamage()
                + " (factor " + effective + ", elite " + elite + ", raid x" + raidDivisor
                + ", boss x" + bossDivisor + " " + shape
                + ", seals " + cachedSeals + ")");
    }

    /**
     * HIGH: the unattributed half of the shield (0.1.4, D158) —
     * damage events with NO damager entity: poison and wither
     * ticks above all, which 0.1.0–0.1.3 never reached at all.
     * By-entity events are owned by onShieldDamage above and are
     * skipped here (they reach this handler too —
     * EntityDamageByEntityEvent extends EntityDamageEvent), so no
     * event is ever scaled twice. No damager means no compensation
     * seam can apply: the flat base factor governs, exactly Mike's
     * rule for non-entity damage. Never cancels.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShieldDamageUnattributed(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent) return;
        if (!enabledMaster) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        OptionalDouble factor = registry.factor(victim.getUniqueId());
        if (factor.isEmpty()) return;
        if (event.getDamage() <= 0.0) return;
        if (!ShieldRule.shouldScale(mapCause(event))) return;
        double effective = factor.getAsDouble();
        if (effective >= 1.0) return;
        double before = event.getDamage();
        event.setDamage(ShieldRule.scaled(before, effective));
        if (debug) getLogger().info("SHIELD " + victim.getName() + ": " + event.getCause()
                + " (no damager) " + before + " -> " + event.getDamage()
                + " (factor " + effective + ", seals " + cachedSeals + ")");
    }

    // ---------- 2. door hold ----------

    /**
     * HIGH (after GriefPrevention's default-priority handler). Two
     * decisions, in strict order — we only ever cancel here, never
     * un-cancel:
     *  1. DOOR HOLD (absolute precedence): the mob is hunting a
     *     protected player -> the break is cancelled outright and
     *     the tier book is never consulted; any door holds
     *     indefinitely for a protected target.
     *  2. COPPER TIER: the door is copper and the break is otherwise
     *     completing -> suppress it, always. Vanilla never fells a
     *     copper door; the copper siege in the ticker (same
     *     machinery as iron, ~45s threshold) is the only thing
     *     that does. Applies to any breaker and any target (a door
     *     is a door); an already-cancelled event is left alone.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onBreakDoor(EntityBreakDoorEvent event) {
        if (!enabledMaster) return;
        LivingEntity target = event.getEntity() instanceof Mob mob ? mob.getTarget() : null;
        boolean targetIsPlayer = target instanceof Player;
        boolean targetProtected = targetIsPlayer
                && registry.isProtected(((Player) target).getUniqueId());
        if (DoorHoldRule.shouldCancel(targetIsPlayer, targetProtected)) {
            event.setCancelled(true);
            if (debug) getLogger().info("DOOR HOLD: " + event.getEntity().getType() + " stopped at "
                    + event.getBlock().getLocation() + " (target " + target.getName() + " is protected)");
            return;
        }
        if (copperTargetSeconds <= 0 || event.isCancelled()) return;
        Block block = event.getBlock();
        if (!CopperDoors.isCopperDoor(block.getType().name())) return;
        event.setCancelled(true);
        if (debug) getLogger().info("DOOR TIER: vanilla copper completion suppressed at "
                + fmt(block.getLocation()) + " (breaker " + event.getEntity().getType()
                + ") — the copper siege owns this door");
    }

    /** The bottom half of a door block (a stable per-door identity). */
    private static Block bottomHalf(Block block) {
        if (block.getBlockData() instanceof Door doorData && doorData.getHalf() == Bisected.Half.TOP) {
            return block.getRelative(BlockFace.DOWN);
        }
        return block;
    }

    // ---------- 3. sieges: iron (60s) + the copper tier (45s) ----------

    private void siegeTick() {
        if (!enabledMaster || siegeBook == null) return;
        tickCounter += cadenceTicks;
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            // Iron: zombie family hunting an unprotected player.
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                if (zombie.isDead()) continue;
                if (!(zombie.getTarget() instanceof Player target)) continue;
                if (registry.isProtected(target.getUniqueId())) continue; // never vs a protected target
                Block door = findDoor(zombie, target, mat -> mat == Material.IRON_DOOR);
                if (door == null) continue;
                observeSiege(siegeBook, false, zombie, target, door, world);
            }
            // Copper tier: any mob hunting an unprotected player or a
            // villager — tiers are a property of the door, not the mob.
            if (copperTargetSeconds > 0 && copperSiegeBook != null) {
                for (Mob mob : world.getEntitiesByClass(Mob.class)) {
                    if (mob.isDead()) continue;
                    LivingEntity target = mob.getTarget();
                    if (target == null) continue;
                    if (target instanceof Player p && registry.isProtected(p.getUniqueId())) continue;
                    if (!(target instanceof Player) && !(target instanceof Villager)) continue;
                    Block door = findDoor(mob, target, mat -> CopperDoors.isCopperDoor(mat.name()));
                    if (door == null) continue;
                    observeSiege(copperSiegeBook, true, mob, target, door, world);
                }
            }
        }
        sweepBook(siegeBook, "SIEGE");
        if (copperSiegeBook != null) sweepBook(copperSiegeBook, "COPPER SIEGE");
    }

    private void sweepBook(SiegeBook book, String kind) {
        for (String key : book.sweep(tickCounter)) {
            clearCracks(key);
            siegeDoors.remove(key);
            if (debug) getLogger().info(kind + " stale-reset: " + key);
        }
    }

    /** Feed one observation to a siege book and render its effects. */
    private void observeSiege(SiegeBook book, boolean copper, LivingEntity breaker,
                              LivingEntity target, Block door, org.bukkit.World world) {
        String key = doorKey(door);
        Location doorLoc = door.getLocation();
        int soundEverySteps = Math.max(1, 40 / cadenceTicks); // ~every 2 s of siege
        String kind = copper ? "COPPER SIEGE" : "SIEGE";
        String doorWord = copper ? "copper door" : "iron door";
        SiegeBook.Event ev = book.observe(key, breaker.getUniqueId(),
                target.getUniqueId(), false, tickCounter);
        switch (ev) {
            case STARTED -> {
                siegeDoors.put(key, doorLoc);
                renderCracks(key, book);
                getLogger().info(kind + " started: " + breaker.getType() + " besieging " + doorWord
                        + " at " + fmt(doorLoc) + " (target " + targetName(target) + ")");
            }
            case PROGRESS -> {
                renderCracks(key, book);
                if (book.steps(key) % soundEverySteps == 0) {
                    world.playSound(doorLoc.clone().add(0.5, 1.0, 0.5),
                            Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 1.0f, copper ? 1.15f : 0.95f);
                }
            }
            case COMPLETED -> {
                clearCracks(key);
                siegeDoors.remove(key);
                breakDoor(door, door.getType());
                world.playSound(doorLoc.clone().add(0.5, 1.0, 0.5),
                        Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 1.0f, copper ? 0.75f : 0.55f);
                getLogger().info(kind + " complete: " + doorWord + " at " + fmt(doorLoc)
                        + " destroyed (target " + targetName(target) + ", no drop)");
            }
            case RESET -> {
                clearCracks(key);
                siegeDoors.remove(key);
                if (debug) getLogger().info(kind + " reset at " + fmt(doorLoc));
            }
            case IGNORED -> { /* busy door / cap reached */ }
        }
    }

    private static String targetName(LivingEntity target) {
        return target instanceof Player p ? p.getName() : target.getType().name();
    }

    private static String fmt(Location loc) {
        return loc.getWorld().getName() + " " + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    private static String doorKey(Block bottomHalf) {
        Location l = bottomHalf.getLocation();
        return l.getWorld().getName() + ";" + l.getBlockX() + ";" + l.getBlockY() + ";" + l.getBlockZ();
    }

    private static int crackId(String key) {
        return 1_500_000 + (key.hashCode() & 0x3FFFF) * 2;
    }

    /** Find the door of the given family this mob is path-blocked by, or null. Returns the BOTTOM half. */
    private Block findDoor(LivingEntity mob, LivingEntity target, java.util.function.Predicate<Material> family) {
        Location z = mob.getLocation();
        Location t = target.getLocation();
        Block best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    Block b = z.getWorld().getBlockAt(z.getBlockX() + dx, z.getBlockY() + dy, z.getBlockZ() + dz);
                    if (!family.test(b.getType())) continue;
                    Location center = b.getLocation().add(0.5, 0.0, 0.5);
                    double dist = center.distance(z);
                    if (dist > 2.2) continue;
                    // Door must lie roughly between zombie and target,
                    // with the target just beyond it.
                    double dot = (center.getX() - z.getX()) * (t.getX() - z.getX())
                            + (center.getZ() - z.getZ()) * (t.getZ() - z.getZ());
                    if (dot <= 0.0) continue;
                    if (center.distance(t) > 10.0) continue;
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = b;
                    }
                }
            }
        }
        if (best == null) return null;
        return bottomHalf(best);
    }

    private void renderCracks(String key, SiegeBook book) {
        Location bottom = siegeDoors.get(key);
        if (bottom == null) return;
        float progress = (float) book.progress(key);
        Location top = bottom.clone().add(0, 1, 0);
        for (Player p : bottom.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(bottom) > 24.0 * 24.0) continue;
            p.sendBlockDamage(bottom, progress, crackId(key));
            p.sendBlockDamage(top, progress, crackId(key) + 1);
        }
    }

    private void clearCracks(String key) {
        Location bottom = siegeDoors.get(key);
        if (bottom == null) return;
        Location top = bottom.clone().add(0, 1, 0);
        for (Player p : bottom.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(bottom) > 32.0 * 32.0) continue;
            p.sendBlockDamage(bottom, 0.0f, crackId(key));
            p.sendBlockDamage(top, 0.0f, crackId(key) + 1);
        }
    }

    /** Remove both halves with no drop (setType drops nothing; physics off so no pop-off). */
    private void breakDoor(Block bottomHalf, Material material) {
        Block top = bottomHalf.getRelative(BlockFace.UP);
        if (top.getType() == material) top.setType(Material.AIR, false);
        bottomHalf.setType(Material.AIR, false);
    }

    // ---------- /trainingwheels ----------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("trainingwheels")) return false;
        if (args.length == 0) {
            sender.sendMessage("Usage: /trainingwheels list | add <player> [factor] | remove <player> | setfactor <player> <factor> | reload");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "list" -> {
                Map<UUID, ProtectedRegistry.Entry> snap = registry.snapshot();
                if (snap.isEmpty()) {
                    sender.sendMessage("Protected players: none");
                    return true;
                }
                StringBuilder out = new StringBuilder("Protected players (" + snap.size() + "):");
                for (Map.Entry<UUID, ProtectedRegistry.Entry> e : snap.entrySet()) {
                    String name = e.getValue().name();
                    if (name == null) {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(e.getKey());
                        name = op.getName();
                    }
                    out.append("\n  ").append(name == null ? "?" : name)
                            .append(" ").append(e.getKey())
                            .append(" factor ").append(String.format("%.2f", e.getValue().factor()));
                }
                sender.sendMessage(out.toString());
                return true;
            }
            case "add" -> {
                if (args.length < 2) { sender.sendMessage("Usage: /trainingwheels add <player> [factor]"); return true; }
                double factor = defaultFactor;
                if (args.length >= 3) {
                    Double parsed = parseFactor(args[2]);
                    if (parsed == null) { sender.sendMessage("Factor must be a number in [0, 1]: " + args[2]); return true; }
                    factor = parsed;
                }
                UUID id = resolvePlayer(args[1]);
                if (id == null) { sender.sendMessage("Player not found (online, cached, listed, or a UUID): " + args[1]); return true; }
                String name = displayName(id);
                registry.put(id, factor, name);
                persistRegistry();
                sender.sendMessage("Protected: " + (name == null ? id.toString() : name)
                        + " (" + id + ") at factor " + String.format("%.2f", factor));
                return true;
            }
            case "remove" -> {
                if (args.length < 2) { sender.sendMessage("Usage: /trainingwheels remove <player>"); return true; }
                UUID id = resolvePlayer(args[1]);
                if (id == null || !registry.remove(id)) {
                    sender.sendMessage("Not on the protected list: " + args[1]);
                    return true;
                }
                persistRegistry();
                sender.sendMessage("Removed from the protected list: " + args[1] + " (" + id + ")");
                return true;
            }
            case "setfactor" -> {
                if (args.length < 3) { sender.sendMessage("Usage: /trainingwheels setfactor <player> <factor>"); return true; }
                Double parsed = parseFactor(args[2]);
                if (parsed == null) { sender.sendMessage("Factor must be a number in [0, 1]: " + args[2]); return true; }
                UUID id = resolvePlayer(args[1]);
                Optional<ProtectedRegistry.Entry> current = id == null ? Optional.empty() : registry.entry(id);
                if (current.isEmpty()) { sender.sendMessage("Not on the protected list: " + args[1]); return true; }
                registry.put(id, parsed, current.get().name());
                persistRegistry();
                sender.sendMessage("Factor for " + args[1] + " set to " + String.format("%.2f", parsed));
                return true;
            }
            case "reload" -> {
                reloadConfig();
                readSettings();
                sender.sendMessage("Training Wheels reloaded: " + registry.size()
                        + " protected, siege threshold " + siegeThresholdSeconds
                        + "s, copper tier " + copperTargetSeconds + "s, compensation seal " + cachedSeals
                        + " (elite factor " + String.format("%.4f", compTable.eliteFactor(defaultFactor, cachedSeals))
                        + ", source " + (sealCountKnown ? "GuildGate" : "assume-seal fallback") + ").");
                return true;
            }
            default -> {
                sender.sendMessage("Usage: /trainingwheels list | add <player> [factor] | remove <player> | setfactor <player> <factor> | reload");
                return true;
            }
        }
    }

    private static Double parseFactor(String text) {
        try {
            double f = Double.parseDouble(text);
            return ProtectedRegistry.validFactor(f) ? f : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** UUID literal -> online exact -> cached offline -> a listed name. */
    private UUID resolvePlayer(String arg) {
        try {
            return UUID.fromString(arg);
        } catch (Exception ignored) { /* not a UUID */ }
        Player online = Bukkit.getPlayerExact(arg);
        if (online != null) return online.getUniqueId();
        for (Map.Entry<UUID, ProtectedRegistry.Entry> e : registry.snapshot().entrySet()) {
            if (e.getValue().name() != null && e.getValue().name().equalsIgnoreCase(arg)) return e.getKey();
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(arg);
        if (cached != null) return cached.getUniqueId();
        return null;
    }

    private String displayName(UUID id) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) return online.getName();
        Optional<ProtectedRegistry.Entry> e = registry.entry(id);
        if (e.isPresent() && e.get().name() != null) return e.get().name();
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        return op.getName();
    }
}

// ExcelTrainingWheels — an Excel plugin by WinkReyesValley. (Excel signature — MikeExcel)
