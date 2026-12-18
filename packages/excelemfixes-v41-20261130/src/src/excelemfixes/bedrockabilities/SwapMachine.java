package excelemfixes.bedrockabilities;

/**
 * The per-player hotbar-swap state machine (ExcelEMFixes
 * v35, bedrock-abilities): two states, NORMAL and SWAPPED,
 * and no third state, no partial swap. Every transition
 * the design enumerates runs through here as a pure
 * decision; the Bukkit seam (SwapManager) is the only
 * code allowed to write hotbar slots 1-3 or the store,
 * and it executes exactly what this machine decides.
 * If any check fails mid-transition the machine aborts to
 * NORMAL - the failure direction is always "player keeps
 * their items, feature turns off," never the reverse.
 *
 * Engage legality (design section 5.2) is computed by the
 * seam from live facts and handed in as an
 * {@link EngageCheck}; the machine owns the decision and
 * the refusal wording key. Engage deliberately does NOT
 * check the held item, the weapon, the world (EliteMobs
 * gates ability USE by world at fire time) or the
 * platform (Java and Bedrock identical). One content
 * check was added in v37: a Magic wand in slots 1-3
 * refuses the engage (WAND_IN_SWAP_SLOTS), because a
 * vaulted bound wand is invisible to ExcelMagicGate's
 * wand-loss net, which reads it as lost and re-issues a
 * duplicate - the swap never vaults a wand.
 *
 * No Bukkit types, no EliteMobs types: inputs in,
 * {@link Outcome} out.
 */
public final class SwapMachine {

    public enum State { NORMAL, SWAPPED }

    /** The seam's live legality facts for an engage attempt. */
    public enum EngageCheck {
        OK,
        LEG_OFF,
        NO_CLASS,
        WRONG_GAMEMODE,
        DEAD_OR_DOWNED,
        STUCK_VAULT,
        WAND_IN_SWAP_SLOTS
    }

    public enum Action {
        /** Nothing happens. */
        NONE,
        /** Engage: build + persist the vault, then place the icons. */
        ENGAGE,
        /** Refuse the engage; Outcome.reason carries the wording key. */
        REFUSE,
        /** Fire Outcome.slot through the module's gateway path. */
        FIRE,
        /** Restore the vault into the hotbar and return to NORMAL. */
        RESTORE,
        /** Death without keepInventory: the real items go to the drops. */
        RESTORE_TO_DROPS,
        /** Death with keepInventory: keep the vault; restore on respawn. */
        KEEP_THROUGH_DEATH
    }

    /** Player-readable refusal lines, one per legality failure. */
    public static String refusalLine(EngageCheck check) {
        return switch (check) {
            case OK -> null;
            case LEG_OFF -> "Hotbar swap is off on this server.";
            case NO_CLASS -> "Pick a class first - hotbar swap shows your class abilities.";
            case WRONG_GAMEMODE -> "Hotbar swap is not available in creative or spectator mode.";
            case DEAD_OR_DOWNED -> "You can't turn on hotbar swap right now.";
            case STUCK_VAULT -> "Your stored items need attention first - try again in a moment.";
            case WAND_IN_SWAP_SLOTS -> "Move your wand to slots 4-9 first - hotbar swap can't hold it in slots 1-3.";
        };
    }

    /** A machine decision: an action, the slot to fire (FIRE only), the check (REFUSE only). */
    public record Outcome(Action action, BridgeSlot slot, EngageCheck check) {
        static Outcome none() { return new Outcome(Action.NONE, null, null); }
        static Outcome of(Action action) { return new Outcome(action, null, null); }
    }

    private State state = State.NORMAL;
    private boolean diedWithKeepInventory;

    public State state() {
        return state;
    }

    public boolean isSwapped() {
        return state == State.SWAPPED;
    }

    /** A toggle: engage when NORMAL, restore when SWAPPED. */
    public Outcome toggle(EngageCheck check) {
        if (state == State.SWAPPED) {
            state = State.NORMAL;
            return Outcome.of(Action.RESTORE);
        }
        return engage(check);
    }

    /** An explicit engage request (the form row / "swap on"). */
    public Outcome engage(EngageCheck check) {
        if (state == State.SWAPPED) {
            return Outcome.none();
        }
        if (check != EngageCheck.OK) {
            return new Outcome(Action.REFUSE, null, check);
        }
        state = State.SWAPPED;
        diedWithKeepInventory = false;
        return Outcome.of(Action.ENGAGE);
    }

    /** An explicit disengage request ("swap off"). */
    public Outcome disengage() {
        if (state != State.SWAPPED) {
            return Outcome.none();
        }
        state = State.NORMAL;
        return Outcome.of(Action.RESTORE);
    }

    /**
     * An attack click with heldSlot (a Bukkit inventory slot)
     * in hand. Fires only while SWAPPED and the held slot is
     * one of the three ability slots; anything else is
     * ordinary play and the machine stays out of the way.
     */
    public Outcome fireAttack(int heldSlot) {
        return fire(heldSlot);
    }

    /** A use click; the seam only routes it here when fire-on-use-click is on. */
    public Outcome fireUse(int heldSlot) {
        return fire(heldSlot);
    }

    private Outcome fire(int heldSlot) {
        if (state != State.SWAPPED || !SwapSlots.isSwapSlot(heldSlot)) {
            return Outcome.none();
        }
        BridgeSlot slot = SwapSlots.slotAt(heldSlot);
        return slot == null ? Outcome.none() : new Outcome(Action.FIRE, slot, null);
    }

    /** Death: which branch of the death handling applies. */
    public Outcome death(boolean keepInventory) {
        if (state != State.SWAPPED) {
            return Outcome.none();
        }
        if (keepInventory) {
            diedWithKeepInventory = true;
            return Outcome.of(Action.KEEP_THROUGH_DEATH);
        }
        state = State.NORMAL;
        return Outcome.of(Action.RESTORE_TO_DROPS);
    }

    /** Respawn after a keepInventory death: write the originals back. */
    public Outcome respawn() {
        if (state == State.SWAPPED && diedWithKeepInventory) {
            diedWithKeepInventory = false;
            state = State.NORMAL;
            return Outcome.of(Action.RESTORE);
        }
        return Outcome.none();
    }

    /** Every plain restore trigger (R1/R2/R4/R5/R6/R7/R8) lands here. */
    public Outcome restore() {
        if (state != State.SWAPPED) {
            return Outcome.none();
        }
        state = State.NORMAL;
        diedWithKeepInventory = false;
        return Outcome.of(Action.RESTORE);
    }

    /** Drops all state without a restore (the player is gone / the layer is rebuilt). */
    public void reset() {
        state = State.NORMAL;
        diedWithKeepInventory = false;
    }
}
