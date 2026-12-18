package com.winkreyes.excellogingrace;

import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * ExcelLoginGrace 1.0.0 — login grace period (D132, Mike Nov 19, 2026).
 *
 * On login/reconnect a player gets 10 seconds (configurable) in ALL
 * worlds during which they take no damage from any cause. Grace ends
 * early on the player's first move (block change) or first attack
 * (Nether precedent: protection holds until the player hits
 * something; the moment they hit something they can take damage
 * again). Teleports do not end grace; respawns do not grant it.
 * State is in-memory only; a restart clears it and rejoin re-grants.
 */
public class ExcelLoginGrace extends JavaPlugin implements Listener, CommandExecutor {

    private GraceSettings settings;
    private GraceState state;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        state = new GraceState(settings.durationMillis());
        getServer().getPluginManager().registerEvents(this, this);
        if (getCommand("logingrace") != null) {
            getCommand("logingrace").setExecutor(this);
        }
        // 1-second sweep: purge expired entries (memory hygiene only;
        // isGraced is lazy, so correctness never depends on the sweep).
        getServer().getScheduler().runTaskTimer(this, () -> {
            long now = System.currentTimeMillis();
            int purged = state.purgeExpired(now);
            if (settings.debug() && purged > 0) {
                getLogger().info("Grace sweep purged " + purged + " expired entries.");
            }
        }, 20L, 20L);
        getLogger().info("ExcelLoginGrace enabled: login grace " + settings.graceSeconds()
                + "s (all worlds; ends on first move or attack) [" + BuildInfo.FINGERPRINT + "]");
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTasks(this);
        if (state != null) {
            state = null;
        }
    }

    private void loadSettings() {
        settings = new GraceSettings(
                getConfig().getInt("grace-seconds", GraceSettings.DEFAULT_SECONDS),
                getConfig().getBoolean("message-on-join", GraceSettings.DEFAULT_MESSAGE_ON_JOIN),
                getConfig().getString("join-message", GraceSettings.DEFAULT_JOIN_MESSAGE),
                getConfig().getBoolean("debug", false));
    }

    // -- grants -------------------------------------------------------

    @EventHandler(priority = EventPriority.NORMAL)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        state.grant(player.getUniqueId(), System.currentTimeMillis());
        if (settings.debug()) {
            getLogger().info("Grace granted to " + player.getName()
                    + " for " + settings.graceSeconds() + "s.");
        }
        if (settings.messageOnJoin()) {
            player.sendMessage(settings.formattedJoinMessage());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onQuit(PlayerQuitEvent event) {
        state.clear(event.getPlayer().getUniqueId());
    }

    // -- protection ---------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player victim = (Player) event.getEntity();
        if (state.damageBlocked(victim.getUniqueId(), System.currentTimeMillis())) {
            event.setCancelled(true);
            if (settings.debug()) {
                getLogger().info("Grace blocked " + event.getCause()
                        + " damage to " + victim.getName() + ".");
            }
        }
    }

    // -- early end: attack --------------------------------------------

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        Player attacker = attackerOf(event.getDamager());
        if (attacker == null) {
            return;
        }
        // The attack itself is NOT cancelled: it lands, and from this
        // moment the attacker can take damage again (Nether precedent).
        if (state.onAttack(attacker.getUniqueId(), System.currentTimeMillis())) {
            if (settings.debug()) {
                getLogger().info("Grace ended for " + attacker.getName() + " (attack).");
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player shooter = (Player) event.getEntity();
        if (state.onAttack(shooter.getUniqueId(), System.currentTimeMillis())) {
            if (settings.debug()) {
                getLogger().info("Grace ended for " + shooter.getName() + " (bow shot).");
            }
        }
    }

    /** Resolve the attacking player: direct melee, or a projectile
     * whose shooter is a player (arrow, trident, snowball, ...). */
    private static Player attackerOf(org.bukkit.entity.Entity damager) {
        if (damager instanceof Player) {
            return (Player) damager;
        }
        if (damager instanceof Projectile) {
            org.bukkit.projectiles.ProjectileSource shooter =
                    ((Projectile) damager).getShooter();
            if (shooter instanceof Player) {
                return (Player) shooter;
            }
        }
        return null;
    }

    // -- early end: move ----------------------------------------------

    @EventHandler(priority = EventPriority.NORMAL)
    public void onMove(PlayerMoveEvent event) {
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return; // look-only; not a move
        }
        Player player = event.getPlayer();
        if (state.onMove(player.getUniqueId(), System.currentTimeMillis(), true)) {
            if (settings.debug()) {
                getLogger().info("Grace ended for " + player.getName() + " (move).");
            }
        }
    }

    // -- admin command -------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("logingrace")) {
            return false;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            Player target = null;
            if (args.length >= 2) {
                target = getServer().getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage("No online player named '" + args[1] + "'.");
                    return true;
                }
            } else if (sender instanceof Player) {
                target = (Player) sender;
            }
            if (target == null) {
                sender.sendMessage("ExcelLoginGrace " + BuildInfo.VERSION
                        + " — grace " + settings.graceSeconds()
                        + "s, all worlds. Usage: /logingrace status <player>");
                return true;
            }
            UUID id = target.getUniqueId();
            long now = System.currentTimeMillis();
            if (state.isGraced(id, now)) {
                long secs = (state.millisRemaining(id, now) + 999) / 1000;
                sender.sendMessage(target.getName() + " is graced (" + secs + "s left).");
            } else {
                sender.sendMessage(target.getName() + " is not graced.");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            loadSettings();
            state = new GraceState(settings.durationMillis());
            sender.sendMessage("ExcelLoginGrace reloaded: grace "
                    + settings.graceSeconds() + "s. (Active graces were cleared.)");
            getLogger().info("Config reloaded by " + sender.getName()
                    + ": grace " + settings.graceSeconds() + "s.");
            return true;
        }
        sender.sendMessage("Usage: /logingrace <status [player]|reload>");
        return true;
    }
}
