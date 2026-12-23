package excelemfixes.dragondebug;

import com.magmaguy.elitemobs.api.EliteMobDeathEvent;
import com.magmaguy.elitemobs.api.EliteMobRemoveEvent;
import com.magmaguy.elitemobs.api.internal.RemovalReason;
import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.entitytracker.EntityTracker;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import excelemfixes.shared.TextUtil;
import org.bukkit.Location;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The only class of this module that references EliteMobs API types.
 * It is loaded and registered only when EliteMobs is present (see
 * {@link DragonVanishDebugModule#onEnable}).
 *
 * DIRECT binding. javap shows the same members in the pack's compile
 * jar (EliteMobs 10.9.10) and the publisher jar (10.9.29, SHA-256
 * 5bad7574...a7c1):
 *   EliteMobRemoveEvent.getEliteMobEntity() / getRemovalReason() / getEntity()
 *   RemovalReason (enum; name() only)
 *   EliteMobDeathEvent.getEliteEntity()
 *   EntityTracker.getEliteMobEntity(Entity)  (static lookup)
 *   EliteEntity.getName() / getHealth() / getLivingEntity() /
 *     getUnsyncedLivingEntity() / getLocation() / getDamagers()
 *   CustomBossEntity.getCustomBossesConfigFields()
 *   CustomBossesConfigFields.getFilename()
 *
 * READ-ONLY CAVEAT: in both jars EliteEntity.getHealth() falls through
 * to EM's own max-health setter when the elite has no living entity and
 * no cached health. That is a write, so this class calls getHealth() only while
 * getLivingEntity() is non-null. In that case getHealth() is a plain
 * read of the living entity's health. Otherwise it prints
 * "unavailable(no-living-entity)".
 *
 * MONITOR priority on both EM events; neither is cancellable and
 * neither is modified.
 */
final class EmDragonListener implements Listener {

    private final Supplier<DragonDebugSettings> settings;
    private final Logger logger;

    EmDragonListener(Supplier<DragonDebugSettings> settings, Logger logger) {
        this.settings = settings;
        this.logger = logger;
    }

    /**
     * EM-side health for the watch line. Returns
     * "unavailable(not-elite)" when EliteMobs does not track the
     * entity. If EM's own living-entity reference is a different
     * entity from the scanned one, the value carries
     * "(em-entity=uuid)" so a stale EM link shows up in the trace.
     */
    static String emHealth(Entity e) {
        EliteEntity elite = EntityTracker.getEliteMobEntity(e);
        if (elite == null) return DragonDebugLines.UNAVAILABLE + "(not-elite)";
        String hp = safeEmHealth(elite);
        LivingEntity linked = elite.getLivingEntity();
        if (linked != null && e != null && !linked.getUniqueId().equals(e.getUniqueId())) {
            hp = hp + "(em-entity=" + linked.getUniqueId() + ")";
        }
        return hp;
    }

    /** getHealth() only when it is a pure read (see the class note). */
    static String safeEmHealth(EliteEntity elite) {
        try {
            if (elite == null) return DragonDebugLines.UNAVAILABLE;
            if (elite.getLivingEntity() == null) return DragonDebugLines.UNAVAILABLE + "(no-living-entity)";
            return DragonDebugLines.hp(elite.getHealth());
        } catch (Throwable t) {
            return DragonDebugLines.UNAVAILABLE + "(" + t.getClass().getSimpleName() + ")";
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEliteRemoveEvent(EliteMobRemoveEvent event) {
        try {
            EliteEntity elite = event.getEliteMobEntity();
            Entity entity = entityOf(event.getEntity(), elite);
            String file = filename(elite);
            if (!inScope(entity, file)) return;
            RemovalReason reason = event.getRemovalReason();
            Location loc = location(elite, entity);
            logger.info(DragonDebugLines.emRemove(
                    reason == null ? null : reason.name(),
                    elite == null ? null : TextUtil.plain(elite.getName()),
                    file,
                    safeEmHealth(elite),
                    entity == null ? null : DragonReads.health(entity),
                    DragonReads.pos(loc),
                    DragonReads.worldName(loc),
                    entity instanceof EnderDragon ? DragonReads.phase(entity) : null));
        } catch (Throwable t) {
            logger.warning(DragonDebugLines.TAG + " EM_REMOVE read failed: " + t);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEliteDeathEvent(EliteMobDeathEvent event) {
        try {
            EliteEntity elite = event.getEliteEntity();
            Entity entity = entityOf(event.getEntity(), elite);
            String file = filename(elite);
            if (!inScope(entity, file)) return;
            int damagers = 0;
            try {
                Map<?, ?> m = elite == null ? null : elite.getDamagers();
                damagers = m == null ? 0 : m.size();
            } catch (Throwable ignored) {
                damagers = -1;
            }
            Location loc = location(elite, entity);
            logger.info(DragonDebugLines.emDeath(
                    elite == null ? null : TextUtil.plain(elite.getName()),
                    file, damagers, safeEmHealth(elite),
                    DragonReads.pos(loc), DragonReads.worldName(loc)));
        } catch (Throwable t) {
            logger.warning(DragonDebugLines.TAG + " EM_DEATH read failed: " + t);
        }
    }

    private boolean inScope(Entity entity, String file) {
        DragonDebugSettings s = settings.get();
        if (s == null || !s.enabled()) return false;
        String type;
        try {
            type = entity == null || entity.getType() == null ? null : entity.getType().name();
        } catch (Throwable t) {
            type = null;
        }
        return DragonDebugLines.inScope(entity instanceof EnderDragon, type, file, s.scopeFilenameContains());
    }

    private static Entity entityOf(Entity fromEvent, EliteEntity elite) {
        if (fromEvent != null) return fromEvent;
        if (elite == null) return null;
        try {
            LivingEntity le = elite.getLivingEntity();
            return le != null ? le : elite.getUnsyncedLivingEntity();
        } catch (Throwable t) {
            return null;
        }
    }

    private static Location location(EliteEntity elite, Entity entity) {
        try {
            Location l = elite == null ? null : elite.getLocation();
            if (l != null) return l;
        } catch (Throwable ignored) {
            // fall through to the entity's own location
        }
        try {
            return entity == null ? null : entity.getLocation();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String filename(EliteEntity elite) {
        try {
            if (!(elite instanceof CustomBossEntity cb)) return null;
            CustomBossesConfigFields f = cb.getCustomBossesConfigFields();
            return f == null ? null : f.getFilename();
        } catch (Throwable t) {
            return null;
        }
    }
}
