package excelemfixes.questclassrewards;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure choice policy for the quest reward CHOICE extension
 * (DESIGN ~/workspace/quest-reward-choice-20261207/DESIGN.md
 * sections 3-5, as amended by Mike's Dec 7, 2026 decisions:
 * AUTHORED NAMED UNIQUES FIRST, generated class-loot as
 * fallback, and a generated fallback carries the ORIGINAL
 * reward's adapted name). No Bukkit, no EliteMobs.
 */
public final class ChoicePolicy {

    private ChoicePolicy() {}

    /** Weapon skills in menu order (DESIGN 3.2 table). */
    public static final List<String> SKILLS = List.of(
            "SWORDS", "AXES", "MACES", "SPEARS", "HOES",
            "BOWS", "CROSSBOWS", "TRIDENTS", "WANDS", "STAVES");

    public static String familyLabel(String skill) {
        return switch (skill == null ? "" : skill) {
            case "SWORDS" -> "Melee — Sword";
            case "AXES" -> "Melee — Axe";
            case "MACES" -> "Melee — Mace";
            case "SPEARS" -> "Melee — Spear";
            case "HOES" -> "Melee — Scythe";
            case "BOWS" -> "Bow & Crossbow — Bow";
            case "CROSSBOWS" -> "Bow & Crossbow — Crossbow";
            case "TRIDENTS" -> "Trident";
            case "WANDS" -> "Wand & Staff — Wand";
            case "STAVES" -> "Wand & Staff — Staff";
            default -> skill == null ? "Weapon" : skill;
        };
    }

    /**
     * Bundle-quest exclusion (DESIGN 7): a quest whose reward
     * list contains weapons for >=3 distinct skills hands out
     * one of every type deliberately (the AG starter bundle) and
     * is excluded from conversion entirely.
     */
    public static boolean isBundleQuest(List<String> rewardSkills) {
        if (rewardSkills == null) return false;
        Set<String> distinct = new LinkedHashSet<>();
        for (String s : rewardSkills) {
            if (SwapPolicy.isWeaponSkill(s)) distinct.add(s);
        }
        return distinct.size() >= 3;
    }

    /**
     * Whether a paid weapon reward becomes a pending choice.
     * mode "mismatch" (DESIGN scope A): only mismatched rewards,
     * unless the player's ask-all toggle is on. mode "all"
     * (scope B): every weapon reward. A non-weapon never does.
     */
    public static boolean shouldCreateChoice(String mode, boolean askAll,
                                             Set<String> classSkills, String rewardSkill) {
        if (rewardSkill == null || !SwapPolicy.isWeaponSkill(rewardSkill)) return false;
        if ("all".equals(mode)) return true;
        if (SwapPolicy.shouldSwap(classSkills, rewardSkill)) return true;
        // Matching reward: only the pivot opt-in creates a choice.
        return askAll && classSkills != null && !classSkills.isEmpty();
    }

    /** One menu option: a per-skill equivalent, or keep-original. */
    public record Option(String skill, SwapPolicy.Candidate candidate, boolean keepOriginal) {}

    /**
     * The choice set (DESIGN 3.2, amended ranking): one
     * equivalent per weapon skill that has any candidate, picked
     * by SwapPolicy's amended ranking (authored named unique
     * first, generated as fallback), plus the keep-original
     * option last. Skills with no candidate are omitted — never
     * a dead button.
     */
    public static List<Option> buildOptions(List<SwapPolicy.Candidate> candidates,
                                            int level, String originalFile,
                                            String originalSkill) {
        List<Option> out = new ArrayList<>();
        if (candidates != null) {
            for (String skill : SKILLS) {
                SwapPolicy.Candidate pick = SwapPolicy.pickForSkill(candidates, skill, level);
                if (pick != null) out.add(new Option(skill, pick, false));
            }
        }
        if (originalFile != null) {
            out.add(new Option(originalSkill,
                    new SwapPolicy.Candidate(originalFile, originalSkill, level, false), true));
        }
        return out;
    }

    /**
     * The display name a delivered option carries: a GENERATED
     * (class-loot) fallback is RENAMED from the original reward
     * (Mike's naming rule, Dec 7, 2026); an authored unique keeps
     * its own authored name; keep-original keeps the original.
     */
    public static String displayNameFor(Option option, String originalName, String candidateName) {
        if (option == null) return candidateName;
        if (option.keepOriginal()) return originalName;
        if (option.candidate() != null && option.candidate().classLoot()) {
            // Adapted from the original (Blade of X -> Staff of X)
            String renamed = SwapPolicy.renamedEquivalent(originalName, option.skill());
            return renamed == null ? originalName : renamed;
        }
        return candidateName;
    }
}
