package excelemfixes.gearsets.farmable;

import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Pure unwired-slot grant decisions (no Bukkit): a grant slot is
 * DUE when the player owns every wired slot of the set (by piece
 * name, any difficulty variant) and the slot has not already
 * been granted (the service's ledger answers that part).
 */
public final class FarmableGrantPolicy {

    private FarmableGrantPolicy() {}

    /** True when every wired slot of the def is owned (by name). */
    public static boolean wiredComplete(GearSetDef def, FarmableGrantDef grant,
                                        Collection<String> ownedNames) {
        if (def == null || grant == null || !grant.wellFormed()) return false;
        List<String> owned = ownedNames == null ? List.of() : new ArrayList<>(ownedNames);
        for (int slot : grant.wiredSlots()) {
            boolean has = false;
            for (String name : owned) {
                if (GearSetMath.slotMatches(def, slot, name)) { has = true; break; }
            }
            if (!has) return false;
        }
        return true;
    }

    /** Grant slots due for this player: wired complete + not yet granted. */
    public static List<Integer> dueSlots(GearSetDef def, FarmableGrantDef grant,
                                         Collection<String> ownedNames,
                                         Set<Integer> alreadyGranted) {
        if (!wiredComplete(def, grant, ownedNames)) return List.of();
        List<Integer> due = new ArrayList<>();
        for (int slot : grant.grantSlots()) {
            if (alreadyGranted == null || !alreadyGranted.contains(slot)) due.add(slot);
        }
        return due;
    }
}
