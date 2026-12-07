package excelemfixes.questxp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generic quest discovery for the quest-xp module (v65,
 * P-COMPAT-CENSUS-EMFIXES-ENUMERATED-DATA-20261204).
 *
 * <p>Before v65 the quest-XP table (quest-xp.yml) was a purely
 * enumerated, hand-generated list: a quest shipped by a new
 * expansion pack paid 0 XP, silently, until someone regenerated
 * the table by hand. This class is the data-driven replacement
 * for the missing half of that registration: given the quest
 * files EliteMobs actually has on disk (relative path, enabled
 * flag, questLevel, display name — extracted by the module from
 * plugins/EliteMobs/customquests), it computes which enabled
 * quests the hand table does not cover and derives an XP value
 * for each from the standing sizing rule D-W3-2
 * (XP = K x tier^2), with the quest file's own questLevel as
 * the tier and K = STANDARD (15) unless quest-xp.yml's
 * auto-register section overrides it.
 *
 * <p>Hand-table rows always win: a quest present in the table
 * (including a deliberate 0 row, e.g. test_quest / xmas_quest_0
 * under D-W3-3/D-W3-4) is never overridden. Disabled quests and
 * dev-artifact filenames (test_*, dev_*) are never
 * auto-registered. Derived XP is capped so a malformed
 * questLevel cannot mint an outsized grant.
 *
 * <p>Pure logic — no Bukkit, no file IO — so the plain-JVM
 * suite exercises it directly; the module supplies the disk
 * scan.
 */
public final class QuestDiscovery {

    /** One quest file as discovered on disk. */
    public record Discovered(String relPath, boolean enabled,
                             int questLevel, String name) {}

    /** The outcome of one discovery pass. */
    public record Report(Map<String, Long> autoRegistered,
                         List<String> alreadyRegistered,
                         List<String> skippedDisabled,
                         List<String> skippedDevArtifact,
                         int discoveredCount) {
        public Report {
            autoRegistered = Collections.unmodifiableMap(
                    new LinkedHashMap<>(autoRegistered));
            alreadyRegistered = List.copyOf(alreadyRegistered);
            skippedDisabled = List.copyOf(skippedDisabled);
            skippedDevArtifact = List.copyOf(skippedDevArtifact);
        }
    }

    /** D-W3-2 STANDARD K. */
    public static final long DEFAULT_K = 15L;
    /** Derived-XP ceiling per quest. */
    public static final long DEFAULT_CAP = 5000L;

    private QuestDiscovery() {}

    /** Dev artifacts are never auto-registered (D-W3-3 shape). */
    static boolean isDevArtifact(String relPath) {
        String base = relPath;
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) base = base.substring(slash + 1);
        String lower = base.toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("test_") || lower.startsWith("dev_")
                || lower.equals("test.yml");
    }

    /** D-W3-2 derivation: K x level^2, level floored at 1, capped. */
    public static long deriveXp(int questLevel, long k, long cap) {
        long level = Math.max(1L, questLevel);
        long xp = k * level * level;
        return Math.min(xp, cap);
    }

    /**
     * Merge discovery into the hand table. Returns the report;
     * the caller builds the effective table from
     * {@code handTable} + {@code report.autoRegistered()}.
     * A discovered quest counts as registered when the hand
     * table holds its relPath, its basename, or the
     * "primis/"-prefixed basename (the same key forms
     * QuestXpTable.lookup accepts).
     */
    public static Report discover(List<Discovered> discovered,
                                  Set<String> handKeys,
                                  long k, long cap) {
        Map<String, Long> auto = new LinkedHashMap<>();
        List<String> already = new ArrayList<>();
        List<String> disabled = new ArrayList<>();
        List<String> dev = new ArrayList<>();
        for (Discovered d : discovered) {
            String rel = d.relPath();
            if (!d.enabled()) {
                disabled.add(rel);
                continue;
            }
            if (isDevArtifact(rel)) {
                dev.add(rel);
                continue;
            }
            if (handKeys.contains(rel) || handKeys.contains(basename(rel))
                    || handKeys.contains("primis/" + basename(rel))) {
                already.add(rel);
                continue;
            }
            auto.put(rel, deriveXp(d.questLevel(), k, cap));
        }
        return new Report(auto, already, disabled, dev, discovered.size());
    }

    static String basename(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slash >= 0 ? path.substring(slash + 1) : path;
    }
}
