package excelemfixes.dragondebug;

import excelemfixes.dragondebug.DragonDebugLines.Pos;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.DragonBattle;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

/**
 * Read-only Bukkit accessors for dragon-vanish-debug. Every method
 * returns a printable value and never throws: a failed read prints
 * as "unavailable" (or "-"/"null" where the brief's format says so).
 *
 * Paper API members used (all present in the pack's compile
 * paper-api.jar, checked with javap): World.getEnderDragonBattle(),
 * DragonBattle.getEndPortalLocation() / getRespawnPhase() /
 * getEnderDragon() / hasBeenPreviouslyKilled(), EnderDragon.getPhase(),
 * Damageable.getHealth(), Attribute.MAX_HEALTH.
 */
final class DragonReads {

    private DragonReads() {}

    static Pos pos(Location loc) {
        try {
            if (loc == null) return null;
            return new Pos(loc.getX(), loc.getY(), loc.getZ());
        } catch (Throwable t) {
            return null;
        }
    }

    static Pos pos(Entity e) {
        try {
            return e == null ? null : pos(e.getLocation());
        } catch (Throwable t) {
            return null;
        }
    }

    static String worldName(Location loc) {
        try {
            return loc == null || loc.getWorld() == null ? null : loc.getWorld().getName();
        } catch (Throwable t) {
            return null;
        }
    }

    static String worldName(Entity e) {
        try {
            return e == null || e.getWorld() == null ? null : e.getWorld().getName();
        } catch (Throwable t) {
            return null;
        }
    }

    static String uuid(Entity e) {
        try {
            return e == null ? null : String.valueOf(e.getUniqueId());
        } catch (Throwable t) {
            return null;
        }
    }

    /** Bukkit-side current health, or "-" when the entity is not living. */
    static String health(Entity e) {
        if (!(e instanceof LivingEntity le)) return DragonDebugLines.DASH;
        try {
            return DragonDebugLines.hp(le.getHealth());
        } catch (Throwable t) {
            return DragonDebugLines.UNAVAILABLE;
        }
    }

    /** Bukkit-side max health (the MAX_HEALTH attribute value). */
    static String maxHealth(Entity e) {
        if (!(e instanceof LivingEntity le)) return DragonDebugLines.DASH;
        try {
            AttributeInstance ai = le.getAttribute(Attribute.MAX_HEALTH);
            return ai == null ? DragonDebugLines.UNAVAILABLE : DragonDebugLines.hp(ai.getValue());
        } catch (Throwable t) {
            return DragonDebugLines.UNAVAILABLE;
        }
    }

    /** EnderDragon.getPhase(), or "-" when the entity is not a dragon. */
    static String phase(Entity e) {
        if (!(e instanceof EnderDragon d)) return DragonDebugLines.DASH;
        try {
            return String.valueOf(d.getPhase());
        } catch (Throwable t) {
            return DragonDebugLines.UNAVAILABLE;
        }
    }

    /** The world's DragonBattle state; "absent" when there is none. */
    static String battle(World world) {
        DragonBattle battle;
        try {
            battle = world == null ? null : world.getEnderDragonBattle();
        } catch (Throwable t) {
            return DragonDebugLines.UNAVAILABLE;
        }
        if (battle == null) return DragonDebugLines.battle(false, null, null, null, false);
        try {
            Pos exit = pos(battle.getEndPortalLocation());
            DragonBattle.RespawnPhase rp = battle.getRespawnPhase();
            EnderDragon bd = battle.getEnderDragon();
            boolean prev = battle.hasBeenPreviouslyKilled();
            return DragonDebugLines.battle(true, exit, rp == null ? null : rp.name(),
                    bd == null ? null : String.valueOf(bd.getUniqueId()), prev);
        } catch (Throwable t) {
            return DragonDebugLines.UNAVAILABLE;
        }
    }
}
