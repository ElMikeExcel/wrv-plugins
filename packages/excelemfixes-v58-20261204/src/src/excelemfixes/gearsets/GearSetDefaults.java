package excelemfixes.gearsets;

import excelemfixes.gearsets.GearSetDef.ProcKind;

import java.util.List;

/**
 * The shipped set registry (fallback when config carries no
 * sets section; config overrides by set id). Quest-line sets
 * ONLY (BRIEF §9 Q1, Mike Nov 30, 2026): dropped families from
 * sanctums/events never get set bonuses.
 *
 * Piece display names are read from the actual pack item files
 * (gearsets inventory, Nov 30, 2026) for Eternity, the five
 * Oasis sets, and Pontis Mille. Kingdom Miner's names come from
 * BRIEF §3.1's file-level description (verified Dec 1, 2026:
 * dps helmet/chest/leggings + tank boots, all diamond, slots
 * HEAD/CHEST/LEGS/FEET by material). Trickster's (Yggdrasil)
 * piece names + slots were verified Dec 1, 2026 from the pack's
 * main-quest item files (Trickster's Hood / Prankster's Garb /
 * Mischief's Trousers / Loki's Steps, all diamond Prot 5).
 *
 * AUTO-REGISTER (v46, Dec 1, 2026 - Mike's direction, 1:07 PM
 * CT): every set here ships ENABLED, Trickster's included. The
 * enabled flag now means "ship this definition"; whether the set
 * is ACTIVE is decided at runtime by its pack's live state
 * (PackBindings / PackState) - a set whose pack is unreleased
 * stays inactive, and registers itself the moment the pack goes
 * live. There is no manual enable step in any release pass.
 *
 * Eternity is TRIMMED TO THE MARGIN (§9 Q5): its bonus is the
 * same +5% cap as every other set, not a bigger number for
 * being the capstone. MagmaGuy's pack files are untouched.
 */
public final class GearSetDefaults {

    private GearSetDefaults() {}

    public static List<GearSetDef> all() {
        return List.of(
                new GearSetDef("eternity", "of Eternity", true,
                        List.of("Hood of Eternity", "Vest of Eternity",
                                "Leggings of Eternity", "Shoes of Eternity"),
                        0.05, 0.0, ProcKind.HEAL_ECHO, 1.0, 0, 200,
                        "Full set: your hits land harder, and your strikes echo with healing."),
                new GearSetDef("oasis-sand", "Sand (The Oasis)", true,
                        List.of("Sand Helmet", "Sand Chestplate",
                                "Sand Leggings", "Sand Boots"),
                        0.03, 0.03, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: desert swiftness - bursts of speed as you strike."),
                new GearSetDef("oasis-desert", "Desert (The Oasis)", true,
                        List.of("Desert Helmet", "Desert Chestplate",
                                "Desert Leggings", "Desert Boots"),
                        0.04, 0.04, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: desert swiftness - bursts of speed as you strike."),
                new GearSetDef("oasis-guard", "Guard (The Oasis)", true,
                        List.of("Guard Helmet", "Guard Chestplate",
                                "Guard Leggings", "Guard Boots"),
                        0.03, 0.05, ProcKind.HEAL_ECHO, 1.0, 0, 240,
                        "Full set: a guard's resolve - your strikes echo with healing."),
                new GearSetDef("oasis-military", "Military (The Oasis)", true,
                        List.of("Military Helmet", "Military Armor",
                                "Military Leggings", "Military Boots"),
                        0.05, 0.03, ProcKind.DAMAGE_MARK, 0.05, 100, 200,
                        "Full set: your strikes mark targets, and marked targets take extra damage."),
                new GearSetDef("oasis-zanerun", "Zanerun (The Oasis)", true,
                        List.of("Zanerun Helm", "Zanerun Armor",
                                "Zanerun Leggings", "Zanerun Walkers"),
                        0.04, 0.04, ProcKind.SPEED_BURST, 1.0, 80, 260,
                        "Full set: Zanerun swiftness - longer bursts of speed as you strike."),
                new GearSetDef("pontis-mille", "Pontis Mille (Primis)", true,
                        List.of("Pontis Mille Helm", "Pontis Mille Chestplate",
                                "Pontis Mille Leggings", "Pontis Mille Boots"),
                        0.03, 0.03, ProcKind.HEAL_ECHO, 0.5, 0, 300,
                        "Full set: the bridge legion's endurance - your strikes echo with healing."),
                new GearSetDef("kingdom-miners", "Kingdom Miner's (Goblin Kingdom)", true,
                        List.of("Claim-Jumper's Lampguard", "Vein-Chaser's Vest",
                                "Tunnel Dispute Trousers", "Deep-Shift Boots"),
                        0.03, 0.03, ProcKind.DAMAGE_MARK, 0.05, 100, 240,
                        "Full set: your strikes mark targets, and marked targets take extra damage."),
                new GearSetDef("tricksters", "Trickster's (Yggdrasil)", true,
                        List.of("Trickster's Hood", "Prankster's Garb", "Mischief's Trousers", "Loki's Steps"),
                        0.04, 0.04, ProcKind.SPEED_BURST, 1.0, 60, 300,
                        "Full set: the trickster's pace - bursts of speed as you strike.")
        );
    }
}
