package excelemfixes.gearsets;

import java.util.List;

/**
 * One gear set, as DATA (BRIEF gear-sets §6.4: set definitions are
 * config data, not code). A set is the 4 armour pieces of one
 * quest line; the bonus activates at 4 of 4 worn (§6.1). Pieces
 * are matched by their stripped display names, one per slot, in
 * HEAD / CHEST / LEGS / FEET order.
 *
 * Bonus types are BRIEF §6.2 types 1-2 ONLY: damage dealt /
 * damage taken modifiers (type 1) and on-hit proc effects
 * (type 2). There is deliberately NO cooldown or resource-cost
 * field anywhere in this type: the Nov 30, 2026 cooldown spike
 * DISPROVED that mechanic in EliteMobs 10.9.17 ACS (no cooldowns
 * exist, and no supported write path to resource cost, recovery,
 * or grants exists - re-verified Dec 1, 2026, gear-sets Leg 1).
 * The word for that mechanic must never appear in set lore.
 */
public record GearSetDef(
        String id,
        String displayName,
        boolean enabled,
        List<String> pieceNames,
        double damageDealtFraction,
        double damageTakenReductionFraction,
        ProcKind proc,
        double procAmount,
        int procDurationTicks,
        int procCooldownTicks,
        String themeLine) {

    public enum ProcKind { NONE, SPEED_BURST, HEAL_ECHO, DAMAGE_MARK }

    public GearSetDef {
        pieceNames = pieceNames == null ? List.of() : List.copyOf(pieceNames);
        proc = proc == null ? ProcKind.NONE : proc;
    }

    /** A definition is usable only with exactly 4 named pieces. */
    public boolean wellFormed() {
        return id != null && !id.isBlank()
                && pieceNames.size() == 4
                && pieceNames.stream().noneMatch(n -> n == null || n.isBlank());
    }
}
