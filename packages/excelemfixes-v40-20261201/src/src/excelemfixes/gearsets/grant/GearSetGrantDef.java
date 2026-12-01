package excelemfixes.gearsets.grant;

import java.util.List;

/**
 * One quest line mapped to one gear set, for the grant service
 * (BRIEF gear-sets SS6.3). Completion is verified from EliteMobs'
 * own completion markers: every quest file carries
 * questLockoutPermission elitequest.<questfile>, so a completed
 * quest is the per-player permission "elitequest." + filename.
 *
 * triggerQuestFiles are the line's piece-granting / terminal
 * quests; itemFiles are the EliteMobs custom-item filenames of
 * the set's 4 pieces, in HEAD/CHEST/LEGS/FEET order, parallel to
 * GearSetDef.pieceNames - they are what the /bossrewards route
 * (ExcelBossTrial grantclaim emloot) builds the genuine item
 * from. grantEnabled is the per-line switch: native lines whose
 * packs already pay the pieces at chance 1.0 ship with the grant
 * off (SS6.3: "nothing changes in the packs"); the designated
 * sets (Pontis Mille, Kingdom Miner's) ship with it on, so the
 * line - not the farm - is the guaranteed path.
 */
public record GearSetGrantDef(
        String setId,
        String lineId,
        boolean grantEnabled,
        TriggerMode triggerMode,
        List<String> triggerQuestFiles,
        List<String> itemFiles,
        boolean sweepEligible) {

    public enum TriggerMode { ALL, ANY }

    public GearSetGrantDef {
        triggerQuestFiles = triggerQuestFiles == null ? List.of() : List.copyOf(triggerQuestFiles);
        itemFiles = itemFiles == null ? List.of() : List.copyOf(itemFiles);
        triggerMode = triggerMode == null ? TriggerMode.ALL : triggerMode;
    }

    public boolean wellFormed() {
        return setId != null && !setId.isBlank()
                && lineId != null && !lineId.isBlank()
                && !triggerQuestFiles.isEmpty()
                && itemFiles.size() == 4
                && itemFiles.stream().noneMatch(n -> n == null || n.isBlank());
    }

    /** The EliteMobs completion permission for one quest file. */
    public static String lockoutPermission(String questFile) {
        return "elitequest." + questFile;
    }
}
