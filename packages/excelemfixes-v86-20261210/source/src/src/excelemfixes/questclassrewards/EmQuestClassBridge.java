package excelemfixes.questclassrewards;

import com.magmaguy.elitemobs.config.ClassLootSettingsConfig;
import com.magmaguy.elitemobs.items.ClassLootFamily;
import com.magmaguy.elitemobs.items.ClassLootSelection;
import com.magmaguy.elitemobs.items.customitems.CustomItem;
import com.magmaguy.elitemobs.items.itemconstructor.ClassLootItemConstructor;
import com.magmaguy.elitemobs.advancedcombat.classes.ClassFormDefinition;
import excelemfixes.casterxp.ClassFormTable;
import excelemfixes.casterxp.EmCasterBridge;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The ONLY quest-class-rewards class that touches EliteMobs
 * internals (the pack's guarded-seam pattern): every call is
 * wrapped so a moved EliteMobs class or a missing profile
 * reads as "stand down", never as an exception in the turn-in
 * path.
 */
public final class EmQuestClassBridge {

    private EmQuestClassBridge() {}

    private static final NamespacedKey CUSTOM_ITEM_ID =
            new NamespacedKey("elitemobs", "custom_item_id");

    /** The stamped EliteMobs custom-item template filename on
     *  a stack, or null when the stack is not an EM item. */
    public static String stampedItemFile(ItemStack stack) {
        try {
            if (stack == null || !stack.hasItemMeta()) return null;
            String v = stack.getItemMeta().getPersistentDataContainer()
                    .get(CUSTOM_ITEM_ID, PersistentDataType.STRING);
            if (v == null || v.isBlank()) return null;
            v = v.trim();
            return v.endsWith(".yml") ? v : v + ".yml";
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * The weapon skills the player's active class form fights
     * with: the form's foundation pair (minus ARMOR) plus its
     * catalogued weapon affinities. Empty when the form cannot
     * be resolved — callers stand down on empty.
     */
    public static Set<String> classWeaponSkills(Player player) {
        Set<String> out = new LinkedHashSet<>();
        try {
            String formId = EmCasterBridge.activeFormId(player.getUniqueId());
            if (formId != null) {
                String[] pair = ClassFormTable.pairOf(formId);
                if (pair != null) {
                    for (String s : pair) {
                        if (SwapPolicy.isWeaponSkill(s)) out.add(s);
                    }
                }
            }
            try {
                ClassFormDefinition def = ClassLootSelection.activeClass(player);
                if (def != null && def.weaponAffinities() != null) {
                    for (com.magmaguy.elitemobs.skills.SkillType st : def.weaponAffinities()) {
                        if (st != null && SwapPolicy.isWeaponSkill(st.name())) out.add(st.name());
                    }
                    if (def.foundationSkills() != null) {
                        for (com.magmaguy.elitemobs.skills.SkillType st :
                                new com.magmaguy.elitemobs.skills.SkillType[]{
                                        def.foundationSkills().first(),
                                        def.foundationSkills().second()}) {
                            if (st != null && SwapPolicy.isWeaponSkill(st.name())) out.add(st.name());
                        }
                    }
                }
            } catch (Throwable ignored) {
                // Affinities are a bonus source; the pair table
                // above is the audited floor.
            }
        } catch (Throwable t) {
            return Set.of();
        }
        return out;
    }

    /** Weapon skill name of a registered custom item, or null
     *  when the item is not a weapon. */
    public static String weaponSkillOf(CustomItem item) {
        try {
            if (item == null || item.getCustomItemsConfigFields() == null) return null;
            // The item's own stamped family wins (class-loot
            // templates carry one). Otherwise resolve from
            // material + weaponType ONLY: resolve's third arg is
            // a ClassLootFamily enum NAME, not the item's display
            // name — passing getName() there makes valueOf throw
            // for every authored unique and this method read null
            // for all of them (mirror proof, Dec 6, 2026: the
            // paid spear was never even classified).
            ClassLootFamily fam = item.getCustomItemsConfigFields().getClassLootFamily();
            if (fam == null) {
                fam = ClassLootFamily.resolve(
                        item.getCustomItemsConfigFields().getMaterial(),
                        item.getCustomItemsConfigFields().getWeaponType(),
                        null);
            }
            if (fam == null || !fam.isWeapon()) return null;
            return fam.skill() == null ? null : fam.skill().name();
        } catch (Throwable t) {
            return null;
        }
    }

    /** v75: the weapon skill a skill BOOK teaches, from its
     *  authored enchantment list ("freeminecraftmodels:multicast,1"
     *  -> WANDS via SwapPolicy's table). Null for non-books and
     *  for armor/utility books (class-neutral, pass untouched). */
    public static String bookSkillOf(CustomItem item) {
        try {
            if (item == null || item.getCustomItemsConfigFields() == null) return null;
            if (item.getCustomItemsConfigFields().getMaterial() != org.bukkit.Material.ENCHANTED_BOOK) return null;
            java.util.List<String> ench = item.getCustomItemsConfigFields().getEnchantments();
            if (ench == null) return null;
            java.util.List<String> keys = new ArrayList<>();
            for (String e : ench) {
                if (e == null) continue;
                int comma = e.indexOf(',');
                keys.add(comma >= 0 ? e.substring(0, comma) : e);
            }
            return SwapPolicy.bookSkillOf(keys);
        } catch (Throwable t) {
            return null;
        }
    }

    /** v75: every registered skill book as a swap candidate
     *  (skill = taught skill, level = item level tier). */
    public static List<SwapPolicy.Candidate> allBookCandidates() {
        List<SwapPolicy.Candidate> out = new ArrayList<>();
        try {
            for (java.util.Map.Entry<String, CustomItem> e : CustomItem.getCustomItems().entrySet()) {
                String skill = bookSkillOf(e.getValue());
                if (skill == null) continue;
                out.add(new SwapPolicy.Candidate(e.getKey(), skill, levelOf(e.getValue()), false));
            }
        } catch (Throwable t) {
            return List.of();
        }
        return out;
    }

    /** v75: live levels of the player's class weapon skills,
     *  for the lagging-track preference. Empty on any failure. */
    public static java.util.Map<String, Integer> weaponSkillLevels(Player player, Set<String> skills) {
        java.util.Map<String, Integer> out = new java.util.HashMap<>();
        try {
            for (String s : skills) {
                long xp = EmCasterBridge.readXp(player.getUniqueId(), s);
                out.put(s, EmCasterBridge.levelOf(xp));
            }
        } catch (Throwable t) {
            return java.util.Map.of();
        }
        return out;
    }

    /** v75 bound-wand guard on a GENERATED stack: refuse any
     *  stack whose name or lore marks it as a bound wand. */
    public static boolean isBoundWandStack(ItemStack stack) {
        try {
            if (stack == null || !stack.hasItemMeta()) return false;
            org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
            String name = meta.hasDisplayName() ? meta.getDisplayName().toLowerCase() : "";
            if (name.contains("bound wand")) return true;
            if (meta.hasLore() && meta.getLore() != null) {
                for (String line : meta.getLore()) {
                    if (line != null && line.toLowerCase().contains("bound wand")) return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return true; // unreadable meta: refuse, never risk it
        }
    }

    /** v75 naming rule: rename a GENERATED equivalent from the
     *  original reward (name + lore weapon words mapped to the
     *  target family). Authored uniques are never renamed —
     *  callers apply this only to class-loot fallbacks. */
    public static void applyRename(ItemStack stack, String originalName, String targetSkill) {
        try {
            if (stack == null || !stack.hasItemMeta() || originalName == null) return;
            org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
            String clean = org.bukkit.ChatColor.stripColor(originalName);
            meta.setDisplayName(org.bukkit.ChatColor.WHITE
                    + SwapPolicy.renamedEquivalent(clean, targetSkill));
            if (meta.hasLore() && meta.getLore() != null) {
                java.util.List<String> lore = new ArrayList<>();
                for (String line : meta.getLore()) {
                    String stripped = org.bukkit.ChatColor.stripColor(line);
                    lore.add(org.bukkit.ChatColor.GRAY
                            + SwapPolicy.renameLoreLine(stripped, targetSkill));
                }
                meta.setLore(lore);
            }
            stack.setItemMeta(meta);
        } catch (Throwable ignored) {
            // Rename is presentation; a failure leaves the
            // generated item's own name, never blocks the swap.
        }
    }

    /** Authored display name of a registered custom item, or its filename. */
    public static String displayNameOf(String filename) {
        try {
            CustomItem item = customItem(filename);
            if (item != null && item.getCustomItemsConfigFields() != null
                    && item.getCustomItemsConfigFields().getName() != null) {
                return item.getCustomItemsConfigFields().getName();
            }
        } catch (Throwable ignored) {}
        return filename;
    }

    public static CustomItem customItem(String filename) {
        try {
            return CustomItem.getCustomItem(filename);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int levelOf(CustomItem item) {
        try {
            return item == null ? 0 : item.getItemLevel();
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Every registered custom item as a swap candidate. */
    public static List<SwapPolicy.Candidate> allCandidates() {
        List<SwapPolicy.Candidate> out = new ArrayList<>();
        try {
            for (java.util.Map.Entry<String, CustomItem> e : CustomItem.getCustomItems().entrySet()) {
                CustomItem item = e.getValue();
                String skill = weaponSkillOf(item);
                if (skill == null) continue;
                boolean classLoot = item.getItemType() == CustomItem.ItemType.CLASS_LOOT;
                out.add(new SwapPolicy.Candidate(e.getKey(), skill, levelOf(item), classLoot));
            }
        } catch (Throwable t) {
            return List.of();
        }
        return out;
    }

    /**
     * Generates the equivalent stack for a picked candidate:
     * class-loot templates go through EliteMobs' own class
     * loot constructor (stats generated for this player's
     * class at the reward's level, exactly as a boss drop
     * would generate them); authored uniques generate their
     * authored stack at the reward's level.
     */
    public static ItemStack generateEquivalent(SwapPolicy.Candidate cand, int level, Player player) {
        try {
            CustomItem item = customItem(cand.filename());
            if (item == null) return null;
            if (cand.classLoot()) {
                ItemStack s = ClassLootItemConstructor.construct(item, Math.max(1, level),
                        ClassLootSettingsConfig.Difficulty.NORMAL,
                        ClassLootSettingsConfig.Rank.BOSS, null, player);
                if (s != null) return s;
            }
            return item.generateItemStack(Math.max(1, level), player, null);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Parses the filename rewards out of a quest's
     * customRewards list entries ("filename=x.yml,
     * amount=1, chance=1" shapes). Material/currency entries
     * are ignored by design.
     */
    public static List<String> rewardFilenames(List<String> customRewards) {
        List<String> out = new ArrayList<>();
        if (customRewards == null) return out;
        for (String entry : customRewards) {
            if (entry == null) continue;
            // Entries are delimiter lists in either shape:
            // "filename=x.yml, amount=1, chance=1" (EM-normalized)
            // or "filename=x.yml:amount=1:chance=1" (raw quest
            // YAML form). Tokenize on BOTH delimiters — splitting
            // on "," alone leaves ":amount=1:chance=1" glued to
            // the filename, the registry lookup misses, and the
            // reward reads as unclassifiable (mirror proof,
            // Dec 6, 2026).
            for (String part : entry.split("[,:]")) {
                String p = part.trim();
                if (p.startsWith("filename=")) {
                    String f = p.substring("filename=".length()).trim();
                    if (!f.isEmpty()) out.add(f);
                }
            }
        }
        return out;
    }
}
