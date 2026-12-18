package excelemfixes.rewardsinbox;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * One reward source the Rewards Inbox shows (v87, Mike's call
 * Dec 10, 2026: "one inbox over both boxes ... make sure it's
 * future proof").
 *
 * A provider is a DISPLAY WRAPPER over a claim path that already
 * exists and already owns its storage: it reads what is waiting
 * for a player and routes a claim into that source's own proven
 * delivery path. It never stores anything itself and never
 * invents a second way to deliver an item.
 *
 * Adding a reward source = write ONE class implementing this
 * interface (constructor taking a {@link ProviderContext}) and
 * add its one line to {@link RewardProviders#all}. Nothing else
 * changes: the inbox screen, the login reminder, the mid-session
 * count and the Excel menu count all read the
 * {@link RewardRegistry}, never a provider directly. A provider
 * must never add a player-facing box, command or inventory of
 * its own — the inbox is the one place players look.
 *
 * Its config toggle is {@code modules.rewards-inbox.providers.<id>.enabled}
 * (default on).
 */
public interface RewardProvider {

    /** Stable id, e.g. "boss-loot-pouch" — the config key. */
    String id();

    /** Plain name of the source for logs and /rewards status. */
    String displayName();

    /**
     * Whether the source's own system is present and answering
     * right now (its plugin or module is enabled). An unavailable
     * provider is skipped: it counts zero and lists nothing.
     */
    boolean isAvailable();

    /** Everything waiting for this player, oldest first where known. */
    List<WaitingReward> waiting(UUID player);

    /** How many rewards are waiting (the reminder / menu count). */
    default int waitingCount(UUID player) {
        return waiting(player).size();
    }

    /**
     * Claim one waiting reward through the source's own path.
     * Called exactly once per player request; a reward that is no
     * longer waiting answers {@link ClaimOutcome.Status#ALREADY_CLAIMED}.
     */
    ClaimOutcome claimOne(Player player, String rewardId);

    /** Claim everything this source holds for the player, through
     *  the source's own "claim everything" path. */
    ClaimOutcome claimAll(Player player);
}
