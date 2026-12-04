/* Excel WRV maintained source; original attribution and license preserved. */ // Excel — WRV custom plugin source; original identity and credits preserved.
package excelemfixes.seallog;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import excelemfixes.shared.SealLogFeed;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.boss.DragonBattle;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.raid.*;
import org.bukkit.Raid;
import org.bukkit.projectiles.ProjectileSource;

import java.util.*;
import java.util.logging.Logger;

/**
 * ExcelEMSealLog: one-line console logs for guild seal fights, prefixed [SealLog].
 * Format: "EVENT seal=<id> key=value ..." (values have no spaces; players comma-separated).
 * Read-only: MONITOR priority listeners, never cancels or modifies anything. No commands.
 *
 * THE FOLD (consolidation programme D245/D246, fold wave 4b,
 * Dec 4, 2026): this class is the standalone ExcelEMSealLog
 * 1.0.0's only class, ported line for line as this pack's
 * seal-log module (module id seal-log) from the recovered,
 * hash-verified 1.0.0 source (PR #46 via draft PR #328).
 * Behaviour is 1.0.0's exactly: the same MONITOR listeners,
 * the same EVENT strings, the same [SealLog] console prefix
 * (the standalone's plugin.yml carried `prefix: SealLog`;
 * here a dedicated logger named "SealLog" reproduces it),
 * and the same READY line ("READY version=1.0.0", the
 * version kept in the VERSION constant).
 *
 * OWNER-USABILITY (D246): this is an INTERNAL module - it
 * ships DISABLED (modules.seal-log.enabled: false, the
 * settled internal-module deviation, stated here, in the
 * config comments, the README and the packet: the standalone
 * was a plugin, always on; the installer sets enabled: true
 * in the LIVE config at install). Toggleable (off means no
 * listener is registered at all) and config-driven (the
 * enabled toggle is the ONLY config key - the standalone had
 * no config at all, and no gameplay settings are invented).
 * The module is stateless: no data folder, no files, exactly
 * as the standalone (its live data folder was ABSENT).
 *
 * TAP COMPATIBILITY (the seal-alerts tap, kept): the
 * standalone was tapped BY NAME by ExcelSealAlerts (now this
 * pack's seal-alerts module), which parses these lines with
 * its SealParser. Folded, there is no ExcelEMSealLog plugin
 * logger to tap, so every line logged here is ALSO published
 * raw to the in-pack SealLogFeed (excelemfixes.shared),
 * which seal-alerts subscribes to under the same tap name
 * "ExcelEMSealLog" - the same in-pack-route solution wave 5
 * applied for guild-gate's state. The parser receives
 * byte-identical lines and the seal-alerts READY / Watching
 * lines list the ExcelEMSealLog tap exactly as before.
 */
public final class SealLogModule implements FixModule, Listener {

    static final String VERSION = "1.0.0";
    /** The [SealLog] console voice: a logger of this name
     *  reproduces the standalone's plugin.yml prefix. */
    private static final Logger SEAL_LOGGER = Logger.getLogger("SealLog");

    static final int[] MILESTONES = {75, 50, 25};
    /** Per-boss tracking, keyed by entity UUID. */
    static final class Fight {
        final String seal; final Set<String> players = new TreeSet<>(); int nextMilestone = 0; boolean started;
        Fight(String seal) { this.seal = seal; }
    }
    private final Map<UUID, Fight> fights = new HashMap<>();
    private final Map<String, Set<String>> raidPlayers = new HashMap<>();
    private ModuleContext ctx;

    @Override
    public String id() {
        return "seal-log";
    }

    @Override
    public String displayName() {
        return "Seal Log";
    }

    @Override public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        Bukkit.getPluginManager().registerEvents(this, ctx.plugin());
        SealLogFeed.publisherActive(true);
        log("READY version=" + VERSION);
    }

    @Override public void onDisable() {
        HandlerList.unregisterAll(this);
        SealLogFeed.publisherActive(false);
        fights.clear();
        raidPlayers.clear();
    }

    static String sealOf(EntityType t) {
        switch (t) {
            case ENDER_DRAGON: return "dragon";
            case WITHER: return "wither";
            case ELDER_GUARDIAN: return "elder_guardian";
            case WARDEN: return "warden";
            default: return null;
        }
    }
    static String loc(Location l) {
        return l.getWorld().getName() + "@" + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ();
    }
    static String join(Collection<String> c) { return c.isEmpty() ? "-" : String.join(",", c); }
    /** Health milestone index crossed: returns new nextMilestone given percent remaining. */
    static int milestonesCrossed(int next, double pct, List<Integer> out) {
        while (next < MILESTONES.length && pct <= MILESTONES[next]) { out.add(MILESTONES[next]); next++; }
        return next;
    }
    /** Stable raid key: its center block (Raid#getId is deprecated for removal). */
    static String rid(Raid r) { Location l = r.getLocation(); return l.getBlockX() + "_" + l.getBlockY() + "_" + l.getBlockZ(); }
    private void log(String s) {
        SEAL_LOGGER.info(s);
        SealLogFeed.publish(s);
    }
    private Fight fight(LivingEntity e, String seal) {
        if (fights.size() > 200) fights.clear(); // safety cap; boss fights are rare
        return fights.computeIfAbsent(e.getUniqueId(), k -> new Fight(seal));
    }
    private static List<String> nearbyPlayers(Location l, double r) {
        List<String> n = new ArrayList<>();
        for (Player p : l.getWorld().getPlayers()) if (p.getLocation().distanceSquared(l) <= r * r) n.add(p.getName());
        Collections.sort(n); return n;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorld(PlayerChangedWorldEvent e) {
        World w = e.getPlayer().getWorld();
        if (w.getEnvironment() != World.Environment.THE_END) return;
        DragonBattle b = w.getEnderDragonBattle();
        if (b == null) return;
        EnderDragon d = b.getEnderDragon();
        if (d == null || d.isDead()) return;
        Fight f = fight(d, "dragon");
        boolean first = !f.started; f.started = true; f.players.add(e.getPlayer().getName());
        double pct = 100.0 * d.getHealth() / d.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        log((first ? "FIGHT_START" : "PLAYER_JOINED") + " seal=dragon player=" + e.getPlayer().getName()
                + " health=" + Math.round(pct) + "% players=" + join(f.players) + " at=" + loc(d.getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        String seal = sealOf(e.getEntityType());
        if (!"wither".equals(seal) && !"warden".equals(seal)) return;
        Fight f = fight(e.getEntity(), seal); f.started = true;
        List<String> near = nearbyPlayers(e.getLocation(), 48); f.players.addAll(near);
        log((seal.equals("wither") ? "BOSS_SPAWN" : "BOSS_EMERGE") + " seal=" + seal + " reason=" + e.getSpawnReason()
                + " nearby=" + join(near) + " at=" + loc(e.getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof LivingEntity le)) return;
        String seal = sealOf(le.getType());
        if (seal == null) return;
        String player = null;
        if (e instanceof EntityDamageByEntityEvent ed) {
            Entity src = ed.getDamager();
            if (src instanceof Projectile pr) { ProjectileSource s = pr.getShooter(); if (s instanceof Entity se) src = se; }
            if (src instanceof Player p) player = p.getName();
        }
        Fight f = fights.get(le.getUniqueId());
        if (f == null) { if (player == null) return; f = fight(le, seal); }
        if (player != null) {
            boolean added = f.players.add(player);
            if (!f.started) { f.started = true;
                log("FIGHT_START seal=" + seal + " trigger=first_player_damage player=" + player + " at=" + loc(le.getLocation())); }
            else if (added) log("PLAYER_JOINED seal=" + seal + " player=" + player + " players=" + join(f.players));
        }
        double max = le.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        double after = Math.max(0, le.getHealth() - e.getFinalDamage());
        double pct = 100.0 * after / max;
        List<Integer> hit = new ArrayList<>();
        f.nextMilestone = milestonesCrossed(f.nextMilestone, pct, hit);
        for (int m : hit) if (after > 0)
            log("BOSS_HEALTH seal=" + seal + " milestone=" + m + "% health=" + Math.round(pct) + "% players=" + join(f.players));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        String seal = sealOf(e.getEntityType());
        if (seal == null) return;
        Fight f = fights.remove(e.getEntity().getUniqueId());
        Player k = e.getEntity().getKiller();
        Set<String> ps = f == null ? new TreeSet<>() : f.players;
        if (k != null) ps.add(k.getName());
        log("BOSS_DEATH seal=" + seal + " killer=" + (k == null ? "-" : k.getName()) + " players=" + join(ps)
                + " at=" + loc(e.getEntity().getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidTrigger(RaidTriggerEvent e) {
        Raid r = e.getRaid();
        Set<String> s = raidPlayers.computeIfAbsent(rid(r), k -> new TreeSet<>()); s.add(e.getPlayer().getName());
        log("RAID_START seal=raid id=" + rid(r) + " player=" + e.getPlayer().getName() + " omen=" + r.getBadOmenLevel()
                + " waves=" + r.getTotalWaves() + " village=" + loc(r.getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRaidWave(RaidSpawnWaveEvent e) {
        Raid r = e.getRaid();
        Set<String> s = raidPlayers.computeIfAbsent(rid(r), k -> new TreeSet<>());
        s.addAll(nearbyPlayers(r.getLocation(), 96));
        log("RAID_WAVE seal=raid id=" + rid(r) + " wave=" + r.getSpawnedGroups() + "/" + r.getTotalWaves()
                + " raiders=" + e.getRaiders().size() + " players=" + join(s) + " village=" + loc(r.getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRaidFinish(RaidFinishEvent e) {
        Raid r = e.getRaid();
        Set<String> s = raidPlayers.computeIfAbsent(rid(r), k -> new TreeSet<>());
        for (Player p : e.getWinners()) s.add(p.getName());
        log("RAID_WON seal=raid id=" + rid(r) + " winners=" + join(new TreeSet<>(e.getWinners().stream().map(Player::getName).toList()))
                + " players=" + join(s) + " village=" + loc(r.getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRaidStop(RaidStopEvent e) {
        Raid r = e.getRaid();
        Set<String> s = raidPlayers.remove(rid(r));
        boolean lost = r.getStatus() == Raid.RaidStatus.LOSS;
        if (e.getReason() == RaidStopEvent.Reason.FINISHED && !lost) return; // RAID_WON already logged
        String kind = lost ? "RAID_LOST" : "RAID_ENDED";
        log(kind + " seal=raid id=" + rid(r) + " reason=" + e.getReason() + " players=" + join(s == null ? List.of() : s)
                + " village=" + loc(r.getLocation()));
    }
}
