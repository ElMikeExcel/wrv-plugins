package excelemfixes.rewardsinbox;

import excelemfixes.ExcelEMFixes;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * PlaceholderAPI expansion (identifier "excelrewards"), registered
 * only when PlaceholderAPI is installed (softdepend) — the Excel
 * menu's Rewards button reads its waiting count from here (the
 * ExcelMenu registry-entry pattern: status-placeholder + states).
 * Every value comes from the inbox registry, so a new provider is
 * counted with no change here.
 *
 *   %excelrewards_waiting% -> "3"
 *   %excelrewards_status%  -> "waiting" / "none"
 *   %excelrewards_button%  -> "Rewards (3 waiting)" / "Rewards"
 *
 * Styled after GuildGateExpansion (the house pattern).
 */
public class RewardsInboxExpansion extends PlaceholderExpansion {

    private final RewardsInboxModule module;

    public RewardsInboxExpansion(RewardsInboxModule module) {
        this.module = module;
    }

    @Override
    public String getIdentifier() {
        return "excelrewards";
    }

    @Override
    public String getAuthor() {
        return "WinkReyesValley";
    }

    @Override
    public String getVersion() {
        return ExcelEMFixes.VERSION;
    }

    @Override
    public boolean persist() {
        return true; // survive /papi reload
    }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        int waiting = 0;
        if (player != null && module.registry() != null) {
            waiting = module.registry().totalWaiting(player.getUniqueId());
        }
        switch (params.toLowerCase(Locale.ROOT)) {
            case "waiting":
                return String.valueOf(waiting);
            case "status":
                return waiting > 0 ? "waiting" : "none";
            case "button":
                return buttonLabel(waiting);
            default:
                return null;
        }
    }

    /** The menu button's label: the count only when something waits. */
    public static String buttonLabel(int waiting) {
        return waiting > 0 ? "Rewards (" + waiting + " waiting)" : "Rewards";
    }
}
