package com.winkreyes.tapdetails;

/**
 * Pure chest-tap state machine (no Bukkit), unit-tested directly.
 * One armed slot per open chest view:
 *   tap(slot,item) with nothing armed        -> ARM  (caller cancels, shows details)
 *   tap(same slot, same item, within timeout) -> PASS (caller lets the click through)
 *   tap(different slot or different item)     -> ARM  (re-arm on the new slot)
 *   tap after timeout                         -> ARM  (expired arm never passes)
 * close() / clear() disarm. An ARM result must NEVER take/select anything.
 */
public final class ChestTapState {

    public enum Result { ARM, PASS }

    private final long timeoutMillis;
    private int armedSlot = -1;
    private String armedKey = null;
    private long armedAtMillis = 0L;

    public ChestTapState(long timeoutMillis) {
        if (timeoutMillis <= 0) throw new IllegalArgumentException("timeout must be > 0");
        this.timeoutMillis = timeoutMillis;
    }

    public synchronized Result tap(int slot, String itemKey, long nowMillis) {
        if (armedSlot == slot && armedKey != null && armedKey.equals(itemKey)
                && nowMillis - armedAtMillis <= timeoutMillis) {
            clear();
            return Result.PASS;
        }
        armedSlot = slot;
        armedKey = itemKey;
        armedAtMillis = nowMillis;
        return Result.ARM;
    }

    public synchronized boolean isArmed(long nowMillis) {
        if (armedSlot < 0) return false;
        if (nowMillis - armedAtMillis > timeoutMillis) { clear(); return false; }
        return true;
    }

    public synchronized int armedSlot() { return armedSlot; }
    public synchronized String armedKey() { return armedKey; }
    public synchronized long timeoutMillis() { return timeoutMillis; }

    public synchronized void clear() {
        armedSlot = -1;
        armedKey = null;
        armedAtMillis = 0L;
    }
}
