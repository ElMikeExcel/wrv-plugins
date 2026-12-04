package excelemfixes.bedrockabilities;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The one-fire-per-tick arbiter (ExcelEMFixes v35,
 * bedrock-abilities): with four inputs ending at the same
 * fire path (the /abilities form, the sneak-chord, the
 * sneak-hold, the sigil, and now the hotbar swap), a single
 * physical click can be reported by more than one surface -
 * an interact event AND a damage event, or a swap click
 * while a chord window is open. The arbiter is the module's
 * single answer: per player, a fire is accepted only if no
 * fire was accepted for that player in the same tick; later
 * same-tick inputs are dropped. It sits inside the module's
 * fireAbility seam so every leg inherits it. Form taps are
 * human-speed and unaffected in practice.
 *
 * Pure logic over (player, tick) pairs - no Bukkit. The
 * seam supplies the server's current tick.
 */
public final class FireArbiter {

    private final Map<UUID, Long> lastAcceptedTick = new HashMap<>();

    /**
     * Records a fire attempt at a tick: true (and the tick is
     * remembered) when this is the player's first accepted
     * fire at that tick; false when one was already accepted.
     */
    public synchronized boolean accept(UUID player, long tick) {
        Long last = lastAcceptedTick.get(player);
        if (last != null && last == tick) {
            return false;
        }
        lastAcceptedTick.put(player, tick);
        return true;
    }

    /** Forgets a player (quit / disable), so the map cannot grow unbounded. */
    public synchronized void clear(UUID player) {
        lastAcceptedTick.remove(player);
    }

    /** Forgets everyone (module reload / disable). */
    public synchronized void clearAll() {
        lastAcceptedTick.clear();
    }
}
