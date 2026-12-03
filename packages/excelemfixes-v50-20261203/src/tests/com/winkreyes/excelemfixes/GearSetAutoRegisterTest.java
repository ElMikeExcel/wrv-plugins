package com.winkreyes.excelemfixes;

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
        check(bindings.size() == 30, "30 pack bindings (9 quest-line + 21 farmable, v50)");
        check(bindings.stream().allMatch(PackBinding::wellFormed), "every binding well-formed");
        check(bindings.stream().map(PackBinding::setId).distinct().count() == 30, "binding set ids unique");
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
        check(overridden.size() == 31, "override replaces in place and appends new ids only");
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

        System.out.println("GearSetAutoRegisterTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
