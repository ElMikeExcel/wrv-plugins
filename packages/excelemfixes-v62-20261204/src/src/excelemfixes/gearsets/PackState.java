package excelemfixes.gearsets;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure pack-state logic for auto-registration (no Bukkit, no IO -
 * the module reads the files and hands their text / file-name sets
 * here). Unit-tested by GearSetAutoRegisterTest.
 *
 * A pack is LIVE when EITHER signal says so:
 *  1. ExcelExpansions' effective state for the pack's row is
 *     "released" - the overlay in plugins/ExcelExpansions/
 *     release-state.txt when it carries the row, else the row's
 *     bundled initial state (ExcelExpansions 0.1.1 ReleaseState
 *     semantics). This is the signal Mike's Dec 1, 2026 direction
 *     names: the module watches ExcelExpansions pack state.
 *  2. The pack's EliteMobs META content-package descriptor reads
 *     isEnabled: true. This is the in-game ground truth, and it is
 *     NOT redundant: the fleet has released packs by flipping
 *     descriptors in install windows WITHOUT an ExcelExpansions tap
 *     (Primis, Nov 15, 2026 - its overlay entry exists only because
 *     of a later one-line reconciliation; Story Mode / The Oasis /
 *     Goblin Kingdom, Dec 1, 2026 catch-up release - descriptors
 *     flipped true, release-state.txt deliberately NOT hand-edited,
 *     reconciliation still owed). Keying on signal 1 alone would
 *     deactivate seven live sets on the v46 boot; keying on
 *     signal 2 alone would miss a future tap-only release. Either
 *     one flipping is a release; both flipping back is a
 *     retirement.
 */
public final class PackState {

    /** ExcelExpansions' released state string (ReleaseState.RELEASED). */
    public static final String RELEASED = "released";

    private PackState() {}

    /**
     * Parse release-state.txt: pipe-delimited lines
     * "rowId|state|dueSinceMs|proposedAtMs|releasedAtMs|releasedBy|token|note".
     * Comment (#) and blank lines are skipped; malformed lines are
     * skipped, never fatal. Returns rowId -> state.
     */
    public static Map<String, String> parseReleaseStateOverlay(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        if (text == null) return out;
        for (String line : text.split("\\R")) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            String[] parts = trimmed.split("\\|", -1);
            if (parts.length < 2) continue;
            String row = parts[0].trim();
            String state = parts[1].trim();
            if (!row.isEmpty() && !state.isEmpty()) out.put(row, state);
        }
        return out;
    }

    /** Effective ExcelExpansions state: overlay wins, else the bundled initial state. */
    public static String effectiveState(Map<String, String> overlay, PackBinding binding) {
        if (binding == null) return "unreleased";
        if (overlay != null) {
            String state = overlay.get(binding.rowId());
            if (state != null && !state.isBlank()) return state.trim();
        }
        return binding.initialState();
    }

    /**
     * The descriptor's isEnabled flag: the FIRST "isEnabled:" key in
     * the file wins (the meta descriptor's own top-level flag is the
     * one the fleet's release windows flip and verify). Returns null
     * when the file carries no readable flag - an unreadable
     * descriptor is NOT evidence of a live pack.
     */
    public static Boolean parseDescriptorEnabled(String yamlText) {
        if (yamlText == null) return null;
        for (String line : yamlText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("isEnabled:")) {
                String value = trimmed.substring("isEnabled:".length()).trim()
                        .toLowerCase(java.util.Locale.ROOT);
                if (value.startsWith("true")) return Boolean.TRUE;
                if (value.startsWith("false")) return Boolean.FALSE;
                return null;
            }
        }
        return null;
    }

    /** The liveness verdict for one bound pack, with the evidence that produced it. */
    public record Verdict(boolean live, String excelexpansionsState, Boolean descriptorEnabled) {
        /** One-line evidence string for logs and /gearsets status. */
        public String describe() {
            return "ExcelExpansions=" + excelexpansionsState
                    + ", descriptor=" + (descriptorEnabled == null ? "unreadable"
                        : descriptorEnabled ? "enabled" : "disabled");
        }
    }

    /** Live when ExcelExpansions says released OR the descriptor is enabled. */
    public static Verdict verdict(Map<String, String> overlay, PackBinding binding,
                                  Boolean descriptorEnabled) {
        String state = effectiveState(overlay, binding);
        boolean live = RELEASED.equalsIgnoreCase(state) || Boolean.TRUE.equals(descriptorEnabled);
        return new Verdict(live, state, descriptorEnabled);
    }

    /**
     * A copy of {@code def} with its enabled (active) flag set to
     * {@code active}. The copy carries ALL 15 fields through the
     * canonical constructor - v51 fix for Finding F1 (Dec 3, 2026
     * post-install self-test): the pre-farmable 11-arg shape used
     * here before hard-coded farmable=false / bossName="" /
     * pieceItemFiles=[] / classLootFiles=[], stripping the
     * farmable identity of every bound set whose pack verdict
     * differed from its shipped flag, which left the Vault's
     * farmable def list empty for every inactive farmable set.
     */
    public static GearSetDef withActive(GearSetDef def, boolean active) {
        if (def == null || def.enabled() == active) return def;
        return new GearSetDef(def.id(), def.displayName(), active, def.pieceNames(),
                def.damageDealtFraction(), def.damageTakenReductionFraction(), def.proc(),
                def.procAmount(), def.procDurationTicks(), def.procCooldownTicks(), def.themeLine(),
                def.farmable(), def.bossName(), def.pieceItemFiles(), def.classLootFiles());
    }

    /**
     * The runtime registration pass: every bound set is ACTIVE only
     * when its definition ships enabled AND its pack is live
     * ({@link #verdict}); an unbound set keeps its shipped flag
     * unchanged. Returns a new list in the input's order; the
     * verdicts that decided each bound set are written into
     * {@code verdictsOut} (set id -> verdict) when non-null.
     */
    public static List<GearSetDef> activeSets(List<GearSetDef> defs, List<PackBinding> bindings,
                                              Map<String, String> overlay,
                                              java.util.function.Function<PackBinding, Boolean> descriptorReader,
                                              Map<String, Verdict> verdictsOut) {
        if (defs == null) return List.of();
        List<GearSetDef> out = new ArrayList<>(defs.size());
        for (GearSetDef def : defs) {
            PackBinding binding = PackBindings.bySetId(bindings, def.id());
            if (binding == null) { out.add(def); continue; }
            Boolean descriptor = descriptorReader == null ? null : descriptorReader.apply(binding);
            Verdict verdict = verdict(overlay, binding, descriptor);
            if (verdictsOut != null) verdictsOut.put(def.id(), verdict);
            out.add(withActive(def, def.enabled() && verdict.live()));
        }
        return List.copyOf(out);
    }

    /**
     * The LOADED form of a quest line: the line's quest files that
     * EliteMobs actually has on disk (present under its customquests
     * tree), in line order. Milestone spacing is computed from this
     * count (Mike's Dec 1, 2026 auto-register direction: spacing
     * from the pack's LOADED quest-line quest count), so a pack
     * staged with a partial line registers with the spacing of the
     * line that is really there. When the scan is unavailable
     * (null present-set) the full authored line is used unchanged.
     */
    public static List<String> loadedLine(List<String> lineQuestFiles, Set<String> presentFileNames) {
        if (lineQuestFiles == null || lineQuestFiles.isEmpty()) return List.of();
        if (presentFileNames == null) return List.copyOf(lineQuestFiles);
        List<String> out = new ArrayList<>();
        for (String file : lineQuestFiles) {
            if (presentFileNames.contains(file)) out.add(file);
        }
        return List.copyOf(out);
    }
}
