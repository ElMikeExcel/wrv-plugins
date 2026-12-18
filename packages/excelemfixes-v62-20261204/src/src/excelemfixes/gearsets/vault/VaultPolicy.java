package excelemfixes.gearsets.vault;

import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * THE VAULT rules (Mike's design, Dec 3, 2026, DECISIONS.md #5) -
 * pure decisions, no Bukkit:
 *
 * - Kills bank per boss per player (VaultLedger); they never
 *   expire and are never spent by anything but a pick.
 * - On WEDNESDAY and SUNDAY only, a player with at least
 *   PICK_COST banked kills of a boss who is still missing a
 *   piece of that boss's farmable set may open the boss's
 *   selection box and pick ONE missing piece.
 * - A pick spends PICK_COST kills and routes the piece through
 *   the rewards chest (never a direct give).
 * - "Missing" is judged against everything the player holds:
 *   worn armour, inventory, and pieces already waiting in their
 *   rewards chest claims are passed in as ownedNames by the
 *   service (claims are counted by the service's claim read-back,
 *   which reports piece names it can prove).
 */
public final class VaultPolicy {

    /** Banked kills one Vault pick costs (Mike, Dec 3, 2026). */
    public static final int PICK_COST = 30;

    private VaultPolicy() {}

    /** The Vault opens on Wednesday and Sunday (server-local days). */
    public static boolean isVaultDay(DayOfWeek day) {
        return day == DayOfWeek.WEDNESDAY || day == DayOfWeek.SUNDAY;
    }

    /** Slot indexes (0=HEAD..3=FEET) of a set the player does not own. */
    public static List<Integer> missingSlots(GearSetDef def, Collection<String> ownedNames) {
        List<Integer> missing = new ArrayList<>();
        if (def == null || !def.wellFormed()) return missing;
        List<String> owned = ownedNames == null ? List.of() : new ArrayList<>(ownedNames);
        for (int slot = 0; slot < 4; slot++) {
            boolean has = false;
            for (String name : owned) {
                if (GearSetMath.slotMatches(def, slot, name)) { has = true; break; }
            }
            if (!has) missing.add(slot);
        }
        return missing;
    }

    /** Why a boss's selection box will or will not open for a player. */
    public enum Gate { OPEN, NOT_VAULT_DAY, SET_INACTIVE, NOT_ENOUGH_KILLS, SET_COMPLETE }

    /**
     * The gate verdict for one player + one farmable set.
     * setActive is the module's auto-register verdict for the set
     * (its pack must be released for its Vault to open).
     */
    public static Gate gate(boolean vaultDay, boolean setActive, int bankedKills,
                            List<Integer> missingSlots) {
        if (!setActive) return Gate.SET_INACTIVE;
        if (missingSlots == null || missingSlots.isEmpty()) return Gate.SET_COMPLETE;
        if (bankedKills < PICK_COST) return Gate.NOT_ENOUGH_KILLS;
        if (!vaultDay) return Gate.NOT_VAULT_DAY;
        return Gate.OPEN;
    }
}
