package excelemfixes.bedrockabilities;

import java.util.ArrayList;
import java.util.List;

/**
 * The swap store for one player (ExcelEMFixes v35,
 * bedrock-abilities): while the player is SWAPPED, this
 * vault is the ONLY place their real hotbar slot 1-3 items
 * exist - the hotbar itself holds icon stacks. The vault
 * holds deep clones (the seam clones on the way in and on
 * the way out; the vault never shares a reference with an
 * inventory, because a shared reference is how stored
 * items get mutated by later play).
 *
 * Pure bookkeeping over an opaque item handle, generic so
 * the whole store/restore decision table is unit-testable
 * without Bukkit. A null handle means an empty slot - an
 * empty slot is stored as faithfully as a full one, so a
 * restore returns the same empties (no phantom items).
 *
 * Contents:
 *  - originals[3]: the exact stacks that were in slots 1-3
 *    at engage time.
 *  - overflow: real stacks that belong to the player but
 *    cannot go back into slots 1-3 during a restore -
 *    only producible by the validation sweep finding an
 *    intruder stack in an icon slot. Empty in normal play.
 *
 * Restore is a single decision ({@link #planRestore})
 * that hands the seam everything it must write and
 * empties the vault in the same step, so a restore can
 * never be half-applied by the bookkeeping: restore
 * twice and the second plan is empty - restore is
 * idempotent, which is what makes the persisted-record
 * recovery safe after a clean disengage.
 */
public final class SwapVault<T> {

    private final List<T> originals = new ArrayList<>(SwapSlots.SLOT_COUNT);
    private final List<T> overflow = new ArrayList<>();
    private boolean engaged;
    private long engagedAtTick;
    private int formatVersion = 1;

    public SwapVault() {
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            originals.add(null);
        }
    }

    /** True while this vault holds a player's stored items. */
    public boolean isEngaged() {
        return engaged;
    }

    /** Stores the three slot stacks at engage time. Refuses a double store. */
    public boolean store(T slot0, T slot1, T slot2, long atTick) {
        if (engaged) {
            return false;
        }
        originals.set(0, slot0);
        originals.set(1, slot1);
        originals.set(2, slot2);
        overflow.clear();
        engagedAtTick = atTick;
        engaged = true;
        return true;
    }

    /** Rehydrates a vault from its persisted copy (crash recovery). */
    public void load(List<T> storedOriginals, List<T> storedOverflow,
                     long atTick, int version) {
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            originals.set(i, storedOriginals != null && i < storedOriginals.size()
                    ? storedOriginals.get(i) : null);
        }
        overflow.clear();
        if (storedOverflow != null) {
            overflow.addAll(storedOverflow);
        }
        engagedAtTick = atTick;
        formatVersion = version;
        engaged = true;
    }

    /** Adds a real stack the sweep rescued from an icon slot. */
    public void addOverflow(T stack) {
        if (stack != null) {
            overflow.add(stack);
        }
    }

    /** The stored stack for a swap position, or null (empty / not engaged). */
    public T originalAt(int index) {
        if (!engaged || index < 0 || index >= SwapSlots.SLOT_COUNT) {
            return null;
        }
        return originals.get(index);
    }

    /** Snapshot of the originals (size 3, nulls = empty slots). */
    public List<T> originals() {
        return new ArrayList<>(originals);
    }

    /** Snapshot of the overflow list, in rescue order. */
    public List<T> overflow() {
        return new ArrayList<>(overflow);
    }

    public long engagedAtTick() {
        return engagedAtTick;
    }

    public int formatVersion() {
        return formatVersion;
    }

    /**
     * The restore decision: the stacks that go back into
     * slots 1-3 (originals, position for position) and the
     * stacks that go to the main inventory (overflow, in
     * order). Empties the vault. A second call returns an
     * empty plan - the idempotence the join recovery and
     * the stale-record case rely on.
     */
    public RestorePlan<T> planRestore() {
        if (!engaged) {
            return new RestorePlan<>(emptyOriginals(), List.of());
        }
        List<T> slots = new ArrayList<>(originals);
        List<T> rest = new ArrayList<>(overflow);
        clear();
        return new RestorePlan<>(slots, rest);
    }

    /** Drops everything without restoring (death: the drops carry the items). */
    public void clear() {
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            originals.set(i, null);
        }
        overflow.clear();
        engaged = false;
    }

    private List<T> emptyOriginals() {
        List<T> empty = new ArrayList<>(SwapSlots.SLOT_COUNT);
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            empty.add(null);
        }
        return empty;
    }

    /** What a restore writes: slot stacks for positions 0-2, then overflow. */
    public record RestorePlan<T>(List<T> slotStacks, List<T> overflowStacks) {}
}
