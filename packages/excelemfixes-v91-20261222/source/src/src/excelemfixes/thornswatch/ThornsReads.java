package excelemfixes.thornswatch;

import org.bukkit.Bukkit;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.projectiles.ProjectileSource;

import java.time.ZoneId;

/**
 * Read-only Bukkit accessors for thorns-hit-watch (no EliteMobs types).
 * Every method returns a printable value or null and never throws.
 *
 * Paper API members used (all present in the pack's compile
 * paper-api.jar, checked with javap): Bukkit.getCurrentTick(),
 * Enchantment.THORNS, PlayerInventory.getArmorContents(),
 * ItemStack.getEnchantmentLevel(Enchantment), Projectile.getShooter(),
 * EntityDamageEvent.getCause().
 */
final class ThornsReads {

    private ThornsReads() {}

    static long tick() {
        try {
            return Bukkit.getCurrentTick();
        } catch (Throwable t) {
            return -1;
        }
    }

    static String now() {
        try {
            return ThornsWatchLines.wallTime(System.currentTimeMillis(), ZoneId.systemDefault());
        } catch (Throwable t) {
            return null;
        }
    }

    static String cause(EntityDamageEvent e) {
        try {
            EntityDamageEvent.DamageCause c = e == null ? null : e.getCause();
            return c == null ? null : c.name();
        } catch (Throwable t) {
            return null;
        }
    }

    /** The total vanilla Thorns level over the player's worn armor, or null on a failed read. */
    static Integer totalThorns(Player p) {
        if (p == null) return null;
        try {
            PlayerInventory inv = p.getInventory();
            ItemStack[] armor = inv == null ? null : inv.getArmorContents();
            return ThornsWatchLines.totalThorns(armor, it -> it.getEnchantmentLevel(Enchantment.THORNS));
        } catch (Throwable t) {
            return null;
        }
    }

    /** The player behind a damager: the damager itself, or a projectile's shooter. */
    static Player owningPlayer(Entity damager) {
        try {
            if (damager instanceof Player p) return p;
            if (damager instanceof Projectile proj) {
                ProjectileSource src = proj.getShooter();
                if (src instanceof Player p) return p;
            }
        } catch (Throwable ignored) {
            // fall through
        }
        return null;
    }

    /** "PLAYER(name)", "ARROW(shooter=name)", "ZOMBIE", or null for no damager. */
    static String describeDamager(Entity damager) {
        if (damager == null) return null;
        try {
            String type = damager.getType() == null ? "?" : damager.getType().name();
            if (damager instanceof Player p) return type + "(" + p.getName() + ")";
            if (damager instanceof Projectile proj) {
                ProjectileSource src = proj.getShooter();
                if (src instanceof Player p) return type + "(shooter=" + p.getName() + ")";
                if (src instanceof Entity se && se.getType() != null) return type + "(shooter=" + se.getType().name() + ")";
            }
            return type;
        } catch (Throwable t) {
            return ThornsWatchLines.UNAVAILABLE + "(" + t.getClass().getSimpleName() + ")";
        }
    }
}
