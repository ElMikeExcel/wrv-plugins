package excelemfixes.arenacheckpoints;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/**
 * Pure checkpoint math for the arena-checkpoints module
 * (no Bukkit, no EliteMobs — unit-tested in the plain-JVM
 * suite).
 *
 * The model (Mike's terms, Nov 30, 2026): an arena's
 * checkpoint waves sit on its intermission waves (every 5
 * waves on the reference arenas); a player may start at a
 * checkpoint only if their recorded best reach in that arena
 * is at least that wave; skipped waves pay nothing (that
 * property comes from EliteMobs' own wave-keyed rewards —
 * see RESEARCH.md in the build folder — this class only
 * decides WHICH wave a match starts at).
 */
public final class CheckpointMath {

    private CheckpointMath() {}

    /**
     * The checkpoint waves of an arena: its intermission
     * waves when that list is non-empty, otherwise every
     * {@code interval} waves. Checkpoints are strictly
     * between wave 1 and waveCount (wave 1 is the implicit
     * stock start, never a checkpoint; starting AT waveCount
     * would skip the final wave, so it is excluded — a full
     * clear is earned by fighting, and reach == waveCount
     * simply unlocks every real checkpoint).
     */
    public static List<Integer> checkpoints(List<Integer> intermissionWaves,
                                            int waveCount, int interval) {
        TreeSet<Integer> out = new TreeSet<>();
        if (intermissionWaves != null && !intermissionWaves.isEmpty()) {
            for (Integer w : intermissionWaves) {
                if (w != null && w > 1 && w < waveCount) out.add(w);
            }
        } else {
            int step = Math.max(1, interval);
            for (int w = step; w < waveCount; w += step) {
                if (w > 1) out.add(w);
            }
        }
        return List.copyOf(out);
    }

    /** The highest checkpoint a reach value unlocks (0 = none). */
    public static int highestUnlocked(int reach, List<Integer> checkpoints) {
        int best = 0;
        if (checkpoints != null) {
            for (int cp : checkpoints) {
                if (cp <= reach && cp > best) best = cp;
            }
        }
        return best;
    }

    /** The checkpoints a reach value unlocks, ascending. */
    public static List<Integer> unlocked(int reach, List<Integer> checkpoints) {
        List<Integer> out = new ArrayList<>();
        if (checkpoints != null) {
            for (int cp : checkpoints) {
                if (cp <= reach) out.add(cp);
            }
        }
        return out;
    }

    /** The next checkpoint above a reach value (0 = none left). */
    public static int nextCheckpoint(int reach, List<Integer> checkpoints) {
        int best = 0;
        if (checkpoints != null) {
            for (int cp : checkpoints) {
                if (cp > reach && (best == 0 || cp < best)) best = cp;
            }
        }
        return best;
    }

    /**
     * One player's effective pick: their selection capped by
     * their own highest unlocked checkpoint. A selection that
     * is not an unlocked checkpoint of this arena degrades to
     * wave 1 — a stale or forged pick can never carry a
     * player deeper than they have earned.
     */
    public static int cappedPick(int selection, int reach, List<Integer> checkpoints) {
        if (selection <= 1) return 1;
        int cap = highestUnlocked(reach, checkpoints);
        if (cap == 0) return 1;
        return checkpoints != null && checkpoints.contains(selection)
                ? Math.min(selection, cap) : 1;
    }

    /**
     * The group's start wave: the MINIMUM of the starters'
     * capped picks. Nobody is carried past a checkpoint they
     * have not earned, and one unpicked / first-time starter
     * (default wave 1) keeps the whole match at wave 1 — the
     * safe default. An empty starter set starts at wave 1.
     */
    public static int groupStartWave(Collection<Integer> cappedPicks) {
        if (cappedPicks == null || cappedPicks.isEmpty()) return 1;
        int min = Integer.MAX_VALUE;
        for (Integer p : cappedPicks) {
            if (p == null) return 1;
            min = Math.min(min, Math.max(1, p));
        }
        return min == Integer.MAX_VALUE ? 1 : min;
    }
}
