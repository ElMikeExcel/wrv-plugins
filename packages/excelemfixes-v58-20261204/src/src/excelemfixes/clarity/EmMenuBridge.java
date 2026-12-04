package excelemfixes.clarity;

import com.magmaguy.elitemobs.economy.EconomyHandler;
import com.magmaguy.elitemobs.menus.CustomShopMenu;
import com.magmaguy.elitemobs.menus.EliteScrollMenu;
import com.magmaguy.elitemobs.menus.ItemEnchantmentMenu;
import com.magmaguy.elitemobs.menus.ProceduralShopMenu;
import com.magmaguy.elitemobs.menus.RepairMenu;
import com.magmaguy.elitemobs.menus.SkillBonusMenu;
import com.magmaguy.elitemobs.menus.UnbindMenu;
import com.magmaguy.elitemobs.playerdata.database.PlayerData;
import com.magmaguy.elitemobs.quests.Quest;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Bridge to EliteMobs' own menu openers. EliteMobs is a
 * compile-time-only dependency (the pack's libs jar), and this
 * class is only loaded when a clarity route actually opens an
 * EliteMobs screen; the caller checks that EliteMobs is present
 * and enabled first and catches linkage failures, so a future
 * EliteMobs that moves these classes degrades to the fallback
 * hint instead of breaking the module — the same isolation as
 * the quest-destinations module's EmQuestData reader.
 *
 * Why this exists: EliteMobs' normal /em menu is a dialog whose
 * Skills page renders levels and XP as plain text — there is
 * nothing to click, and no way from it to the skill-bonus claim
 * screens (verified against the EliteMobs 10.9.14 jar, Nov 24,
 * 2026: the dialog Skills page builder never opens a menu; the
 * claim screens live only in the chest-style menu tree). The
 * public static below is the exact opener EliteMobs' own
 * chest-style status menu uses for its Skills item.
 *
 * v49: the shop and gear screens join the bridge. Their /em
 * commands (shop custom, shop dynamic, repair, enchant, scroll,
 * unbind) all run EliteMobs' Adventurers Guild teleport check
 * first and teleport the player to the guild instead of opening
 * the screen whenever EliteMobs decides the player is not at
 * the guild hub — the BOT-1 burn-down walk (Nov 24, 2026) hit
 * exactly that on every one of these routes — and the set-shop
 * command additionally carried a permission node regular
 * players do not hold. Each opener below is the exact call the
 * matching EliteMobs command makes after its guild check
 * (verified against the live EliteMobs 10.9.18 jar, Dec 2,
 * 2026). The bridge also answers the two chat routes whose
 * commands cannot work at all: /em quest check requires a
 * quest ID argument (an internal per-quest command, not a
 * quest list) and /em money check opens EliteMobs' status
 * screen instead of printing the balance under this server's
 * EliteMobs settings (otherCommandsLeadToEMStatusMenu), so
 * the quest list and the coin balance are read straight from
 * EliteMobs' own data — PlayerData's quest list and
 * EconomyHandler, the same calls EliteMobs' own commands use.
 */
public final class EmMenuBridge {

    private EmMenuBridge() {}

    /** Opens EliteMobs' skill-bonus weapon-select screen; the
     *  player then picks a skill to reach that skill's bonus
     *  screen, where [UNLOCKED] picks are clicked on. */
    public static void openSkillBonusMenu(Player player) {
        SkillBonusMenu.openWeaponSelectMenu(player);
    }

    /** The set shop (EliteMobs' custom shop) — the exact call
     *  ShopCustomCommand makes after its guild check. */
    public static void openCustomShop(Player player) {
        CustomShopMenu.customShopInitializer(player);
    }

    /** The rolling shop (EliteMobs' procedural / dynamic shop)
     *  — the exact call ShopDynamicCommand makes after its
     *  guild check. */
    public static void openDynamicShop(Player player) {
        ProceduralShopMenu.shopInitializer(player);
    }

    /** The repair screen — the exact calls RepairCommand makes
     *  after its guild check. */
    public static void openRepairMenu(Player player) {
        new RepairMenu().constructRepairMenu(player);
    }

    /** The enchant screen — the exact call EnchantCommand makes
     *  after its guild check. */
    public static void openEnchantMenu(Player player) {
        new ItemEnchantmentMenu(player);
    }

    /** The elite scroll screen — the exact call
     *  EliteScrollCommand makes after its guild check. */
    public static void openEliteScrollMenu(Player player) {
        new EliteScrollMenu(player);
    }

    /** The unbind screen — the exact calls UnbindCommand makes
     *  after its guild check. */
    public static void openUnbindMenu(Player player) {
        new UnbindMenu().constructUnbinderMenu(player);
    }

    /** The player's active quest names, EliteMobs' own quest
     *  list for the player (custom and dynamic quests alike) —
     *  the data /em quest check <questID> reads one quest from. */
    public static List<String> activeQuestNames(Player player) {
        List<Quest> quests = PlayerData.getQuests(player.getUniqueId());
        List<String> names = new ArrayList<>();
        if (quests == null) return names;
        for (Quest quest : quests) {
            String name = quest.getQuestName();
            if (name != null && !name.isBlank()) names.add(name);
        }
        return names;
    }

    /** The player's Elite Coin balance, formatted exactly as
     *  EliteMobs formats it — the same EconomyHandler calls
     *  EliteMobs' own wallet command uses. */
    public static String eliteCoinBalance(Player player) {
        return EconomyHandler.formatCurrency(
                EconomyHandler.checkCurrency(player.getUniqueId()));
    }
}
