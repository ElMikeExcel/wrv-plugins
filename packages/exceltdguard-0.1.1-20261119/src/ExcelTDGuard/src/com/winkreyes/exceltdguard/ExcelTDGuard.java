package com.winkreyes.exceltdguard;

import com.winkreyes.exceltdguard.core.FlightDecision;
import com.winkreyes.exceltdguard.core.Snapshot;
import com.winkreyes.exceltdguard.core.TDGuardSettings;
import com.winkreyes.exceltdguard.core.TDPredicate;
import com.winkreyes.exceltdguard.core.TransitionLogic;
import com.winkreyes.exceltdguard.core.TransitionLogic.CrossingAction;
import com.winkreyes.exceltdguard.core.TransitionLogic.WorldKind;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ExcelTDGuard - Wink Reyes Valley (Excel signature).
 *
 * <p>The WRV-side workaround for EternalTD defects #4 (hunger) and
 * #5 (flight residue), scoped in ~/workspace/etd-companion-scope/
 * SCOPE.md. EternalTD never snapshots food, and its flight custody
 * restore never runs on the disconnect path, so a TD session can
 * leave a player starving and/or carrying the in-session flight
 * grant (flySpeed 0.3, allowFlight) into the main world.
 *
 * <p>This plugin treats the TD area as a custody boundary at the
 * world crossing: crossing non-TD -&gt; TD snapshots foodLevel +
 * saturation + exhaustion + allowFlight + flying + flySpeed;
 * crossing back restores the food trio exactly (never a gift) and
 * restores the flight trio only where EternalTD's own custody
 * would have - legitimate flight (creative/spectator, permission
 * holders, a pre-TD allowFlight=true) is never stripped. Snapshots
 * persist to disk, so disconnect and server-restart paths restore
 * at next join. TD worlds are matched by exact name/key plus the
 * probe-verified prefix rule (etd_ / minecraft:etd_) that covers
 * the hub etd_spawn and every dynamic session clone
 * (PROBE-RESULT.md). In-TD flight itself is EternalTD's session
 * design and is deliberately untouched.
 *
 * <p>0.1.1 session boundary (Marvin Nov 19, Bugs 2 + 3): the hub
 * is a TD world, so a bare TD -&gt; non-TD crossing never fires at
 * /etd quit or match end - the player lands back in the hub with
 * food still depleted. Crossings are now classified by kind
 * (OUTSIDE / HUB / SESSION): session-clone -&gt; hub restores the
 * food trio exactly at session end, and hub -&gt; session-clone
 * snapshots when none is held, so a second match gets a fresh
 * pre-session snapshot. Session entry also starts a bounded
 * entry flight guard: EternalTD grants flying=true on every
 * session entry, and a player who moves before touching ground
 * can cruise around the arena - the guard forces flying off
 * each tick until the player touches ground (max 10 s), then
 * stops; after grounding, EternalTD's own setPreventFlyToggle
 * keeps the player grounded, which is the steady-state session
 * behaviour. The guard never polices flight later in a match.
 */
public final class ExcelTDGuard extends JavaPlugin {

    public static final String PERM_ADMIN = "exceltdguard.admin";
    public static final String PERM_KEEPFLIGHT = "exceltdguard.keepflight";

    private volatile TDGuardSettings settings = TDGuardSettings.defaults();
    private SnapshotStore store;
    private BukkitTask sweepTask;
    /** One active entry flight guard task per player (0.1.1 Bug 3). */
    private final Map<UUID, BukkitTask> flightGuards = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = loadSettings();
        store = new SnapshotStore(getDataFolder(), getLogger());
        store.load();
        int purged = store.purgeStale(System.currentTimeMillis(), settings.snapshotMaxAgeDays());
        getServer().getPluginManager().registerEvents(new TDGuardListener(this), this);
        TDGuardCommand cmd = new TDGuardCommand(this);
        if (getCommand("exceltdguard") != null) {
            getCommand("exceltdguard").setExecutor(cmd);
            getCommand("exceltdguard").setTabCompleter(cmd);
        }
        long period = settings.sweepPeriodTicks();
        sweepTask = getServer().getScheduler().runTaskTimer(this, this::sweep, period, period);
        // OnEnable reconciliation: a player already online inside TD
        // (plugin enabled/reloaded mid-session) gets a best-effort
        // mid-session capture; a player outside TD holding a snapshot
        // from before a restart restores now.
        for (Player p : getServer().getOnlinePlayers()) {
            boolean inTD = isTD(p);
            boolean has = store.has(p.getUniqueId());
            switch (TransitionLogic.onJoin(inTD, has)) {
                case RESTORE_NOW -> restore(p);
                case CAPTURE_MID_SESSION -> capture(p, true);
                case KEEP_PENDING, NOOP -> { /* nothing */ }
            }
        }
        getLogger().info("ExcelTDGuard enabled: TD names " + settings.tdNames()
                + " prefixes " + settings.tdNamePrefixes()
                + ", sweep every " + period + " ticks, snapshots held: " + store.size()
                + (purged > 0 ? ", purged " + purged + " stale snapshot(s)" : ""));
    }

    @Override
    public void onDisable() {
        if (sweepTask != null) sweepTask.cancel();
        for (BukkitTask t : flightGuards.values()) t.cancel();
        flightGuards.clear();
        if (store != null) store.save();
    }

    public TDGuardSettings settings() { return settings; }

    SnapshotStore store() { return store; }

    boolean isTD(Player p) {
        TDPredicate pred = settings.predicate();
        return pred.isTD(p.getWorld().getName(), p.getWorld().getKey().toString());
    }

    /** Classify a world into the 0.1.1 session-boundary kinds. */
    WorldKind kindOf(World w) {
        if (w == null) return WorldKind.OUTSIDE;
        TDPredicate pred = settings.predicate();
        if (pred.isSessionWorld(w.getName(), w.getKey().toString())) return WorldKind.SESSION;
        if (pred.isHubWorld(w.getName(), w.getKey().toString())) return WorldKind.HUB;
        return WorldKind.OUTSIDE;
    }

    /**
     * The shared idempotent transition function (SCOPE sections 3c,
     * 5.5; 0.1.1 session boundary). Every entry into a session
     * clone also offers the entry flight guard, even when the
     * crossing itself is a NOOP (snapshot already held) - the
     * guard is about the entry, not the snapshot action.
     */
    void onCrossing(Player player, World from, World to) {
        WorldKind fromKind = kindOf(from);
        WorldKind toKind = kindOf(to);
        boolean has = store.has(player.getUniqueId());
        switch (TransitionLogic.onWorldCrossing(fromKind, toKind, has)) {
            case SNAPSHOT -> capture(player, false);
            case RESTORE -> restore(player);
            case RESTORE_THEN_SNAPSHOT -> {
                restore(player);
                capture(player, false);
            }
            case NOOP -> { /* same-kind crossing, or already snapshotted */ }
        }
        if (toKind == WorldKind.SESSION) maybeStartEntryGuard(player);
    }

    /**
     * Entry flight guard (0.1.1, Marvin Bug 3): while the player
     * is airborne inside a session clone and the guard window
     * lasts, force flying off every tick; stop the moment the
     * player touches ground, leaves the session clone, logs out,
     * or the window (default 200 ticks) expires. Only
     * setFlying(false) is forced - allowFlight is left as
     * EternalTD set it, so the guard never rewrites the session's
     * own flight state; after grounding, EternalTD's
     * setPreventFlyToggle keeps the player grounded.
     */
    void maybeStartEntryGuard(Player player) {
        Snapshot s = store.get(player.getUniqueId());
        if (s == null) return;
        if (!FlightDecision.suppressOnSessionEntry(s, player.getGameMode().name(),
                hasKeepFlightPermission(player))) return;
        cancelFlightGuard(player.getUniqueId());
        int maxTicks = settings.entryFlightGuardMaxTicks();
        BukkitTask task = getServer().getScheduler().runTaskTimer(this, () -> {
            if (!player.isOnline()) {
                cancelFlightGuard(player.getUniqueId());
                return;
            }
            if (kindOf(player.getWorld()) != WorldKind.SESSION) {
                cancelFlightGuard(player.getUniqueId());
                return;
            }
            if (player.isOnGround()) {
                if (settings.debug()) {
                    getLogger().info("ExcelTDGuard: entry flight guard done for "
                            + player.getName() + " (grounded)");
                }
                cancelFlightGuard(player.getUniqueId());
                return;
            }
            if (player.isFlying()) player.setFlying(false);
        }, 1L, 1L);
        flightGuards.put(player.getUniqueId(), task);
        // Window expiry: only cancels THIS guard instance, so a
        // re-entry that started a fresh guard is never cut short
        // by an older guard's expiry.
        getServer().getScheduler().runTaskLater(this, () -> {
            if (flightGuards.get(player.getUniqueId()) == task) {
                cancelFlightGuard(player.getUniqueId());
            }
        }, maxTicks);
        if (settings.debug()) {
            getLogger().info("ExcelTDGuard: entry flight guard started for "
                    + player.getName() + " (max " + maxTicks + " ticks)");
        }
    }

    private void cancelFlightGuard(UUID id) {
        BukkitTask t = flightGuards.remove(id);
        if (t != null) t.cancel();
    }

    /** Take the entry snapshot (only if none is held). */
    void capture(Player player, boolean midSession) {
        Snapshot s = new Snapshot(
                player.getFoodLevel(),
                player.getSaturation(),
                player.getExhaustion(),
                player.getAllowFlight(),
                player.isFlying(),
                player.getFlySpeed(),
                System.currentTimeMillis(),
                player.getWorld().getName(),
                midSession,
                false);
        if (store.putIfAbsent(player.getUniqueId(), s)) {
            if (settings.debug() || midSession) {
                getLogger().info("ExcelTDGuard: snapshot for " + player.getName()
                        + " (food=" + s.food() + ", allowFlight=" + s.allowFlight()
                        + ", flySpeed=" + s.flySpeed() + ", world=" + s.entryWorld()
                        + (midSession ? ", MID-SESSION capture - food may already be drained" : "")
                        + ")");
            }
        }
    }

    /**
     * Apply the one-shot restore (SCOPE section 5): food trio exact
     * (skipped for creative/spectator), flight per the decision
     * table, snapshot cleared in the same tick - except a deferred
     * airborne strip, which restores food now and retains only the
     * strip duty for the sweep.
     */
    void restore(Player player) {
        Snapshot s = store.get(player.getUniqueId());
        if (s == null) return;
        String mode = player.getGameMode().name();
        boolean keepPerm = hasKeepFlightPermission(player);
        FlightDecision.Action action = FlightDecision.decide(
                s, mode, keepPerm, player.isOnGround());

        if (FlightDecision.foodRestores(mode)) {
            player.setFoodLevel(s.food());
            player.setSaturation(s.saturation());
            player.setExhaustion(s.exhaustion());
        }

        switch (action) {
            case RESTORE_EXACT -> {
                player.setFlySpeed(s.flySpeed());
                player.setAllowFlight(s.allowFlight());
                player.setFlying(s.allowFlight() && s.flying());
                store.take(player.getUniqueId());
            }
            case STRIP_NOW -> {
                applyStrip(player, s);
                store.take(player.getUniqueId());
            }
            case STRIP_DEFERRED -> {
                // Food already restored above; retain the entry with
                // only the strip outstanding (SCOPE section 5.4).
                store.put(player.getUniqueId(), s.withFlightStripPending(true));
                if (settings.debug()) {
                    getLogger().info("ExcelTDGuard: flight strip for " + player.getName()
                            + " deferred (airborne at exit); sweep applies it on ground");
                }
                return;
            }
            case LEAVE_FLIGHT -> store.take(player.getUniqueId());
        }
        if (settings.debug()) {
            getLogger().info("ExcelTDGuard: restored " + player.getName()
                    + " (food=" + s.food() + ", flight action=" + action + ")");
        }
    }

    private void applyStrip(Player player, Snapshot s) {
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setFlySpeed(s.flySpeed());
    }

    private boolean hasKeepFlightPermission(Player player) {
        for (String perm : settings.keepFlightPermissions()) {
            if (player.hasPermission(perm)) return true;
        }
        return false;
    }

    /** The reconciling safety-net sweep (SCOPE section 3c). */
    private void sweep() {
        for (Player p : getServer().getOnlinePlayers()) {
            Snapshot s = store.get(p.getUniqueId());
            boolean inTD = isTD(p);
            TransitionLogic.SweepAction a = TransitionLogic.onSweep(
                    inTD, s != null, s != null && s.flightStripPending(), p.isOnGround());
            switch (a) {
                case SNAPSHOT_MISSED_ENTRY -> capture(p, true);
                case RESTORE_MISSED_EXIT -> restore(p);
                case APPLY_PENDING_STRIP -> {
                    // Re-decide at apply time: gamemode/permissions
                    // may have changed since the deferral.
                    String mode = p.getGameMode().name();
                    FlightDecision.Action d = FlightDecision.decide(
                            s, mode, hasKeepFlightPermission(p), true);
                    if (d == FlightDecision.Action.STRIP_NOW
                            || d == FlightDecision.Action.RESTORE_EXACT) {
                        if (d == FlightDecision.Action.STRIP_NOW) applyStrip(p, s);
                        else {
                            p.setFlySpeed(s.flySpeed());
                            p.setAllowFlight(s.allowFlight());
                            p.setFlying(s.allowFlight() && s.flying());
                        }
                    }
                    store.take(p.getUniqueId());
                }
                case NOOP -> { /* reconciled */ }
            }
            // 0.1.1: a missed session entry (teleport event bypassed)
            // still gets the entry flight guard - a flying, airborne
            // player in a session clone with a no-flight snapshot.
            // Re-read: the switch above may just have captured one.
            s = store.get(p.getUniqueId());
            if (s != null && kindOf(p.getWorld()) == WorldKind.SESSION
                    && p.isFlying() && !p.isOnGround()) {
                maybeStartEntryGuard(p);
            }
        }
    }

    /** Re-read config.yml and swap the settings snapshot whole. */
    public synchronized boolean reloadAll() {
        try {
            reloadConfig();
            settings = loadSettings();
            if (sweepTask != null) sweepTask.cancel();
            long period = settings.sweepPeriodTicks();
            sweepTask = getServer().getScheduler().runTaskTimer(this, this::sweep, period, period);
            return true;
        } catch (Throwable t) {
            getLogger().warning("ExcelTDGuard: config reload failed (" + t
                    + ") - keeping the previous settings");
            return false;
        }
    }

    private TDGuardSettings loadSettings() {
        List<String> names = getConfig().contains("td-worlds.names")
                ? getConfig().getStringList("td-worlds.names") : null;
        List<String> namePrefixes = getConfig().contains("td-worlds.name-prefixes")
                ? getConfig().getStringList("td-worlds.name-prefixes") : null;
        List<String> keys = getConfig().contains("td-worlds.keys")
                ? getConfig().getStringList("td-worlds.keys") : null;
        List<String> keyPrefixes = getConfig().contains("td-worlds.key-prefixes")
                ? getConfig().getStringList("td-worlds.key-prefixes") : null;
        List<String> keep = getConfig().contains("keep-flight-permissions")
                ? getConfig().getStringList("keep-flight-permissions") : null;
        Integer sweep = getConfig().contains("sweep-period-ticks")
                ? getConfig().getInt("sweep-period-ticks") : null;
        Integer age = getConfig().contains("snapshot-max-age-days")
                ? getConfig().getInt("snapshot-max-age-days") : null;
        Boolean debug = getConfig().contains("debug")
                ? getConfig().getBoolean("debug") : null;
        Integer guardTicks = getConfig().contains("entry-flight-guard-max-ticks")
                ? getConfig().getInt("entry-flight-guard-max-ticks") : null;
        return TDGuardSettings.of(
                names == null ? null : new ArrayList<>(names),
                namePrefixes == null ? null : new ArrayList<>(namePrefixes),
                keys == null ? null : new ArrayList<>(keys),
                keyPrefixes == null ? null : new ArrayList<>(keyPrefixes),
                keep == null ? null : new ArrayList<>(keep),
                sweep, age, debug, guardTicks);
    }
}
