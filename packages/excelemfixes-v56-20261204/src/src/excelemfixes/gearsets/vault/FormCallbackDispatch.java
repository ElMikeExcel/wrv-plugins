package excelemfixes.gearsets.vault;

import java.util.function.Consumer;

/**
 * Main-thread dispatch for async callbacks
 * (Finding F2 fix, v52, Dec 3, 2026).
 *
 * Geyser delivers form responses on its async NetherNet player
 * thread. Everything a Vault form callback reaches is Bukkit
 * main-thread-only API: Player.closeInventory() (fires
 * InventoryCloseEvent synchronously-only), Player.openInventory(),
 * Bukkit.createInventory(), inventory reads in missingSlots(),
 * Player.sendMessage(), and ClaimRouter's
 * Bukkit.dispatchCommand(). Running any of them off-thread throws
 * or corrupts state - F2 was closeInventory() throwing
 * IllegalStateException, aborting pick() before ClaimRouter.
 *
 * This pure seam decides the hop so it is unit-testable without a
 * server: on the primary thread the task runs inline; off the
 * primary thread the task is handed to the scheduler exactly
 * once and does NOT run inline.
 */
public final class FormCallbackDispatch {

    private FormCallbackDispatch() {}

    /**
     * Run {@code task} on the main thread.
     *
     * @param primaryThread true when the caller is already on the
     *                      Bukkit primary thread
     * @param scheduleMain  the scheduler hop (Bukkit runTask);
     *                      invoked exactly once when off-thread
     * @param task          the callback body
     * @return true if the task ran inline, false if it was scheduled
     */
    public static boolean dispatch(boolean primaryThread,
                                   Consumer<Runnable> scheduleMain,
                                   Runnable task) {
        if (primaryThread) {
            task.run();
            return true;
        }
        scheduleMain.accept(task);
        return false;
    }
}
