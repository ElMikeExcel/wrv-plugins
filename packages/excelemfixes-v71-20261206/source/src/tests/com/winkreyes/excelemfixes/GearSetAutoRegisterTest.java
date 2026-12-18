package com.winkreyes.excelemfixes;

import excelemfixes.gearsets.FarmableGearSetDefaults;
import excelemfixes.gearsets.GearSetDefaults;
import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;
import excelemfixes.gearsets.PackBinding;
import excelemfixes.gearsets.PackBindings;
import excelemfixes.gearsets.PackState;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plain-JVM suite for the v46 auto-register pure logic
 * (PackState / PackBindings): pack liveness is ExcelExpansions
 * released OR the pack descriptor enabled; bound sets activate
 * only while live; milestone spacing uses the loaded line.
 */
public final class GearSetAutoRegisterTest {
    static int passed, failed;
    static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }

    public static void main(String[] args) {
        // --- bindings registry ---
        List<PackBinding> bindings = PackBindings.all();
        check(bindings.size() == 34, "34 pack bindings (9 quest-line + 25 farmable, v50 + GAP-5)");
        check(bindings.stream().allMatch(PackBinding::wellFormed), "every binding well-formed");
        check(bindings.stream().map(PackBinding::setId).distinct().count() == 34, "binding set ids unique");
        check(GearSetDefaults.all().stream().allMatch(d -> PackBindings.bySetId(bindings, d.id()) != null),
                "every designed set is bound to a pack");
        check(PackBindings.bySetId(bindings, "tricksters").rowId().equals("M-12"), "Trickster's bound to Yggdrasil row M-12");
        check(PackBindings.bySetId(bindings, "pontis-mille").descriptorFile().equals("primis_meta_pack.yml"),
                "Pontis Mille bound to the Primis descriptor");
        check(PackBindings.bySetId(bindings, "nope") == null, "unknown set id is unbound");

        // --- release-state overlay parsing ---
        Map<String, String> overlay = PackState.parseReleaseStateOverlay(
                "# comment\n\nM-02|released|0|0|1|Mike|tok|note\nM-12|unreleased|0|0|0|||\nbadline\nM-06|due\n");
        check(overlay.size() == 3, "overlay parses 3 rows, skips comments/blanks/malformed");
        check("released".equals(overlay.get("M-02")), "overlay row M-02 released");
        check(PackState.parseReleaseStateOverlay(null).isEmpty(), "null overlay text parses empty");

        // --- effective state: overlay wins, else bundled initial ---
        PackBinding primis = PackBindings.bySetId(bindings, "pontis-mille");
        PackBinding trick = PackBindings.bySetId(bindings, "tricksters");
        check("released".equals(PackState.effectiveState(overlay, primis)), "overlay state wins for Primis");
        check("unreleased".equals(PackState.effectiveState(Map.of(), trick)),
                "no overlay entry falls back to the bundled initial state");

        // --- descriptor flag parsing ---
        check(Boolean.TRUE.equals(PackState.parseDescriptorEnabled("isEnabled: true\nfoo: 1")), "descriptor true parses");
        check(Boolean.FALSE.equals(PackState.parseDescriptorEnabled("foo: 1\nisEnabled: false")), "descriptor false parses");
        check(PackState.parseDescriptorEnabled("foo: 1") == null, "descriptor without flag is unreadable (null)");
        check(PackState.parseDescriptorEnabled(null) == null, "null descriptor text is unreadable");
        check(Boolean.TRUE.equals(PackState.parseDescriptorEnabled("isEnabled: true # flipped")),
                "descriptor trailing comment still reads true");

        // --- verdict: live = released OR descriptor enabled ---
        check(PackState.verdict(overlay, primis, Boolean.FALSE).live(), "released overlay alone makes the pack live");
        check(PackState.verdict(Map.of(), primis, Boolean.TRUE).live(), "enabled descriptor alone makes the pack live");
        check(!PackState.verdict(Map.of(), trick, Boolean.FALSE).live(), "both signals off = not live");
        check(!PackState.verdict(Map.of(), trick, null).live(), "unreadable descriptor is not evidence of live");
        check(PackState.verdict(overlay, primis, Boolean.FALSE).describe().contains("released"),
                "verdict evidence line names the ExcelExpansions state");

        // --- registration pass over the shipped definitions ---
        List<GearSetDef> shipped = GearSetDefaults.all();
        // Live today per the Dec 1, 2026 pulls: Primis / Story Mode /
        // Oasis / Goblin Kingdom descriptors enabled; Yggdrasil off.
        java.util.function.Function<PackBinding, Boolean> descriptors =
                b -> !"yggdrasil_realm.yml".equals(b.descriptorFile());
        Map<String, PackState.Verdict> verdicts = new java.util.LinkedHashMap<>();
        List<GearSetDef> active = PackState.activeSets(shipped, bindings, Map.of(), descriptors, verdicts);
        check(active.stream().filter(GearSetDef::enabled).count() == 8,
                "8 sets active when only Yggdrasil is dark (matches the v45 boot count)");
        GearSetDef trickActive = active.stream().filter(d -> d.id().equals("tricksters")).findFirst().orElseThrow();
        check(!trickActive.enabled(), "Trickster's held inactive while Yggdrasil is unreleased");
        check(!GearSetMath.fullSet(trickActive, trickActive.pieceNames()), "inactive Trickster's gives no bonus");
        check(verdicts.size() == 9, "a verdict is recorded for every bound set");

        // Yggdrasil released through ExcelExpansions alone: Trickster's registers.
        List<GearSetDef> allLive = PackState.activeSets(shipped, bindings,
                Map.of("M-12", "released"), b -> Boolean.FALSE, null);
        GearSetDef trickLive = allLive.stream().filter(d -> d.id().equals("tricksters")).findFirst().orElseThrow();
        check(trickLive.enabled(), "Trickster's registers the moment Yggdrasil is released");
        check(GearSetMath.fullSet(trickLive, trickLive.pieceNames()), "live Trickster's activates at 4 of 4");

        // Descriptor-only release (the fleet's descriptor-flip shape) also registers.
        List<GearSetDef> descLive = PackState.activeSets(shipped, bindings, Map.of(),
                b -> Boolean.TRUE, null);
        check(descLive.stream().allMatch(GearSetDef::enabled), "descriptor-enabled packs all register");

        // A shipped-disabled bound set stays off even when its pack is live.
        GearSetDef disabledCopy = PackState.withActive(shipped.get(0), false);
        List<GearSetDef> gated = PackState.activeSets(List.of(disabledCopy), bindings, Map.of(), b -> Boolean.TRUE, null);
        check(!gated.get(0).enabled(), "pack liveness never overrides a shipped-disabled definition");

        // Unbound sets pass through untouched.
        GearSetDef unbound = new GearSetDef("unbound", "Unbound", true, List.of("A", "B", "C", "D"),
                0.03, 0.03, GearSetDef.ProcKind.NONE, 0.0, 0, 200, "");
        check(PackState.activeSets(List.of(unbound), bindings, Map.of(), b -> Boolean.FALSE, null).get(0).enabled(),
                "unbound set keeps its shipped flag");

        // --- config overrides ---
        List<PackBinding> overridden = PackBindings.withOverrides(bindings,
                List.of(new PackBinding("tricksters", "yggdrasil", "M-99", "other.yml", "unreleased"),
                        new PackBinding("new-set", "new-pack", "M-99", "new.yml", "unreleased"),
                        new PackBinding("", "", "", "", "")));
        check(overridden.size() == 35, "override replaces in place and appends new ids only");
        check("other.yml".equals(PackBindings.bySetId(overridden, "tricksters").descriptorFile()),
                "override replaces the binding's descriptor");

        // --- loaded-line spacing basis ---
        List<String> line = List.of("q1.yml", "q2.yml", "q3.yml", "q4.yml");
        check(PackState.loadedLine(line, Set.of("q1.yml", "q3.yml")).equals(List.of("q1.yml", "q3.yml")),
                "loaded line keeps only present quests, in line order");
        check(PackState.loadedLine(line, null).equals(line), "unavailable scan falls back to the authored line");
        check(PackState.loadedLine(line, Set.of()).isEmpty(), "empty scan loads an empty line");
        check(PackState.loadedLine(null, Set.of("q1.yml")).isEmpty(), "null line loads empty");

        // --- withActive preserves the definition ---
        GearSetDef copy = PackState.withActive(shipped.get(0), false);
        check(copy.pieceNames().equals(shipped.get(0).pieceNames())
                && copy.damageDealtFraction() == shipped.get(0).damageDealtFraction(),
                "withActive copies every other field verbatim");
        check(PackState.withActive(shipped.get(0), true) == shipped.get(0), "withActive no-op returns the same def");

        // --- F1 regression (v51): withActive must preserve farmable identity ---
        // Finding F1 of the Dec 3, 2026 post-install self-test: withActive
        // rebuilt defs through the pre-farmable 11-arg constructor, so every
        // farmable set whose pack was not live lost farmable/bossName/
        // pieceItemFiles/classLootFiles and the Vault saw zero farmable defs.
        GearSetDef drownedKing = FarmableGearSetDefaults.all().stream()
                .filter(d -> d.id().equals("sewers-drowned-king")).findFirst().orElseThrow();
        check(drownedKing.farmable() && "Drowned King".equals(drownedKing.bossName()),
                "fixture: Drowned King ships farmable with its boss name");
        GearSetDef dkInactive = PackState.withActive(drownedKing, false);
        check(!dkInactive.enabled(), "F1: withActive flips the enabled flag off");
        check(dkInactive.farmable(), "F1: withActive preserves farmable=true");
        check("Drowned King".equals(dkInactive.bossName()), "F1: withActive preserves bossName");
        check(dkInactive.pieceItemFiles().equals(drownedKing.pieceItemFiles())
                && dkInactive.pieceItemFiles().size() == 4,
                "F1: withActive preserves the 4 piece item files");
        check(dkInactive.classLootFiles().equals(drownedKing.classLootFiles()),
                "F1: withActive preserves classLootFiles");
        check(dkInactive.pieceNames().equals(drownedKing.pieceNames())
                && dkInactive.proc() == drownedKing.proc()
                && dkInactive.themeLine().equals(drownedKing.themeLine()),
                "F1: withActive still copies the pre-farmable fields verbatim");

        // A class-loot def (non-empty classLootFiles) keeps them through withActive.
        GearSetDef classLootDef = new GearSetDef("class-loot-fixture", "Fixture", true,
                List.of("A", "B", "C", "D"), 0.0, 0.0, GearSetDef.ProcKind.NONE, 0.0, 0, 200,
                "theme", true, "Fixture Boss",
                List.of("h.yml", "c.yml", "l.yml", "b.yml"),
                List.of("loot_a.yml", "loot_b.yml"));
        GearSetDef classLootCopy = PackState.withActive(classLootDef, false);
        check(classLootCopy.classLootFiles().equals(List.of("loot_a.yml", "loot_b.yml")),
                "F1: withActive preserves non-empty classLootFiles");
        check(classLootCopy.farmable() && "Fixture Boss".equals(classLootCopy.bossName()),
                "F1: class-loot copy keeps farmable identity");

        // The exact F1 shape end to end: auto-register over ALL farmable defs
        // with every pack inactive - all 25 come back disabled but farmable,
        // so VaultService.allFarmableDefs() sees 25 defs, not zero.
        List<GearSetDef> farmableRegistered = PackState.activeSets(
                FarmableGearSetDefaults.all(), bindings, Map.of(), b -> Boolean.FALSE, null);
        check(farmableRegistered.size() == 25, "F1: auto-register returns all 25 farmable defs");
        check(farmableRegistered.stream().noneMatch(GearSetDef::enabled),
                "F1: all 25 farmable defs inactive while their packs are dark");
        check(farmableRegistered.stream().filter(GearSetDef::farmable).count() == 25,
                "F1: all 25 inactive farmable defs KEEP farmable identity (Vault def list not empty)");
        GearSetDef dkRegistered = farmableRegistered.stream()
                .filter(d -> d.id().equals("sewers-drowned-king")).findFirst().orElseThrow();
        check("Drowned King".equals(dkRegistered.bossName()) && dkRegistered.pieceItemFiles().size() == 4,
                "F1: registered Drowned King keeps boss name + piece files while inactive");

        System.out.println("GearSetAutoRegisterTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
