package excelemfixes.gearsets.grant;

import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Pure grant decisions (no Bukkit): line completion from
 * EliteMobs lockout permissions, the missing-piece computation
 * (SS6.3: pieces the player already owns are skipped where the
 * data can prove ownership; pieces the ledger already granted
 * are never granted twice), and the /bossrewards route command.
 */
public final class GrantPolicy {

    /** ExcelBossTrial's claims route (0.5.8 emloot form, proven
     *  Nov 24, 2026 on the Alanus' Dagger credit): builds the
     *  genuine EliteMobs item from its loot file and stores it
     *  in the player's /bossrewards chest. Never a direct give. */
    public static final String DEFAULT_COMMAND_TEMPLATE =
            "bosstrial grantclaim {player} emloot {file} 1";

    private GrantPolicy() {}

    /** True when the player's held permissions prove the line complete. */
    public static boolean lineComplete(GearSetGrantDef def, Set<String> heldPermissions) {
        if (def == null || heldPermissions == null) return false;
        if (def.triggerMode() == GearSetGrantDef.TriggerMode.ANY) {
            for (String file : def.triggerQuestFiles()) {
                if (heldPermissions.contains(GearSetGrantDef.lockoutPermission(file))) return true;
            }
            return false;
        }
        for (String file : def.triggerQuestFiles()) {
            if (!heldPermissions.contains(GearSetGrantDef.lockoutPermission(file))) return false;
        }
        return !def.triggerQuestFiles().isEmpty();
    }

    /** True when a completed quest file belongs to this line's triggers. */
    public static boolean isTrigger(GearSetGrantDef def, String questFile) {
        return def != null && questFile != null && def.triggerQuestFiles().contains(questFile);
    }

    /** True when a completed quest file is anywhere in this line's
     *  full ordered quest list (milestone rework: any line quest
     *  completion can cross a milestone, not just a trigger). */
    public static boolean isLineQuest(GearSetGrantDef def, String questFile) {
        return def != null && questFile != null && def.lineQuestFiles().contains(questFile);
    }

    /**
     * Slot indices (0-3) still owed: not provably owned (by
     * normalized display name, gradient/markup tags stripped)
     * and not already granted in the ledger.
     */
    public static List<Integer> missingPieces(GearSetDef set, Set<String> ownedNamesNormalized,
                                              Set<Integer> ledgerGrantedPieces) {
        List<Integer> missing = new ArrayList<>();
        if (set == null) return missing;
        for (int slot = 0; slot < set.pieceNames().size() && slot < 4; slot++) {
            if (ledgerGrantedPieces != null && ledgerGrantedPieces.contains(slot)) continue;
            String want = GearSetMath.normalize(stripMarkup(set.pieceNames().get(slot)));
            if (ownedNamesNormalized != null && ownedNamesNormalized.contains(want)) continue;
            missing.add(slot);
        }
        return missing;
    }

    /** Normalize an in-game display name for ownership comparison. */
    public static String normalizeOwned(String displayName) {
        return GearSetMath.normalize(stripMarkup(displayName));
    }

    /** Strip MiniMessage-style markup (<gradient:...>name</gradient>) that
     *  pack files carry but in-game display names do not. */
    public static String stripMarkup(String name) {
        if (name == null) return "";
        return name.replaceAll("<[^>]+>", "").trim();
    }

    /** The console command that routes one piece into /bossrewards. */
    public static String routeCommand(String template, String playerName, String itemFile) {
        String t = template == null || template.isBlank() ? DEFAULT_COMMAND_TEMPLATE : template;
        return t.replace("{player}", playerName).replace("{file}", itemFile);
    }
}
