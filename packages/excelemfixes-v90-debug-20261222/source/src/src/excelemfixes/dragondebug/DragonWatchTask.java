package excelemfixes.dragondebug;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * The perch watch: on every run, one WATCH line per EnderDragon in
 * every loaded world. No dragon, no line.
 *
 * It never throws. Each world scan and each dragon read sits in its
 * own Throwable catch, and errors go through an {@link ErrorThrottle}
 * (at most one warning line per minute), so a bad read can never kill
 * the repeating task or flood the log.
 */
final class DragonWatchTask implements Runnable {

    private final Logger logger;
    /** EM-side health for an entity, or null when unavailable. */
    private final Function<Entity, String> emHealth;
    private final ErrorThrottle throttle = new ErrorThrottle(ErrorThrottle.DEFAULT_WINDOW_MS);

    DragonWatchTask(Logger logger, Function<Entity, String> emHealth) {
        this.logger = logger;
        this.emHealth = emHealth;
    }

    @Override
    public void run() {
        List<World> worlds;
        try {
            worlds = new ArrayList<>(Bukkit.getWorlds());
        } catch (Throwable t) {
            error("world list", t);
            return;
        }
        for (World w : worlds) {
            List<EnderDragon> dragons;
            try {
                dragons = new ArrayList<>(w.getEntitiesByClass(EnderDragon.class));
            } catch (Throwable t) {
                error("dragon scan", t);
                continue;
            }
            if (dragons.isEmpty()) continue;
            String battle = DragonReads.battle(w);
            for (EnderDragon d : dragons) {
                try {
                    logger.info(line(w, d, battle));
                } catch (Throwable t) {
                    error("dragon read", t);
                }
            }
        }
    }

    private String line(World w, EnderDragon d, String battle) {
        String em;
        try {
            em = emHealth.apply(d);
        } catch (Throwable t) {
            em = null;
        }
        return DragonDebugLines.watch(w.getName(), DragonReads.uuid(d), DragonReads.phase(d),
                DragonReads.health(d), DragonReads.maxHealth(d), em, DragonReads.pos(d), battle);
    }

    private void error(String what, Throwable t) {
        try {
            Integer held = throttle.admit(System.currentTimeMillis());
            if (held == null) return;
            logger.warning(DragonDebugLines.TAG + " WATCH error in " + what + ": "
                    + t.getClass().getSimpleName() + ": " + t.getMessage()
                    + (held > 0 ? " (" + held + " more held back in the last minute)" : "")
                    + " - watch continues");
        } catch (Throwable ignored) {
            // logging itself failed; the task must still survive
        }
    }
}
