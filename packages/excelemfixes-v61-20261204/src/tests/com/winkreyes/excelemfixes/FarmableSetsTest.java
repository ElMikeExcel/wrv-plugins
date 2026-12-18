package com.winkreyes.excelemfixes;

import excelemfixes.gearsets.FarmableGearSetDefaults;
import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;
import excelemfixes.gearsets.PackBindings;
import excelemfixes.gearsets.farmable.FarmableGrantDefaults;
import excelemfixes.gearsets.farmable.FarmableGrantDef;
import excelemfixes.gearsets.farmable.FarmableGrantPolicy;
import excelemfixes.gearsets.vault.VaultLedger;
import excelemfixes.gearsets.vault.VaultPolicy;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Plain-JVM suite for the farmable sets program (v50, Dec 3,
 * 2026): registry shape, variant matching, class-loot template
 * identity, unwired-slot grant policy, and the Vault ledger +
 * gates. Census facts pinned here come from the verified census
 * (farmable-census.json, 188 files re-read from pack YAML).
 */
public final class FarmableSetsTest {
    static int passed, failed;
    static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }

    public static void main(String[] args) {
        List<GearSetDef> all = FarmableGearSetDefaults.all();
        check(all.size() == 21, "21 farmable sets registered (17 fixed + 4 class-loot), got " + all.size());
        check(all.stream().allMatch(GearSetDef::wellFormed), "every farmable set well-formed");
        check(all.stream().allMatch(GearSetDef::farmable), "every def flagged farmable");
        check(all.stream().allMatch(d -> Math.abs(d.damageDealtFraction()) <= 0.05
                && Math.abs(d.damageTakenReductionFraction()) <= 0.05
                && (d.proc() != GearSetDef.ProcKind.DAMAGE_MARK || d.procAmount() <= 0.05)),
                "margin cap 5% on every farmable set");
        check(all.stream().filter(d -> !d.classLootFiles().isEmpty())
                .allMatch(d -> d.classLootFiles().size() == 4 && d.pieceItemFiles().size() == 4),
                "class-loot sets carry 4 template files");
        check(all.stream().filter(d -> d.classLootFiles().isEmpty())
                .allMatch(d -> d.pieceItemFiles().size() == 4),
                "fixed sets carry 4 item files for Vault/grant routing");

        // Every farmable set is bound for auto-register.
        for (GearSetDef def : all) {
            check(PackBindings.bySetId(PackBindings.all(), def.id()) != null,
                    "binding exists for " + def.id());
        }

        // Variant matching: any difficulty counts toward the slot.
        GearSetDef cursed = byId(all, "dark-cathedral-cursed");
        check(GearSetMath.fullSet(cursed, List.of(
                "Cursed Helmet [Normal]", "Cursed Chestplate [Hard]",
                "Cursed Leggings [Mythic]", "Cursed Boots")), "cursed variants all count");
        check(GearSetMath.baseName("[Normal] Frost Helm").equals("frost helm"),
                "prefix difficulty tag strips (Frost Palace format)");
        check(GearSetMath.baseName("『Mythic』 Frost Helm").equals("frost helm"),
                "full-width mythic prefix strips");
        check(!GearSetMath.fullSet(cursed, List.of(
                "Cursed Helmet [Normal]", "Cursed Chestplate [Hard]",
                "Cursed Leggings [Mythic]", "Iron Boots")), "no bonus at 3 of 4 farmable");

        // Census anomaly: the Quality Tinfoil boots file's authored
        // name is "Low Grade Tinfoil Shoes" - the def matches reality.
        GearSetDef tinfoil = byId(all, "invasion-quality-tinfoil");
        check(tinfoil.pieceNames().get(3).equals("Low Grade Tinfoil Shoes"),
                "tinfoil boots match the authored name in the Quality file");
        check(GearSetMath.fullSet(tinfoil, List.of(
                "Quality Tinfoil Hat", "Quality Tinfoil Chestpiece",
                "Quality Tinfoil Pants", "Low Grade Tinfoil Shoes")), "tinfoil completes");

        // Steamworks head and chest share one name - slots are positional.
        GearSetDef steam = byId(all, "steamworks-clkwrx702");
        check(GearSetMath.fullSet(steam, List.of(
                "Reinforced Netherite Plate [Hard]", "Reinforced Netherite Plate [Hard]",
                "Netherite Plate Pipes [Mythic]", "Melted Flamethrowers [Hard]")),
                "steamworks duplicate names match positionally");

        // Class-loot template identity (the spike): PDC filename match.
        GearSetDef tank = byId(all, "hallosseum-dullahan-tank");
        check(GearSetMath.templateMatches(
                "cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml",
                "cl_hallosseum_dullahan_tank_helmets_3d7979d5"), "template id tolerates missing .yml");
        check(GearSetMath.templateMatches(
                "cl_hallosseum_dullahan_tank_helmets_3d7979d5",
                "cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml"), "template id tolerates added .yml");
        check(!GearSetMath.templateMatches(
                "cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml",
                "cl_hallosseum_dullahan_dps_helmets_5cb5315c.yml"), "tank template does not match dps template");
        check(GearSetMath.fullSet(tank,
                List.of("generated name 1", "generated name 2", "generated name 3", "generated name 4"),
                List.of("cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml",
                        "cl_hallosseum_dullahan_tank_chestplates_20442f51.yml",
                        "cl_hallosseum_dullahan_tank_leggings_0fa73f31.yml",
                        "cl_hallosseum_dullahan_tank_boots_6dc00438.yml")),
                "class-loot set completes on template identity alone");
        check(!GearSetMath.fullSet(tank,
                List.of("Empty Saddle Crown", "Churchyard Bulwark", "Pallbearer Guards", "Iron Boots"),
                List.of("", "", "", "")), "class-loot set does not complete on a wrong 4th piece");

        // Unwired-slot grants.
        List<FarmableGrantDef> grants = FarmableGrantDefaults.all();
        check(grants.size() == 7, "7 unwired-slot grant defs, got " + grants.size());
        check(grants.stream().allMatch(FarmableGrantDef::wellFormed), "every grant def well-formed (slots partition)");
        FarmableGrantDef gift = grants.stream().filter(g -> g.setId().equals("bone-monastery-himiko-gift"))
                .findFirst().orElseThrow();
        GearSetDef giftDef = byId(all, "bone-monastery-himiko-gift");
        check(FarmableGrantPolicy.dueSlots(giftDef, gift,
                List.of("Himikos Gift [Hard]", "Charred Leggings [Mythic]"), Set.of())
                .equals(List.of(0, 3)), "gift: wired farmed -> helmet + boots due");
        check(FarmableGrantPolicy.dueSlots(giftDef, gift,
                List.of("Himikos Gift [Hard]"), Set.of()).isEmpty(),
                "gift: wired incomplete -> nothing due");
        check(FarmableGrantPolicy.dueSlots(giftDef, gift,
                List.of("Himikos Gift", "Charred Leggings"), Set.of(0)).equals(List.of(3)),
                "gift: granted helmet is never granted twice");

        // The Vault ledger: banking, spending, no negatives, persistence.
        VaultLedger ledger = new VaultLedger();
        UUID p = UUID.randomUUID();
        for (int i = 0; i < 29; i++) ledger.recordKill(p, "charlemagne");
        check(ledger.banked(p, "charlemagne") == 29, "29 kills banked");
        check(!ledger.spend(p, "charlemagne", VaultPolicy.PICK_COST), "spend refused at 29");
        ledger.recordKill(p, "charlemagne");
        check(ledger.spend(p, "charlemagne", VaultPolicy.PICK_COST), "spend lands at 30");
        check(ledger.banked(p, "charlemagne") == 0, "bank is 0 after the pick");
        for (int i = 0; i < 45; i++) ledger.recordKill(p, "charlemagne");
        VaultLedger restored = VaultLedger.parse(ledger.serialize());
        check(restored.banked(p, "charlemagne") == 45, "bank survives serialize/parse (never expires)");
        check(VaultLedger.parse("garbage\nlines\tonly\t2\n").totalBanked() == 0,
                "malformed ledger lines are skipped, not fatal");

        // The Vault gates.
        check(VaultPolicy.isVaultDay(DayOfWeek.WEDNESDAY) && VaultPolicy.isVaultDay(DayOfWeek.SUNDAY)
                && !VaultPolicy.isVaultDay(DayOfWeek.THURSDAY), "Vault days are Wednesday + Sunday");
        check(VaultPolicy.gate(true, true, 30, List.of(2)) == VaultPolicy.Gate.OPEN, "gate opens Wed at 30 with a missing piece");
        check(VaultPolicy.gate(false, true, 30, List.of(2)) == VaultPolicy.Gate.NOT_VAULT_DAY, "gate closed Thursday");
        check(VaultPolicy.gate(true, true, 29, List.of(2)) == VaultPolicy.Gate.NOT_ENOUGH_KILLS, "gate closed at 29 kills");
        check(VaultPolicy.gate(true, true, 60, List.of()) == VaultPolicy.Gate.SET_COMPLETE, "gate closed when nothing is missing");
        check(VaultPolicy.gate(true, false, 60, List.of(2)) == VaultPolicy.Gate.SET_INACTIVE, "gate closed while the pack is unreleased");
        check(VaultPolicy.missingSlots(cursed, List.of("Cursed Helmet [Mythic]", "Cursed Boots"))
                .equals(List.of(1, 2)), "missing slots computed across variants");

        System.out.println("FarmableSetsTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    static GearSetDef byId(List<GearSetDef> all, String id) {
        return all.stream().filter(d -> d.id().equals(id)).findFirst().orElseThrow();
    }
}
