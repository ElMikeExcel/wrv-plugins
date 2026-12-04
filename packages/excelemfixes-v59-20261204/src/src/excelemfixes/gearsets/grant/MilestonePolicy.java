package excelemfixes.gearsets.grant;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure milestone math for the gear-set grant rework (Mike's
 * ruling, Dec 1, 2026, 12:23 PM CT): set pieces are earned
 * PROGRESSIVELY through a quest line, not as one lump grant at
 * completion. Milestone spacing = the line's total quest count
 * divided by the number of set pieces; passing a milestone
 * earns ONE piece (example from the ruling: 100 quests, 4
 * pieces -> pieces at quests 25, 50, 75, 100).
 *
 * A piece (slot i, 0-based) is EARNED when any of these holds:
 *  - the player's completed-quest count in the line reaches
 *    the piece's threshold ceil((i+1) * total / pieces), or
 *  - the player has completed the milestone QUEST itself (the
 *    quest at that threshold position in the line's ordered
 *    quest list - covers branching lines where a player's path
 *    skips some listed quests), or
 *  - the line is complete under its trigger mode (the v42
 *    completion grant, kept as the end-state catch-up: a
 *    player who finished the whole line is owed every piece).
 *
 * Earned is monotonic in progress and purely a function of the
 * player's EliteMobs completion record (the elitequest.*
 * lockout permissions), so the retroactive sweep is the same
 * computation run later: it backfills every earned piece the
 * ledger has not already granted. Exactly-once stays with the
 * ledger (GrantPolicy.missingPieces intersects earned with
 * not-ledgered / not-owned); this class never grants.
 */
public final class MilestonePolicy {

    private MilestonePolicy() {}

    /**
     * The completion-count threshold for each piece slot:
     * slot i (0-based) is reached at ceil((i+1) * total / pieces)
     * completed quests. total=100, pieces=4 -> [25, 50, 75, 100];
     * total=12, pieces=4 -> [3, 6, 9, 12]; total=31, pieces=4 ->
     * [8, 16, 24, 31]. Empty when total or pieces is not positive;
     * thresholds are clamped to total and strictly increasing.
     */
    public static List<Integer> thresholds(int totalQuests, int pieceCount) {
        List<Integer> out = new ArrayList<>();
        if (totalQuests <= 0 || pieceCount <= 0) return out;
        int previous = 0;
        for (int i = 0; i < pieceCount; i++) {
            long numerator = (long) (i + 1) * totalQuests;
            int threshold = (int) ((numerator + pieceCount - 1) / pieceCount);
            threshold = Math.max(previous + 1, Math.min(totalQuests, threshold));
            out.add(threshold);
            previous = threshold;
        }
        return out;
    }

    /** How many of the line's quests the completion record proves done. */
    public static int completedCount(GearSetGrantDef def, Set<String> heldPermissions) {
        if (def == null || heldPermissions == null) return 0;
        int count = 0;
        for (String file : def.lineQuestFiles()) {
            if (heldPermissions.contains(GearSetGrantDef.lockoutPermission(file))) count++;
        }
        return count;
    }

    /**
     * Slot indices earned by this completion record. lineComplete
     * is the caller's trigger-mode verdict (GrantPolicy.lineComplete)
     * and earns every slot - the end-state catch-up.
     */
    public static Set<Integer> earnedPieces(GearSetGrantDef def, Set<String> heldPermissions,
                                            int pieceCount, boolean lineComplete) {
        Set<Integer> earned = new LinkedHashSet<>();
        if (def == null || pieceCount <= 0) return earned;
        if (lineComplete) {
            for (int slot = 0; slot < pieceCount; slot++) earned.add(slot);
            return earned;
        }
        List<String> line = def.lineQuestFiles();
        int total = line.size();
        if (total == 0 || heldPermissions == null) return earned;
        List<Integer> thresholds = thresholds(total, pieceCount);
        int completed = completedCount(def, heldPermissions);
        for (int slot = 0; slot < thresholds.size(); slot++) {
            int threshold = thresholds.get(slot);
            boolean byCount = completed >= threshold;
            boolean byQuest = threshold >= 1 && threshold <= total
                    && heldPermissions.contains(
                            GearSetGrantDef.lockoutPermission(line.get(threshold - 1)));
            if (byCount || byQuest) earned.add(slot);
        }
        return earned;
    }
}
