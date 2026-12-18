package excelemfixes.fallreturn;

import com.magmaguy.elitemobs.api.EliteMobSpawnEvent;
import com.magmaguy.elitemobs.entitytracker.EntityTracker;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * All EliteMobs-touching code for the fall-return module. This
 * class is only loaded when EliteMobs is present (the module
 * checks first), so its EM imports never resolve against a
 * server without EliteMobs — the pack's standing bridge pattern
 * (see the leash module's EmLeashBridge, whose tracker-key and
 * anchor lessons this class reuses).
 *
 * The engine: a poll over EntityTracker.getEliteMobEntities()
 * feeds FallReturnPolicy one Input per elite; on a RETURN
 * verdict the body is teleported to its anchor. Nothing else
 * about the elite is touched — no heal, no damager clear, no
 * target change — so the fight continues exactly as it was,
 * from the top of the arena.
 *
 * THE ANCHOR: for a custom boss, CustomBossEntity's persistent
 * location — the point the pack placed it at, stable across
 * phases and respawns (a phase spawns where the previous phase
 * died, so EliteEntity.getSpawnLocation() would follow a
 * falling boss down and see no drop; the specimen's final phase
 * spawned seven blocks under its arena). For any other elite,
 * its spawn location. Recorded on EliteMobSpawnEvent and lazily
 * on first poll sight.
 *
 * State maps are keyed by the EntityTracker map key — EM's own
 * elite UUID, which for regional bosses is a persistent
 * identity that survives respawns and is NOT the living
 * entity's Bukkit UUID (the leash module's rig-found lesson).
 */
public final class EmFallReturnBridge implements Listener {

    /** Kinds that move through the air by design: never returned. */
    private static final Set<EntityType> FLYING_KINDS = EnumSet.of(
            EntityType.GHAST, EntityType.BLAZE, EntityType.PHANTOM,
            EntityType.BEE, EntityType.BAT, EntityType.ALLAY,
            EntityType.VEX, EntityType.ENDER_DRAGON, EntityType.WITHER);

    private static final DateTimeFormatter LOG_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FallReturnModule module;
    private final FallReturnModule.Settings settings;
    private final FallReturnPolicy.Settings policySettings;

    /** Placement anchors by tracker key. */
    private final Map<UUID, Location> anchors = new HashMap<>();
    /** Per-elite decision state by tracker key. */
    private final Map<UUID, FallReturnPolicy.Tracker> trackers = new HashMap<>();

    public EmFallReturnBridge(FallReturnModule module, FallReturnModule.Settings settings) {
        this.module = module;
        this.settings = settings;
        this.policySettings = settings.policy;
    }

    // ---- anchor + state bookkeeping ----

    /** The elite's placement anchor (see class docs), or null. */
    private Location anchorOf(EliteEntity elite) {
        try {
            if (elite instanceof CustomBossEntity) {
                Location persistent = ((CustomBossEntity) elite).getPersistentLocation();
                if (persistent != null && persistent.getWorld() != null) return persistent.clone();
            }
        } catch (Throwable t) {
            // Fall through to the spawn location.
        }
        try {
            Location spawn = elite.getSpawnLocation();
            if (spawn != null && spawn.getWorld() != null) return spawn.clone();
        } catch (Throwable t) {
            return null;
        }
        return null;
    }

    /** Records an elite's anchor the moment EM spawns it. */
    @EventHandler
    public void onEliteSpawn(EliteMobSpawnEvent event) {
        Location anchor = anchorOf(event.getEliteMobEntity());
        if (anchor != null) anchors.put(trackerKey(event.getEntity()), anchor);
    }

    /** Death ends the episode: no anchor, no tracker. */
    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        UUID id = trackerKey(event.getEntity());
        anchors.remove(id);
        trackers.remove(id);
    }

    /** Tracker key for a Bukkit entity (see class docs). */
    private UUID trackerKey(Entity entity) {
        Map<UUID, EliteEntity> tracked = EntityTracker.getEliteMobEntities();
        if (tracked == null) return entity.getUniqueId();
        if (tracked.containsKey(entity.getUniqueId())) return entity.getUniqueId();
        for (Map.Entry<UUID, EliteEntity> entry : tracked.entrySet()) {
            LivingEntity living = entry.getValue().getLivingEntity();
            if (living != null && living.getUniqueId().equals(entity.getUniqueId())) return entry.getKey();
        }
        return entity.getUniqueId();
    }

    // ---- the engine ----

    /** The poll. Runs on the main thread. */
    public void pollFallReturns() {
        Map<UUID, EliteEntity> tracked = EntityTracker.getEliteMobEntities();
        if (tracked == null) return;
        long now = System.currentTimeMillis();
        anchors.keySet().removeIf(id -> !tracked.containsKey(id));
        trackers.keySet().removeIf(id -> !tracked.containsKey(id));
        for (Map.Entry<UUID, EliteEntity> entry : tracked.entrySet()) {
            EliteEntity elite = entry.getValue();
            LivingEntity living = elite.getLivingEntity();
            if (living == null) continue;
            UUID id = entry.getKey();
            if (!living.isValid() || living.isDead()) {
                anchors.remove(id);
                trackers.remove(id);
                continue;
            }
            Location anchor = anchors.get(id);
            if (anchor == null) {
                anchor = anchorOf(elite);
                if (anchor == null) continue;
                anchors.put(id, anchor);
            }
            if (living.getWorld() != anchor.getWorld()) {
                // Dimension change ends the episode (the leash
                // precedent): distance across worlds is
                // meaningless and EM/vanilla drop the fight.
                anchors.remove(id);
                trackers.remove(id);
                continue;
            }
            FallReturnPolicy.Tracker tracker =
                    trackers.computeIfAbsent(id, k -> new FallReturnPolicy.Tracker());
            Location body = living.getLocation();
            boolean below = FallReturnPolicy.isBelow(
                    anchor.getY(), body.getY(), policySettings.yDropThreshold);
            boolean inCombat = elite.isInCombat() || elite.hasDamagers()
                    || (living instanceof Mob && ((Mob) living).getTarget() != null);
            boolean eligible = inCombat
                    && !FLYING_KINDS.contains(living.getType())
                    && living.hasGravity()
                    && !living.isInsideVehicle()
                    && settings.worldInScope(living.getWorld().getName())
                    && !settings.isExcludedBoss(bossFilename(elite));
            boolean voidBand = below && FallReturnPolicy.inVoidBand(
                    body.getY(), living.getWorld().getMinHeight(), policySettings.voidMargin);
            boolean anyPlayerNear = below && anyPlayerNear(living, policySettings.playerNearRadius);
            FallReturnPolicy.Input input = new FallReturnPolicy.Input(
                    eligible, inCombat, below, voidBand, anyPlayerNear, body.getX(), body.getZ());
            FallReturnPolicy.Action action = tracker.poll(input, policySettings, now);
            if (action == FallReturnPolicy.Action.RETURN) {
                doReturn(id, elite, living, anchor, tracker, now);
            } else if (below && eligible && tracker.isCapped(policySettings) && !tracker.capLogged()) {
                tracker.markCapLogged();
                module.logger().warning("FALL-RETURN: " + bossName(elite) + " is below its arena in "
                        + living.getWorld().getName() + " but has used all "
                        + policySettings.maxReturnsPerFight
                        + " returns this fight — leaving it (cap; likely a designed descent — "
                        + "add its file to excluded-boss-files if so).");
            }
        }
    }

    private boolean anyPlayerNear(LivingEntity living, double radius) {
        double radiusSquared = radius * radius;
        Location body = living.getLocation();
        for (Player player : living.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(body) <= radiusSquared) return true;
        }
        return false;
    }

    private void doReturn(UUID id, EliteEntity elite, LivingEntity living,
                          Location anchor, FallReturnPolicy.Tracker tracker, long now) {
        Location from = living.getLocation().clone();
        double healthBefore = living.getHealth();
        Location dest = anchor.clone();
        dest.setYaw(from.getYaw());
        dest.setPitch(from.getPitch());
        living.teleport(dest);
        living.setVelocity(new Vector(0, 0, 0));
        living.setFallDistance(0f);
        tracker.onReturned(policySettings, now);
        double healthAfter = living.getHealth();
        String line = "FALL-RETURN " + bossName(elite) + " in " + from.getWorld().getName()
                + ": fell out of its arena (y " + trim(from.getY()) + ", anchor y " + trim(anchor.getY())
                + ", drop " + trim(anchor.getY() - from.getY()) + ") — returned to spawn ("
                + trim(dest.getX()) + ", " + trim(dest.getY()) + ", " + trim(dest.getZ())
                + "); health " + trim(healthBefore) + " -> " + trim(healthAfter) + " (unchanged)"
                + "; return #" + tracker.returnsUsed() + " this fight.";
        module.logger().info(line);
        if (settings.logReturns) appendReturnLog(line);
    }

    /** The returns log: one line per return, ExcelProtect-style. */
    private synchronized void appendReturnLog(String line) {
        try {
            Path file = module.plugin().getDataFolder().toPath().resolve("fall-return-returns.log");
            Files.createDirectories(file.getParent());
            Files.writeString(file,
                    LocalDateTime.now().format(LOG_TIME) + " " + line + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException e) {
            module.debug("FALL-RETURN: returns-log write failed: " + e);
        }
    }

    /** The boss's EliteMobs filename, or null when it cannot be read. */
    private String bossFilename(EliteEntity elite) {
        try {
            if (elite instanceof CustomBossEntity) {
                return ((CustomBossEntity) elite).getCustomBossesConfigFields().getFilename();
            }
        } catch (Throwable t) {
            return null;
        }
        return null;
    }

    private String bossName(EliteEntity elite) {
        String filename = bossFilename(elite);
        return filename != null ? filename : elite.getLivingEntity().getType().name();
    }

    static String trim(double value) {
        return value == Math.rint(value) ? Long.toString(Math.round(value)) : String.format("%.1f", value);
    }
}
