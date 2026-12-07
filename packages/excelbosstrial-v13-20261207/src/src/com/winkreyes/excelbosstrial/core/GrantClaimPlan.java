/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.core;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/**
 * 0.2.11: the pure half of /bosstrial grantclaim — validate the
 * console input (material name + count) and the stack-splitting
 * arithmetic, so garbage is rejected with NO state change before
 * anything reaches the claims store. The adapter
 * (ExcelBossTrial.handleGrantClaim) resolves the player, checks
 * Material.isItem() (registry-bound in Paper 26, so it cannot live
 * in this Bukkit-free layer), splits with split(), and writes the
 * claim through TeamClaims.
 *
 * The count bound is a sanity bound, not a balance knob: a grant
 * is a remediation for an owed set, and 64 stacks of 64 is beyond
 * any plausible one. The command's on/off toggle is the config
 * key (commands.grantclaim-enabled).
 */
public final class GrantClaimPlan {

    /** The largest grant: 64 stacks x 64 items. */
    public static final int MAX_COUNT = 64 * 64;

    /** Why a parse failed (the adapter words the console error). */
    public enum Error { MATERIAL, COUNT }

    /** A validated grant: the material and the total count. */
    public record Plan(Material material, int count) {
    }

    /** Parse outcome: exactly one of plan / error is non-null. */
    public record Result(Plan plan, Error error) {
        public boolean ok() {
            return plan != null;
        }
    }

    private GrantClaimPlan() {
    }

    /**
     * Validate a material name and a count. The name must resolve
     * (Material.matchMaterial) and must not be air. The count must
     * be a plain integer in 1..MAX_COUNT.
     */
    public static Result parse(String materialName, String countText) {
        Material material = materialName == null
                ? null : Material.matchMaterial(materialName.strip());
        if (material == null || material == Material.AIR
                || material == Material.CAVE_AIR || material == Material.VOID_AIR) {
            return new Result(null, Error.MATERIAL);
        }
        int count;
        try {
            count = Integer.parseInt(countText == null ? "" : countText.strip());
        } catch (NumberFormatException notANumber) {
            return new Result(null, Error.COUNT);
        }
        if (count < 1 || count > MAX_COUNT) {
            return new Result(null, Error.COUNT);
        }
        return new Result(new Plan(material, count), null);
    }

    /** 0.4.0 (PM-10): the signature form's mode word -
     *  {@code grantclaim <player> signature <chapter>} grants the
     *  chapter's signature set instead of a raw material (the
     *  Nov 7 gap: an owed signature could not be remediated at
     *  all - grantclaim only spoke materials). */
    public static boolean isSignatureForm(String modeWord) {
        return modeWord != null && modeWord.strip().equalsIgnoreCase("signature");
    }

    /** 0.5.8: the emloot form's mode word -
     *  {@code grantclaim <player> emloot <loot-file> [count]}
     *  credits a genuine EliteMobs custom item (Mike, Nov 24,
     *  2026: item returns ride the bossrewards chest, and an
     *  owed EM item could not be credited at all - grantclaim
     *  spoke only vanilla materials and BossTrial's own seal
     *  sets, and EM's own loot give needs the recipient online
     *  standing in front of it). */
    public static boolean isEmLootForm(String modeWord) {
        return modeWord != null && modeWord.strip().equalsIgnoreCase("emloot");
    }

    /** Why an emloot parse failed (the adapter words the error). */
    public enum EmLootError { LOOT_FILE, COUNT }

    /** A validated emloot grant: the loot file and total count. */
    public record EmLootPlan(String lootFile, int count) {
    }

    /** EmLoot parse outcome: exactly one of plan / error non-null. */
    public record EmLootResult(EmLootPlan plan, EmLootError error) {
        public boolean ok() {
            return plan != null;
        }
    }

    /**
     * Validate an emloot grant: a bare EliteMobs custom-item
     * file name (no path separators - the adapter resolves it
     * against EM's own registry, which is the authority on
     * whether the file exists, exactly as Material.isItem()
     * stays adapter-side for the material form) and a count in
     * 1..MAX_COUNT. The count word may be null (the form's
     * [count] is optional): null means 1.
     */
    public static EmLootResult parseEmLoot(String lootFile, String countText) {
        String file = lootFile == null ? "" : lootFile.strip();
        if (file.isEmpty() || file.indexOf('/') >= 0 || file.indexOf('\\') >= 0) {
            return new EmLootResult(null, EmLootError.LOOT_FILE);
        }
        int count = 1;
        if (countText != null) {
            try {
                count = Integer.parseInt(countText.strip());
            } catch (NumberFormatException notANumber) {
                return new EmLootResult(null, EmLootError.COUNT);
            }
            if (count < 1 || count > MAX_COUNT) {
                return new EmLootResult(null, EmLootError.COUNT);
            }
        }
        return new EmLootResult(new EmLootPlan(file, count), null);
    }

    /** 0.5.11: the fmm form's mode word -
     *  {@code grantclaim <player> fmm <fmm-item-id> [count]}
     *  credits a genuine FreeMinecraftModels custom item
     *  (Mike, Dec 3, 2026: the Christmas Item Pack U2 set is
     *  owed into every player's rewards chest, and an FMM item
     *  could not be credited at all - grantclaim spoke only
     *  vanilla materials, BossTrial's own seal sets and EM
     *  loot, and FMM's own giveitem is player-only and lands
     *  in the caller's inventory, never another account's
     *  claims). */
    public static boolean isFmmForm(String modeWord) {
        return modeWord != null && modeWord.strip().equalsIgnoreCase("fmm");
    }

    /** Why an fmm parse failed (the adapter words the error). */
    public enum FmmError { ITEM_ID, COUNT }

    /** A validated fmm grant: the item id and total count. */
    public record FmmPlan(String itemId, int count) {
    }

    /** Fmm parse outcome: exactly one of plan / error non-null. */
    public record FmmResult(FmmPlan plan, FmmError error) {
        public boolean ok() {
            return plan != null;
        }
    }

    /**
     * Validate an fmm grant: a bare FMM item id (letters,
     * digits, underscore, hyphen, dot - no path separators,
     * no whitespace; the adapter resolves it against FMM's
     * own item-definition registry, which is the authority
     * on whether the id exists) and a count in 1..MAX_COUNT.
     * The count word may be null (the form's [count] is
     * optional): null means 1.
     */
    public static FmmResult parseFmm(String itemId, String countText) {
        String id = itemId == null ? "" : itemId.strip();
        if (id.isEmpty() || id.indexOf('/') >= 0 || id.indexOf('\\') >= 0
                || id.chars().anyMatch(Character::isWhitespace)) {
            return new FmmResult(null, FmmError.ITEM_ID);
        }
        int count = 1;
        if (countText != null) {
            try {
                count = Integer.parseInt(countText.strip());
            } catch (NumberFormatException notANumber) {
                return new FmmResult(null, FmmError.COUNT);
            }
            if (count < 1 || count > MAX_COUNT) {
                return new FmmResult(null, FmmError.COUNT);
            }
        }
        return new FmmResult(new FmmPlan(id, count), null);
    }

    /** 0.4.0 (PM-10): whether the chapter word names the raid
     *  signature - the RaidStandard shield, which is not a
     *  SealLoot table entry and takes its own adapter path. */
    public static boolean isRaidSignature(String chapterWord) {
        return chapterWord != null && chapterWord.strip().equalsIgnoreCase("raid");
    }

    /** 0.4.0 (PM-10): resolve a signature chapter word to its
     *  chapter (the friendly aliases dragon/elder included), or
     *  null when the word names no loot chapter. */
    public static BossKind signatureChapter(String chapterWord) {
        if (chapterWord == null) {
            return null;
        }
        String word = chapterWord.strip().toLowerCase(java.util.Locale.ROOT);
        return switch (word) {
            case "dragon" -> BossKind.ENDER_DRAGON;
            case "elder" -> BossKind.ELDER_GUARDIAN;
            default -> BossKind.fromSealId(word);
        };
    }

    /**
     * Split a validated count into stack sizes of at most maxStack
     * (the material's own maximum, supplied by the adapter): 130 at
     * 64 -> [64, 64, 2]; 3 at 1 -> [1, 1, 1].
     */
    public static List<Integer> split(int count, int maxStack) {
        int step = Math.max(1, maxStack);
        List<Integer> sizes = new ArrayList<>();
        for (int left = count; left > 0; left -= step) {
            sizes.add(Math.min(step, left));
        }
        return List.copyOf(sizes);
    }

    /** v13: the emlootlevel form's mode word -
     *  {@code grantclaim <player> emlootlevel <loot-file> <level> <key>}
     *  credits ONE class-loot item generated at an explicit level,
     *  exactly once per key (the retro-grant route: the plain emloot
     *  form cannot set a level - its trailing word is a count - and
     *  carries no exactly-once key). */
    public static boolean isEmLootLevelForm(String modeWord) {
        return modeWord != null && modeWord.strip().equalsIgnoreCase("emlootlevel");
    }

    /** Why an emlootlevel parse failed. */
    public enum EmLootLevelError { LOOT_FILE, LEVEL, KEY }

    /** A validated emlootlevel grant: loot file, level, once-key. */
    public record EmLootLevelPlan(String lootFile, int level, String key) {
    }

    /** EmLootLevel parse outcome: exactly one of plan / error non-null. */
    public record EmLootLevelResult(EmLootLevelPlan plan, EmLootLevelError error) {
        public boolean ok() {
            return plan != null;
        }
    }

    /** The highest level an emlootlevel grant may build at. */
    public static final int MAX_LEVEL = 250;

    /**
     * Validate an emlootlevel grant: a bare loot file name (as the
     * emloot form), a level in 1..MAX_LEVEL, and a once-key naming
     * the (quest, reward) pair this grant pays - key convention
     * {@code <quest-file>:<reward-file>}; the key charset excludes
     * whitespace and slashes so the key can ride the claims
     * ledger's scope/run ids verbatim (its valid() forbids '/').
     */
    public static EmLootLevelResult parseEmLootLevel(String lootFile, String levelText, String keyText) {
        String file = lootFile == null ? "" : lootFile.strip();
        if (file.isEmpty() || file.indexOf('/') >= 0 || file.indexOf('\\') >= 0) {
            return new EmLootLevelResult(null, EmLootLevelError.LOOT_FILE);
        }
        int level;
        try {
            level = Integer.parseInt(levelText == null ? "" : levelText.strip());
        } catch (NumberFormatException notANumber) {
            return new EmLootLevelResult(null, EmLootLevelError.LEVEL);
        }
        if (level < 1 || level > MAX_LEVEL) {
            return new EmLootLevelResult(null, EmLootLevelError.LEVEL);
        }
        String key = keyText == null ? "" : keyText.strip();
        if (key.isEmpty() || key.length() > 120
                || key.chars().anyMatch(c -> Character.isWhitespace(c) || c == '/' || c == '\\')) {
            return new EmLootLevelResult(null, EmLootLevelError.KEY);
        }
        return new EmLootLevelResult(new EmLootLevelPlan(file, level, key), null);
    }

    /** The claims-ledger once-scope for a retro grant: one scope
     *  per (player, key), so a repeat invocation for the same
     *  player and key is a no-op and a different player or key is
     *  a different grant. Length stays inside the ledger's
     *  200-char id bound for any validated key. */
    public static String retroScope(java.util.UUID owner, String key) {
        return "retrogrant:" + owner + ":" + key;
    }
}
