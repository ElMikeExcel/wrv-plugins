package excelemfixes.questclassrewards;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure parity policy for the quest-class-rewards module (no
 * Bukkit, no EliteMobs). v75 UNIFIED PARITY (Mike, Dec 6 2026):
 * EVERY class-bound quest reward is classified at payout time —
 * weapons AND weapon-skill books swap to the completer's class
 * equivalent at the same level/tier; class-neutral rewards
 * (currency, armor, shields, materials, armor/utility books)
 * pass untouched. Authored reward SLOTS never change; only the
 * flavor follows the player, so rate parity is automatic.
 *
 * Decisions folded in:
 * - Equivalent preference (Mike, Dec 7 2026): AUTHORED NAMED
 *   UNIQUES FIRST where one exists at the reward's level in the
 *   completer's class family; generated class-loot is fallback.
 *   Closest level breaks ties within a tier, filename last.
 * - Generated equivalents prefer the family of the player's
 *   LAGGING foundation track (Duet amendment 4).
 * - Naming rule (Mike, Dec 7 2026): a generated (fallback)
 *   equivalent is RENAMED from the original reward — keep the
 *   original name where it reads fine, adapt weapon-specific
 *   words (Blade of X -> Staff of X). Books name their skill,
 *   no rename needed.
 * - Non-gear exclusion (Duet amendment 3): weapon-skilled items
 *   that are ingredients / turn-ins / story keys / tools never
 *   convert (REVIEWED_EXCLUSIONS + caller-supplied list).
 * - Bound-wand guard (Duet amendment 7): a converted item must
 *   never be the Magic system's bound wand.
 * - Neutrality correction (Duet amendment 8): armor/shields are
 *   NOT converted even though their value is not perfectly
 *   class-equal (armor is a foundation track; the shield melee
 *   bonus pays only with a melee main hand) — recorded here so
 *   the pass-through is a decision, not an oversight.
 */
public final class SwapPolicy {

    private SwapPolicy() {}

    public enum Kind { NEUTRAL, WEAPON, SKILL_BOOK }

    /** Weapon skills (EliteMobs SkillType names) that are never
     *  class weapons: ARMOR is a foundation track, not a weapon. */
    public static boolean isWeaponSkill(String skill) {
        return skill != null && !skill.equals("ARMOR");
    }

    public static boolean shouldSwap(Set<String> classWeaponSkills, String rewardSkill) {
        if (rewardSkill == null || !isWeaponSkill(rewardSkill)) return false;
        if (classWeaponSkills == null || classWeaponSkills.isEmpty()) return false;
        return !classWeaponSkills.contains(rewardSkill);
    }

    // ---------- reward classification ----------

    /** Enchantment key (lowercase, namespace stripped) -> the
     *  weapon skill that enchantment belongs to, for skill
     *  books. Enchantments absent here are class-neutral
     *  (armor/utility) and their books pass untouched. */
    private static final Map<String, String> BOOK_ENCHANT_SKILL = Map.ofEntries(
            Map.entry("damage_all", "SWORDS"), Map.entry("sharpness", "SWORDS"),
            Map.entry("damage_undead", "SWORDS"), Map.entry("smite", "SWORDS"),
            Map.entry("damage_arthropods", "SWORDS"), Map.entry("bane_of_arthropods", "SWORDS"),
            Map.entry("sweeping_edge", "SWORDS"), Map.entry("knockback", "SWORDS"),
            Map.entry("critical_strikes", "SWORDS"), Map.entry("loud_strikes", "SWORDS"),
            Map.entry("arrow_damage", "BOWS"), Map.entry("power", "BOWS"),
            Map.entry("arrow_fire", "BOWS"), Map.entry("flame", "BOWS"),
            Map.entry("arrow_infinite", "BOWS"), Map.entry("infinity", "BOWS"),
            Map.entry("arrow_knockback", "BOWS"), Map.entry("punch", "BOWS"),
            Map.entry("piercing", "CROSSBOWS"), Map.entry("multishot", "CROSSBOWS"),
            Map.entry("quick_charge", "CROSSBOWS"),
            Map.entry("impaling", "TRIDENTS"), Map.entry("loyalty", "TRIDENTS"),
            Map.entry("riptide", "TRIDENTS"), Map.entry("channeling", "TRIDENTS"),
            Map.entry("multicast", "WANDS"), Map.entry("blast_radius", "STAVES"),
            Map.entry("ignition", "STAVES"), Map.entry("lightning", "STAVES"),
            Map.entry("meteor_shower", "STAVES"), Map.entry("flamethrower", "WANDS"),
            Map.entry("earthquake", "STAVES"), Map.entry("hunter", "BOWS"),
            Map.entry("ice_breaker", "SWORDS"), Map.entry("drilling", "AXES"));

    /** The weapon skill a skill book teaches, from its enchant
     *  keys (e.g. "freeminecraftmodels:multicast" -> WANDS).
     *  Null when every enchant is class-neutral / unknown. */
    public static String bookSkillOf(List<String> enchantKeys) {
        if (enchantKeys == null) return null;
        for (String k : enchantKeys) {
            if (k == null) continue;
            String key = k.trim().toLowerCase();
            int colon = key.indexOf(':');
            if (colon >= 0) key = key.substring(colon + 1);
            String s = BOOK_ENCHANT_SKILL.get(key);
            if (s != null) return s;
        }
        return null;
    }

    /** Classify one reward: weapon skill -> WEAPON; book skill
     *  -> SKILL_BOOK; anything else NEUTRAL. */
    public static Kind classify(String weaponSkill, String bookSkill) {
        if (weaponSkill != null && isWeaponSkill(weaponSkill)) return Kind.WEAPON;
        if (bookSkill != null) return Kind.SKILL_BOOK;
        return Kind.NEUTRAL;
    }

    // ---------- exclusion list (amendment 3) ----------

    /** Reviewed non-gear exclusions: weapon-skilled items that
     *  are jokes/tools/story pieces, never combat rewards.
     *  Census-reviewed Dec 7 2026 against CENSUS.md appendix. */
    public static final Set<String> REVIEWED_EXCLUSIONS = Set.of(
            "magmaguys_toothpick.yml",
            "xmas_cornelius_pick.yml");

    public static boolean isExcluded(String rewardFile, Set<String> extraExclusions) {
        if (rewardFile == null) return false;
        if (REVIEWED_EXCLUSIONS.contains(rewardFile)) return true;
        return extraExclusions != null && extraExclusions.contains(rewardFile);
    }

    // ---------- bound-wand guard (amendment 7) ----------

    public static boolean isBoundWandCandidate(String filename) {
        if (filename == null) return false;
        String f = filename.toLowerCase();
        return f.contains("bound_wand") || f.contains("boundwand") || f.startsWith("bound_");
    }

    // ---------- equivalent picking ----------

    /** One candidate equivalent item from the live registry.
     *  For books, skill is the book's taught skill. */
    public record Candidate(String filename, String skill, int level, boolean classLoot) {}

    public static Candidate pickEquivalent(List<Candidate> candidates,
                                           Set<String> classWeaponSkills,
                                           int rewardLevel) {
        return pickEquivalent(candidates, classWeaponSkills, rewardLevel, null);
    }

    /**
     * Picks the equivalent: (1) AUTHORED named uniques first
     * (Mike's Dec 7 decision — flips the v74 ordering), generated
     * class-loot only as fallback; (2) within a tier, the family
     * of the player's lagging track first when known; (3) level
     * closest to the reward's; (4) filename, deterministic.
     * Bound-wand candidates are never picked.
     */
    public static Candidate pickEquivalent(List<Candidate> candidates,
                                           Set<String> classWeaponSkills,
                                           int rewardLevel,
                                           String laggingSkill) {
        Candidate best = null;
        for (Candidate c : candidates) {
            if (c == null || c.skill() == null) continue;
            if (classWeaponSkills == null || !classWeaponSkills.contains(c.skill())) continue;
            if (isBoundWandCandidate(c.filename())) continue;
            if (best == null || compare(c, best, rewardLevel, laggingSkill) < 0) best = c;
        }
        return best;
    }

    /** Picks the equivalent restricted to ONE weapon skill
     *  (the quest reward CHOICE menu's per-family option),
     *  same authored-first ranking as pickEquivalent. */
    public static Candidate pickForSkill(List<Candidate> candidates,
                                         String skill, int rewardLevel) {
        if (skill == null) return null;
        return pickEquivalent(candidates, Set.of(skill), rewardLevel, null);
    }

    private static int compare(Candidate a, Candidate b, int rewardLevel, String laggingSkill) {
        if (a.classLoot() != b.classLoot()) return a.classLoot() ? 1 : -1; // authored first
        if (laggingSkill != null) {
            boolean aLag = laggingSkill.equals(a.skill()), bLag = laggingSkill.equals(b.skill());
            if (aLag != bLag) return aLag ? -1 : 1;
        }
        int da = Math.abs(a.level() - rewardLevel);
        int db = Math.abs(b.level() - rewardLevel);
        if (da != db) return Integer.compare(da, db);
        return a.filename().compareTo(b.filename());
    }

    /** The lagging foundation track: given the form's weapon-
     *  skill levels, the lowest-level weapon skill. Null when
     *  levels are unknown or tied at the minimum. For
     *  Spellcaster this is min(STAVES, WANDS)'s family. */
    public static String laggingSkill(Map<String, Integer> skillLevels, Set<String> classWeaponSkills) {
        if (skillLevels == null || classWeaponSkills == null) return null;
        String lag = null; int lagLvl = Integer.MAX_VALUE; boolean tied = false;
        for (String s : classWeaponSkills) {
            Integer lvl = skillLevels.get(s);
            if (lvl == null) continue;
            if (lvl < lagLvl) { lagLvl = lvl; lag = s; tied = false; }
            else if (lvl == lagLvl) { tied = true; }
        }
        return tied ? null : lag;
    }

    // ---------- naming rule ----------

    private static final Map<String, String> SKILL_NOUN = Map.ofEntries(
            Map.entry("SWORDS", "Sword"), Map.entry("AXES", "Axe"),
            Map.entry("MACES", "Mace"), Map.entry("SPEARS", "Spear"),
            Map.entry("HOES", "Scythe"), Map.entry("BOWS", "Bow"),
            Map.entry("CROSSBOWS", "Crossbow"), Map.entry("TRIDENTS", "Trident"),
            Map.entry("STAVES", "Staff"), Map.entry("WANDS", "Wand"));

    private static final List<String> WEAPON_WORDS = List.of(
            "Blade", "Sword", "Axe", "Mace", "Spear", "Scythe", "Bow",
            "Crossbow", "Trident", "Staff", "Wand", "Katana", "Dagger",
            "Sabre", "Saber", "Rapier", "Lance", "Halberd", "Glaive");

    /**
     * Renames a generated equivalent from the original reward's
     * name for the target skill: the first weapon word is
     * replaced by the target family's noun (Blade of X -> Staff
     * of X); a name with no weapon word (Earth Splitter) passes
     * unchanged — it now simply sits on the class's weapon.
     */
    public static String renamedEquivalent(String originalName, String targetSkill) {
        if (originalName == null) return null;
        String noun = SKILL_NOUN.get(targetSkill);
        if (noun == null) return originalName;
        return replaceWeaponWord(originalName, noun);
    }

    /** Applies the same weapon-word mapping to one lore line. */
    public static String renameLoreLine(String line, String targetSkill) {
        String noun = SKILL_NOUN.get(targetSkill);
        if (noun == null || line == null) return line;
        return replaceWeaponWord(line, noun);
    }

    private static String replaceWeaponWord(String line, String noun) {
        for (String w : WEAPON_WORDS) {
            int i = indexOfWord(line, w);
            if (i >= 0) return line.substring(0, i) + noun + line.substring(i + w.length());
        }
        return line;
    }

    private static int indexOfWord(String s, String w) {
        int from = 0;
        while (true) {
            int i = s.indexOf(w, from);
            if (i < 0) return -1;
            boolean leftOk = i == 0 || !Character.isLetter(s.charAt(i - 1));
            int end = i + w.length();
            boolean rightOk = end >= s.length() || !Character.isLetter(s.charAt(end));
            if (leftOk && rightOk) return i;
            from = i + 1;
        }
    }
}
