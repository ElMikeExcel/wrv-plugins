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

    // ------------------------------------------------ seam fix (v44)

    /**
     * The wave EliteMobs' stock first {@code nextWave()} lands
     * on: {@code startMatch()} increments {@code currentWave}
     * from 0, so a match that nobody repositions is on wave 1
     * with its first bosses not yet spawned (the spawn is a
     * delayed task that reads {@code currentWave} when it
     * runs).
     */
    public static final int STOCK_FIRST_WAVE = 1;

    /**
     * The wave whose rewards EliteMobs pays when a match
     * ENTERS {@code waveEntered}: {@code nextWave()} calls
     * {@code doRewards()} AFTER incrementing, and the reward
     * lambda pays {@code arenaReward(player, currentWave - 1)}
     * — the wave just finished. Entering wave 1 therefore
     * pays wave 0 (no arena keys rewards to wave 0, so a stock
     * start pays nothing), and clearing the checkpoint wave
     * {@code S} pays wave {@code S} in full when wave
     * {@code S + 1} is entered. Read from the live EliteMobs
     * 10.9.17 bytecode (ArenaInstance.nextWave / doRewards /
     * lambda$doRewards$8) — see FIX-SEAMLEAK-RECORD.md.
     */
    public static int rewardWavePaidOnEntering(int waveEntered) {
        return waveEntered - 1;
    }

    /**
     * The v44 seam fix's reposition decision. The v43 build
     * wrote {@code currentWave = start - 1} inside the
     * ArenaStartEvent handler; EliteMobs' first
     * {@code nextWave()} then entered the checkpoint wave and
     * paid the SEAM wave ({@code start - 1}) in full — the
     * contributor gate that was supposed to stop it is
     * skipped entirely for a solo player (the reward lambda
     * only applies it when total damage > 0 AND more than
     * one player is in the match), so the seam wave paid
     * before any combat (proven live Dec 1, 2026: a Wave-10
     * start paid Wave 9's 40 Dollars).
     *
     * The fix lets the stock first {@code nextWave()} run
     * untouched (it enters wave 1 and pays wave 0 — exactly
     * what a normal start pays) and repositions the counter
     * to {@code startWave} one tick later, while the match
     * is still in its pre-spawn cooldown: the delayed spawn
     * task reads {@code currentWave} when it runs, so the
     * first wave FOUGHT is the checkpoint wave, and clearing
     * it pays its own full table.
     *
     * Returns the wave to set, or -1 for no reposition: a
     * normal wave-1 start ({@code startWave <= 1}) never
     * repositions, and neither does a match whose observed
     * wave is not the stock first wave (already spawned,
     * already advanced, or destroyed — stock behavior is
     * the safe fallback in every such case).
     */
    public static int repositionWave(int observedWave, int startWave) {
        if (startWave <= STOCK_FIRST_WAVE) return -1;
        return observedWave == STOCK_FIRST_WAVE ? startWave : -1;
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
