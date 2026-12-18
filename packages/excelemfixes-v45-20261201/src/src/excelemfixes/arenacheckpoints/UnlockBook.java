package excelemfixes.arenacheckpoints;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Pure per-player, per-arena wave-reach records for the
 * arena-checkpoints module (no Bukkit — unit-tested in the
 * plain-JVM suite).
 *
 * The single number per (player, arena) is the highest wave
 * the player has been seen fighting in that arena. Checkpoint
 * unlocks derive from it via {@link CheckpointMath}, so there
 * is no separate unlock list to keep in sync. Records only
 * ever rise.
 *
 * Serialization is a line format ({@code uuid|arena|wave},
 * one per line, sorted) so the on-disk form is diff-able and
 * hand-repairable; the module shell converts through this
 * form when persisting to its YAML data file, so the tested
 * code is the shipped code.
 */
public final class UnlockBook {

    private final TreeMap<String, Integer> reach = new TreeMap<>();

    private static String key(UUID player, String arena) {
        return player + "|" + arena;
    }

    /** Highest wave recorded for the player in the arena (0 = never). */
    public int reach(UUID player, String arena) {
        if (player == null || arena == null) return 0;
        return reach.getOrDefault(key(player, arena), 0);
    }

    /**
     * Record a reached wave. Returns true when the record
     * rose (the caller persists on change).
     */
    public boolean recordReach(UUID player, String arena, int wave) {
        if (player == null || arena == null || wave <= 0) return false;
        String k = key(player, arena);
        int cur = reach.getOrDefault(k, 0);
        if (wave <= cur) return false;
        reach.put(k, wave);
        return true;
    }

    /** Every arena key this player has reach in. */
    public List<String> arenasOf(UUID player) {
        List<String> out = new ArrayList<>();
        if (player == null) return out;
        String prefix = player + "|";
        for (String k : reach.keySet()) {
            if (k.startsWith(prefix)) out.add(k.substring(prefix.length()));
        }
        return out;
    }

    public int size() {
        return reach.size();
    }

    /** Sorted {@code uuid|arena|wave} lines. */
    public List<String> toLines() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : reach.entrySet()) {
            out.add(e.getKey() + "|" + e.getValue());
        }
        return out;
    }

    /**
     * Parse lines back into a book. Malformed lines are
     * skipped (a hand-edited data file must never stop the
     * module from loading); duplicate keys keep the higher
     * wave via {@link #recordReach}.
     */
    public static UnlockBook fromLines(List<String> lines) {
        UnlockBook book = new UnlockBook();
        if (lines == null) return book;
        for (String line : lines) {
            if (line == null) continue;
            String[] parts = line.trim().split("\\|", -1);
            if (parts.length != 3) continue;
            try {
                UUID uuid = UUID.fromString(parts[0].trim());
                int wave = Integer.parseInt(parts[2].trim());
                book.recordReach(uuid, parts[1].trim(), wave);
            } catch (IllegalArgumentException ignored) {
                // skip the malformed line, keep the rest
            }
        }
        return book;
    }
}
