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
        String themeLine,
        boolean farmable,
        String bossName,
        List<String> pieceItemFiles,
        List<String> classLootFiles) {

    public enum ProcKind { NONE, SPEED_BURST, HEAL_ECHO, DAMAGE_MARK }

    public GearSetDef {
        pieceNames = pieceNames == null ? List.of() : List.copyOf(pieceNames);
        proc = proc == null ? ProcKind.NONE : proc;
        bossName = bossName == null ? "" : bossName;
        pieceItemFiles = pieceItemFiles == null ? List.of() : List.copyOf(pieceItemFiles);
        classLootFiles = classLootFiles == null ? List.of() : List.copyOf(classLootFiles);
    }

    /**
     * Farmable shape without class-loot identity: pieceItemFiles
     * are the EliteMobs custom-item filenames of the 4 pieces in
     * HEAD/CHEST/LEGS/FEET order (the NORMAL difficulty variant
     * where variants exist) - they are what the Vault and the
     * unwired-slot grants route through the rewards chest.
     * classLootFiles is empty for fixed-stat families.
     */
    public GearSetDef(String id, String displayName, boolean enabled,
                      List<String> pieceNames,
                      double damageDealtFraction, double damageTakenReductionFraction,
                      ProcKind proc, double procAmount, int procDurationTicks,
                      int procCooldownTicks, String themeLine,
                      boolean farmable, String bossName, List<String> pieceItemFiles) {
        this(id, displayName, enabled, pieceNames, damageDealtFraction,
                damageTakenReductionFraction, proc, procAmount, procDurationTicks,
                procCooldownTicks, themeLine, farmable, bossName, pieceItemFiles, List.of());
    }

    /**
     * Pre-farmable shape (quest-line sets): farmable=false and no
     * Vault boss. Farmable sets (Dec 3, 2026 program) carry
     * farmable=true and the name of the boss whose kills bank
     * Vault credit for the set; pieces come only from that boss's
     * drops (plus the unwired-slot grants and the Vault), never
     * from milestone grants or a retroactive sweep.
     */
    public GearSetDef(String id, String displayName, boolean enabled,
                      List<String> pieceNames,
                      double damageDealtFraction, double damageTakenReductionFraction,
                      ProcKind proc, double procAmount, int procDurationTicks,
                      int procCooldownTicks, String themeLine) {
        this(id, displayName, enabled, pieceNames, damageDealtFraction,
                damageTakenReductionFraction, proc, procAmount, procDurationTicks,
                procCooldownTicks, themeLine, false, "", List.of(), List.of());
    }

    /** A definition is usable only with exactly 4 named pieces. */
    public boolean wellFormed() {
        return id != null && !id.isBlank()
                && pieceNames.size() == 4
                && pieceNames.stream().noneMatch(n -> n == null || n.isBlank());
    }
}
