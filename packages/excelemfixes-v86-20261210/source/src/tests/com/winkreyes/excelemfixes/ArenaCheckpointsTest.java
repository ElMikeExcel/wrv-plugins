import excelemfixes.arenacheckpoints.ArenaCheckpointSettings;
import excelemfixes.arenacheckpoints.CheckpointMath;
import excelemfixes.arenacheckpoints.UnlockBook;

import java.util.List;
import java.util.UUID;

/**
 * Plain-JVM suite for the arena-checkpoints module's pure
 * core: checkpoint derivation from an arena's intermission
 * list (or the interval fallback), per-player unlock math,
 * the group MINIMUM start rule, and the reach book's
 * raise-only records + line serialization.
 */
public final class ArenaCheckpointsTest {

    public static void run() {
        System.out.println("== ArenaCheckpointsTest ==");
        List<Integer> wood = List.of(5, 10, 15, 20, 25, 30, 35, 40, 45);

        // Checkpoint derivation: the live Wood League shape.
        Check.eq(wood, CheckpointMath.checkpoints(wood, 50, 5),
                "intermission list is the checkpoint list");
        Check.eq(wood, CheckpointMath.checkpoints(List.of(), 50, 5),
                "empty intermission list falls back to interval 5");
        Check.eq(List.of(10, 20, 30, 40), CheckpointMath.checkpoints(null, 50, 10),
                "interval fallback honours a different interval");
        Check.eq(List.of(5, 10), CheckpointMath.checkpoints(List.of(1, 5, 10, 50), 50, 5),
                "wave 1 and waveCount are never checkpoints");
        Check.eq(List.of(5, 10, 15), CheckpointMath.checkpoints(List.of(15, 5, 10, 10), 20, 5),
                "checkpoints are sorted and de-duplicated");

        // Unlock math.
        Check.eq(0, CheckpointMath.highestUnlocked(4, wood), "reach 4 unlocks nothing");
        Check.eq(5, CheckpointMath.highestUnlocked(5, wood), "reach 5 unlocks wave 5");
        Check.eq(10, CheckpointMath.highestUnlocked(13, wood), "reach 13 unlocks up to 10");
        Check.eq(45, CheckpointMath.highestUnlocked(50, wood), "full clear unlocks all");
        Check.eq(List.of(5, 10), CheckpointMath.unlocked(12, wood), "unlocked list at reach 12");
        Check.eq(15, CheckpointMath.nextCheckpoint(12, wood), "next checkpoint above 12 is 15");
        Check.eq(0, CheckpointMath.nextCheckpoint(50, wood), "no next checkpoint after a full clear");

        // Picks are capped by the player's own unlock.
        Check.eq(10, CheckpointMath.cappedPick(10, 13, wood), "earned pick stands");
        Check.eq(10, CheckpointMath.cappedPick(45, 13, wood),
                "pick above own unlock is capped at the highest unlocked checkpoint");
        Check.eq(1, CheckpointMath.cappedPick(7, 50, wood),
                "a non-checkpoint pick degrades to wave 1");
        Check.eq(1, CheckpointMath.cappedPick(10, 3, wood),
                "a pick with no unlock degrades to wave 1");
        Check.eq(1, CheckpointMath.cappedPick(1, 50, wood), "wave 1 pick stays wave 1");

        // Group start: the MINIMUM of capped picks.
        Check.eq(10, CheckpointMath.groupStartWave(List.of(10, 15, 10)),
                "group starts at the lowest pick");
        Check.eq(1, CheckpointMath.groupStartWave(List.of(15, 1)),
                "one wave-1 starter keeps the group at wave 1");
        Check.eq(1, CheckpointMath.groupStartWave(List.of()),
                "no starters means wave 1");
        Check.eq(20, CheckpointMath.groupStartWave(List.of(20)),
                "a solo starter starts at their pick");

        // Reach book: raise-only, per player per arena.
        UnlockBook book = new UnlockBook();
        UUID jester = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID marvin = UUID.fromString("22222222-2222-2222-2222-222222222222");
        Check.ok(book.recordReach(jester, "wood_league.yml", 12), "first reach records");
        Check.ok(!book.recordReach(jester, "wood_league.yml", 7), "lower reach does not lower the record");
        Check.ok(book.recordReach(jester, "wood_league.yml", 23), "higher reach raises the record");
        Check.eq(23, book.reach(jester, "wood_league.yml"), "reach reads back");
        Check.eq(0, book.reach(marvin, "wood_league.yml"), "reach is per player");
        Check.eq(0, book.reach(jester, "iron_league.yml"), "reach is per arena");
        Check.ok(!book.recordReach(jester, "wood_league.yml", 0), "wave 0 never records");

        // Line serialization round-trips and survives junk.
        book.recordReach(marvin, "wood_league.yml", 30);
        UnlockBook back = UnlockBook.fromLines(book.toLines());
        Check.eq(23, back.reach(jester, "wood_league.yml"), "round-trip keeps jester reach");
        Check.eq(30, back.reach(marvin, "wood_league.yml"), "round-trip keeps marvin reach");
        UnlockBook messy = UnlockBook.fromLines(List.of(
                "not-a-line", "", "zzzz|wood_league.yml|9",
                jester + "|wood_league.yml|abc",
                jester + "|wood_league.yml|17",
                jester + "|wood_league.yml|9"));
        Check.eq(17, messy.reach(jester, "wood_league.yml"),
                "malformed lines are skipped; duplicates keep the higher wave");
        Check.eq(List.of("wood_league.yml"), messy.arenasOf(jester),
                "arenasOf lists the player's arenas");

        // Seam fix (v44): EliteMobs pays, on entering wave N,
        // the rewards keyed to wave N-1 (the wave just finished).
        Check.eq(0, CheckpointMath.rewardWavePaidOnEntering(1),
                "entering wave 1 pays wave 0 (a stock start pays nothing)");
        Check.eq(9, CheckpointMath.rewardWavePaidOnEntering(10),
                "entering wave 10 pays wave 9 — the v43 seam leak, documented");
        Check.eq(10, CheckpointMath.rewardWavePaidOnEntering(11),
                "entering wave 11 pays wave 10 in full");

        // The reposition decision: only the stock first wave,
        // only for a real checkpoint start.
        Check.eq(10, CheckpointMath.repositionWave(1, 10),
                "stock first wave repositions to the checkpoint");
        Check.eq(5, CheckpointMath.repositionWave(1, 5),
                "wave-5 checkpoint repositions");
        Check.eq(-1, CheckpointMath.repositionWave(1, 1),
                "a normal wave-1 start never repositions");
        Check.eq(-1, CheckpointMath.repositionWave(0, 10),
                "a not-yet-started match never repositions");
        Check.eq(-1, CheckpointMath.repositionWave(2, 10),
                "an already-advanced match never repositions");
        Check.eq(-1, CheckpointMath.repositionWave(10, 10),
                "a match already on the checkpoint wave never repositions");

        // Full payout sequence of a Wave-10 checkpoint start
        // under the v44 seam: stock enters wave 1 (pays 0),
        // the counter repositions to 10 before the spawn, the
        // fought wave is 10, and its clear enters wave 11
        // (pays 10, the fought wave's full table). The seam
        // wave 9 is never entered and never paid.
        List<Integer> paidAtStart = List.of(
                CheckpointMath.rewardWavePaidOnEntering(CheckpointMath.STOCK_FIRST_WAVE),
                CheckpointMath.rewardWavePaidOnEntering(10 + 1));
        Check.eq(List.of(0, 10), paidAtStart,
                "checkpoint start pays 0 at the seam, then the fought wave's full table");
        Check.ok(!paidAtStart.contains(9), "the seam wave (checkpoint - 1) pays nothing");

        // A normal start's sequence is untouched: pays 0, 1, 2, ...
        List<Integer> paidNormal = List.of(
                CheckpointMath.rewardWavePaidOnEntering(1),
                CheckpointMath.rewardWavePaidOnEntering(2),
                CheckpointMath.rewardWavePaidOnEntering(3));
        Check.eq(List.of(0, 1, 2), paidNormal, "normal start payout sequence unchanged");

        // Settings clamping.
        ArenaCheckpointSettings s = ArenaCheckpointSettings.clamped(0, -5, 1, 99999);
        Check.eq(1, s.checkpointInterval(), "interval clamps to >= 1");
        Check.eq(0, s.pickerDelayTicks(), "picker delay clamps to >= 0");
        Check.eq(20, s.reachPollTicks(), "poll clamps to >= 20 ticks");
        Check.eq(3600, s.saveThrottleSeconds(), "save throttle clamps to <= 3600");
        Check.eq(5, ArenaCheckpointSettings.defaults().checkpointInterval(),
                "default interval is 5 (Mike's term 1)");
    }
}
