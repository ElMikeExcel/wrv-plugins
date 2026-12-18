package excelemfixes.gearsets.vault;

/**
 * The Vault CONFIRM step (v53, Mike's direct Dec 3, 2026): pure
 * flow state for one player's pending Vault pick - no Bukkit.
 *
 * Clicking a piece in the piece view only BEGINS a pending pick
 * and opens the confirm chest screen. NOTHING spends or delivers
 * until the player clicks Confirm on that screen: confirm()
 * releases the pending pick exactly once (the caller then runs
 * the pick, whose spend happens only on a verified claim
 * landing). Back/Cancel calls cancel(), which clears the pending
 * pick so a later confirm() finds nothing - Back spends nothing,
 * ever. A second confirm() also finds nothing (no double spend).
 *
 * The confirm screen layout (27-slot chest):
 * slot 11 = Confirm, slot 13 = the piece's real stack (display
 * only), slot 15 = Back/Cancel.
 */
public final class VaultConfirmFlow {

    public static final int CONFIRM_SLOT = 11;
    public static final int DISPLAY_SLOT = 13;
    public static final int BACK_SLOT = 15;

    /** What a click on the confirm screen means. */
    public enum SlotAction { CONFIRM, BACK, IGNORE }

    /** One pending pick: the set + armour slot the player tapped. */
    public record PendingPick(String setId, int slot, String pieceName) {}

    private PendingPick pending;

    /** Begin (or replace) the pending pick. Spends nothing. */
    public void begin(PendingPick pick) { pending = pick; }

    /** The pending pick awaiting confirmation, or null. */
    public PendingPick pending() { return pending; }

    public boolean hasPending() { return pending != null; }

    /** Clear any pending pick without spending (Back / re-open). */
    public void clear() { pending = null; }

    /**
     * Release the pending pick for spending: returns it exactly
     * once and clears it. Null when nothing is pending (no pick
     * was begun, it was cancelled, or it was already confirmed).
     */
    public PendingPick confirm() {
        PendingPick p = pending;
        pending = null;
        return p;
    }

    /**
     * Cancel the pending pick (Back): returns what was cancelled
     * for logging and clears it. The caller must NOT spend or
     * deliver for a cancelled pick.
     */
    public PendingPick cancel() {
        PendingPick p = pending;
        pending = null;
        return p;
    }

    /** Map a raw confirm-screen slot to its action. */
    public static SlotAction actionForSlot(int rawSlot) {
        if (rawSlot == CONFIRM_SLOT) return SlotAction.CONFIRM;
        if (rawSlot == BACK_SLOT) return SlotAction.BACK;
        return SlotAction.IGNORE;
    }

    /** The confirm line naming the piece and the spend. */
    public static String confirmText(String pieceName, String bossName) {
        return pieceName + " - spends " + VaultPolicy.PICK_COST
                + " banked " + bossName + " kills";
    }
}
