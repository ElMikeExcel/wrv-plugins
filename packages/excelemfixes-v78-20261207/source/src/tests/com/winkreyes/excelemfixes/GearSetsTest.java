package com.winkreyes.excelemfixes;

import excelemfixes.gearsets.GearSetDefaults;
import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;

import java.util.List;

/** Plain-JVM suite for the gear-sets pure logic. */
public final class GearSetsTest {
    static int passed, failed;
    static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }
    static void eq(double a, double b, String label) { check(Math.abs(a - b) < 1e-9, label + " (" + a + " vs " + b + ")"); }

    public static void main(String[] args) {
        List<GearSetDef> all = GearSetDefaults.all();
        check(all.size() == 9, "9 sets registered");
        check(all.stream().filter(d -> d.id().startsWith("oasis-")).count() == 5, "all five Oasis sets at launch");
        check(all.stream().allMatch(GearSetDef::wellFormed), "every set well-formed (4 named pieces)");
        check(all.stream().filter(GearSetDef::enabled).allMatch(d ->
                GearSetMath.clampFraction(d.damageDealtFraction()) <= 0.05
             && GearSetMath.clampFraction(d.damageTakenReductionFraction()) <= 0.05), "margin cap 5% on every enabled set");

        GearSetDef eternity = all.stream().filter(d -> d.id().equals("eternity")).findFirst().orElseThrow();
        eq(eternity.damageDealtFraction(), 0.05, "Eternity trimmed to the margin (5%, not above)");

        List<String> worn = List.of("Hood of Eternity", "Vest of Eternity", "Leggings of Eternity", "Shoes of Eternity");
        check(GearSetMath.matchedPieces(eternity, worn) == 4, "4 of 4 matched");
        check(GearSetMath.fullSet(eternity, worn), "full set active at 4 of 4");
        check(!GearSetMath.fullSet(eternity, List.of("Hood of Eternity", "Vest of Eternity", "Leggings of Eternity", "Iron Boots")), "no bonus at 3 of 4");
        check(GearSetMath.fullSet(eternity, List.of("§6Hood of Eternity", "Vest of Eternity", "Leggings of Eternity", "Shoes of Eternity")), "colour-coded name still matches");
        eq(GearSetMath.boostedDamage(100.0, eternity), 105.0, "dealt +5%");
        eq(GearSetMath.reducedDamage(100.0, eternity), 100.0, "eternity has no taken reduction");
        GearSetDef guard = all.stream().filter(d -> d.id().equals("oasis-guard")).findFirst().orElseThrow();
        eq(GearSetMath.reducedDamage(100.0, guard), 95.0, "guard taken -5%");
        eq(GearSetMath.markedDamage(100.0, 0.05), 105.0, "mark +5%");
        eq(GearSetMath.clampFraction(0.50), 0.05, "config can never exceed the 5% margin cap");
        check(!GearSetMath.procReady(100, 150, 200), "proc gated inside cooldown");
        check(GearSetMath.procReady(100, 300, 200), "proc ready after cooldown");
        GearSetDef trick = all.stream().filter(d -> d.id().equals("tricksters")).findFirst().orElseThrow();
        check(trick.enabled(), "Trickster's ships ENABLED (v46 auto-register: activation is pack-gated at runtime, not a manual enable)");
        check(trick.pieceNames().equals(List.of("Trickster's Hood", "Prankster's Garb", "Mischief's Trousers", "Loki's Steps")),
                "Trickster's piece names verified from pack main-quest item files");
        GearSetDef trickInactive = excelemfixes.gearsets.PackState.withActive(trick, false);
        check(!GearSetMath.fullSet(trickInactive, trick.pieceNames()),
                "pack-inactive set never activates (auto-register gate holds the bonus off while Yggdrasil is unreleased)");
        check(GearSetMath.fullSet(trick, trick.pieceNames()),
                "shipped-enabled set activates once its pack gate is live");

        System.out.println("GearSetsTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
