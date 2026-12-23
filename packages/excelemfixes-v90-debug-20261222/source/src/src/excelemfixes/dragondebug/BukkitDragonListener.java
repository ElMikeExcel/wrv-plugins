package excelemfixes.dragondebug;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;

import java.util.logging.Logger;

/**
 * Bukkit-side death and removal trace for EnderDragons only, at
 * MONITOR priority. Reads only; neither event is cancelled or changed.
 */
final class BukkitDragonListener implements Listener {

    private final Logger logger;

    BukkitDragonListener(Logger logger) {
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDragonDeath(EntityDeathEvent event) {
        try {
            Entity e = event.getEntity();
            if (!(e instanceof EnderDragon)) return;
            logger.info(DragonDebugLines.bukkitDeath(DragonReads.uuid(e), DragonReads.pos(e),
                    DragonReads.worldName(e)));
        } catch (Throwable t) {
            logger.warning(DragonDebugLines.TAG + " BUKKIT_DEATH read failed: " + t);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDragonRemoveEvent(EntityRemoveEvent event) {
        try {
            Entity e = event.getEntity();
            if (!(e instanceof EnderDragon)) return;
            EntityRemoveEvent.Cause cause = event.getCause();
            logger.info(DragonDebugLines.bukkitRemove(cause == null ? null : cause.name(),
                    DragonReads.uuid(e), DragonReads.pos(e), DragonReads.worldName(e)));
        } catch (Throwable t) {
            logger.warning(DragonDebugLines.TAG + " BUKKIT_REMOVE read failed: " + t);
        }
    }
}
