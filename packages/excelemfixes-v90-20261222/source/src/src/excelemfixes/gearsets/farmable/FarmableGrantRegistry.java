package excelemfixes.gearsets.farmable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The farmable unwired-slot grant REGISTRY (GAP-2 fix, Dec 4,
 * 2026): the grant defs are DATA, not code. The shipped registry
 * is the bundled farmable-grants.yml (one entry per farmable
 * set: status grants with its wired/grant slot split + item
 * files, or status fully-wired for the sets the wiring census
 * verified drop every slot). Config defs under
 * farmable-grants.defs in the module config override entries by
 * set id and append new ones, so a future set's grant is a data
 * edit - never a code change, never a rebuild.
 *
 * Coverage is explicit: coveredIds() names every set the
 * registry accounts for, and uncoveredIds() names any farmable
 * set with no entry - the module logs those at enable, so a
 * set whose wiring was never censused is a visible warning,
 * not the silent 7-of-21 hole this class replaces (the old
 * FarmableGrantDefaults hardcoded list is retired).
 *
 * Parser: the same minimal flat-YAML subset style as the
 * expansions ManifestLoader (scalar fields, inline int lists,
 * one block string list) - no YAML library dependency.
 */
public final class FarmableGrantRegistry {

    /** One registry entry; def is null exactly when fullyWired. */
    public record Entry(String setId, boolean fullyWired, FarmableGrantDef def) {}

    private final List<Entry> entries;

    private FarmableGrantRegistry(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public List<Entry> entries() { return entries; }

    /** Grant defs from the registry, in file order. */
    public List<FarmableGrantDef> grantDefs() {
        List<FarmableGrantDef> out = new ArrayList<>();
        for (Entry e : entries) if (e.def() != null) out.add(e.def());
        return List.copyOf(out);
    }

    /** Set ids the census verified need no grant. */
    public Set<String> fullyWiredIds() {
        Set<String> out = new LinkedHashSet<>();
        for (Entry e : entries) if (e.fullyWired()) out.add(e.setId());
        return Set.copyOf(out);
    }

    /** Every set id the registry accounts for, either way. */
    public Set<String> coveredIds() {
        Set<String> out = new LinkedHashSet<>();
        for (Entry e : entries) out.add(e.setId());
        return Set.copyOf(out);
    }

    /** Farmable set ids with NO registry entry (a census owed). */
    public List<String> uncoveredIds(Collection<String> farmableSetIds) {
        Set<String> covered = coveredIds();
        List<String> out = new ArrayList<>();
        for (String id : farmableSetIds) if (!covered.contains(id)) out.add(id);
        return List.copyOf(out);
    }

    /**
     * Config overrides over a base def list: an override with
     * the same set id replaces the base def in place; a new set
     * id appends. Order is stable (base order, then appends).
     */
    public static List<FarmableGrantDef> mergeOverrides(List<FarmableGrantDef> base,
                                                        List<FarmableGrantDef> overrides) {
        Map<String, FarmableGrantDef> byId = new LinkedHashMap<>();
        for (FarmableGrantDef def : base) byId.put(def.setId(), def);
        for (FarmableGrantDef def : overrides) byId.put(def.setId(), def);
        return List.copyOf(byId.values());
    }

    // ---- minimal parser for the shipped farmable-grants.yml ----

    public static FarmableGrantRegistry load(InputStream in) throws IOException {
        return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }

    public static FarmableGrantRegistry parse(String text) {
        List<Entry> out = new ArrayList<>();
        String id = null, status = null;
        List<Integer> wired = List.of(), grant = List.of();
        List<String> items = new ArrayList<>();
        boolean inItems = false;
        for (String raw : text.split("\n")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("- id:")) {
                if (id != null) out.add(entry(id, status, wired, grant, items));
                id = line.substring("- id:".length()).strip();
                status = null; wired = List.of(); grant = List.of();
                items = new ArrayList<>(); inItems = false;
                continue;
            }
            if (id == null) continue;
            if (line.equals("items:")) { inItems = true; continue; }
            if (inItems && line.startsWith("- ")) { items.add(line.substring(2).strip()); continue; }
            inItems = false;
            if (line.startsWith("status:")) status = line.substring("status:".length()).strip();
            else if (line.startsWith("wired:")) wired = intList(line.substring("wired:".length()).strip());
            else if (line.startsWith("grant:")) grant = intList(line.substring("grant:".length()).strip());
        }
        if (id != null) out.add(entry(id, status, wired, grant, items));
        return new FarmableGrantRegistry(out);
    }

    private static Entry entry(String id, String status, List<Integer> wired,
                               List<Integer> grant, List<String> items) {
        if ("fully-wired".equals(status)) return new Entry(id, true, null);
        return new Entry(id, false, new FarmableGrantDef(id, true, wired, grant, items));
    }

    private static List<Integer> intList(String v) {
        List<Integer> out = new ArrayList<>();
        if (v == null || v.length() <= 2) return List.copyOf(out);
        for (String s : v.substring(1, v.length() - 1).split(",")) {
            String t = s.strip();
            if (!t.isEmpty()) out.add(Integer.valueOf(t));
        }
        return List.copyOf(out);
    }
}
