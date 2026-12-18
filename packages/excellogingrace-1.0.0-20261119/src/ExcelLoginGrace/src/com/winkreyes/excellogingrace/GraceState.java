package com.winkreyes.excellogingrace;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Bukkit-free login-grace state machine (D132, Mike Nov 19, 2026).
 *
 * A player is graced from grant until now + duration. While graced,
 * incoming damage is blocked. Grace ends early on the player's first
 * move (block change) or first attack. All decisions here are pure
 * functions of (player, now) so the whole machine is unit-testable
 * on a plain JVM; the Bukkit listener only translates events into
 * these calls.
 *
 * Expiry is half-open: graced while now < expiry, not graced at
 * now == expiry. A grant while already graced restarts the window.
 */
public final class GraceState {

    public static final long DEFAULT_DURATION_MILLIS = 10_000L;

    private final long durationMillis;
    private final Map<UUID, Long> expiryByPlayer = new HashMap<>();

    public GraceState(long durationMillis) {
        if (durationMillis <= 0) {
            throw new IllegalArgumentException("durationMillis must be positive");
        }
        this.durationMillis = durationMillis;
    }

    public long durationMillis() {
        return durationMillis;
    }

    /** Grant (or restart) grace for a player at {@code nowMillis}. */
    public void grant(UUID playerId, long nowMillis) {
        expiryByPlayer.put(playerId, nowMillis + durationMillis);
    }

    /** True while the player is inside their grace window. Lazily
     * purges an expired entry. */
    public boolean isGraced(UUID playerId, long nowMillis) {
        Long expiry = expiryByPlayer.get(playerId);
        if (expiry == null) {
            return false;
        }
        if (nowMillis >= expiry) {
            expiryByPlayer.remove(playerId);
            return false;
        }
        return true;
    }

    /** Milliseconds of grace left, 0 when none or expired. */
    public long millisRemaining(UUID playerId, long nowMillis) {
        Long expiry = expiryByPlayer.get(playerId);
        if (expiry == null) {
            return 0;
        }
        long left = expiry - nowMillis;
        if (left <= 0) {
            expiryByPlayer.remove(playerId);
            return 0;
        }
        return left;
    }

    /** End grace unconditionally. Returns true if grace was held. */
    public boolean endGrace(UUID playerId) {
        return expiryByPlayer.remove(playerId) != null;
    }

    /** Drop the entry (quit / cleanup). Returns true if one existed. */
    public boolean clear(UUID playerId) {
        return expiryByPlayer.remove(playerId) != null;
    }

    /** Remove every entry whose window has passed. Returns how many
     * were purged. */
    public int purgeExpired(long nowMillis) {
        int purged = 0;
        Iterator<Map.Entry<UUID, Long>> it = expiryByPlayer.entrySet().iterator();
        while (it.hasNext()) {
            if (nowMillis >= it.next().getValue()) {
                it.remove();
                purged++;
            }
        }
        return purged;
    }

    public int size() {
        return expiryByPlayer.size();
    }

    /** Incoming damage to this player is blocked while graced. */
    public boolean damageBlocked(UUID victimId, long nowMillis) {
        return isGraced(victimId, nowMillis);
    }

    /**
     * A move ends grace only when the player actually changes blocks
     * (walking); looking around (yaw/pitch only) does not.
     * Returns true if grace ended.
     */
    public boolean onMove(UUID playerId, long nowMillis, boolean blockChanged) {
        if (!blockChanged) {
            return false;
        }
        return endIfActive(playerId, nowMillis);
    }

    /**
     * An attack ends grace (Nether precedent, D132 addendum: the
     * moment the player hits something they can take damage again).
     * The triggering attack itself is NOT blocked by this call — the
     * caller lets it land. Returns true if grace ended.
     */
    public boolean onAttack(UUID playerId, long nowMillis) {
        return endIfActive(playerId, nowMillis);
    }

    /** End grace only if the player is graced right now. */
    private boolean endIfActive(UUID playerId, long nowMillis) {
        if (!isGraced(playerId, nowMillis)) {
            return false;
        }
        expiryByPlayer.remove(playerId);
        return true;
    }
}
