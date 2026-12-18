package excelemfixes.rewardsinbox;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * THE registry every inbox surface reads — the inbox screen, the
 * login reminder, the menu count (PlaceholderAPI) and the /rewards
 * status line all ask this class, never a provider directly, so a
 * provider added to {@link RewardProviders} shows up everywhere at
 * once with no other code change.
 *
 * Fail-soft per provider: a provider that throws or is unavailable
 * counts zero and lists nothing (logged), and the other providers
 * still answer — one broken source never blanks the inbox or a
 * login. Claims are routed to exactly one provider, exactly once
 * per request; "claim all" calls each enabled provider's own
 * claim-all exactly once, in registry order.
 *
 * Pure Java apart from the Player type the claim calls pass
 * through, so it is plain-JVM tested (RewardsInboxHarness).
 */
public final class RewardRegistry {

    private final Map<String, RewardProvider> providers = new LinkedHashMap<>();
    private final Logger log;

    /** @param enabledIds provider ids switched on in config (null = all) */
    public RewardRegistry(List<RewardProvider> all, Set<String> enabledIds, Logger log) {
        this.log = log;
        for (RewardProvider p : all) {
            if (p == null) continue;
            if (enabledIds != null && !enabledIds.contains(p.id())) continue;
            providers.putIfAbsent(p.id(), p);
        }
    }

    /** The enabled providers, in registry order. */
    public List<RewardProvider> providers() {
        return Collections.unmodifiableList(new ArrayList<>(providers.values()));
    }

    public RewardProvider provider(String id) {
        return id == null ? null : providers.get(id);
    }

    // -------------------------------------------------------------- reads

    /** Total waiting across every enabled, available provider. */
    public int totalWaiting(UUID player) {
        int total = 0;
        for (RewardProvider p : providers.values()) {
            total += countOf(p, player);
        }
        return total;
    }

    /** Per-provider counts (id -> count), registry order. */
    public Map<String, Integer> countsByProvider(UUID player) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (RewardProvider p : providers.values()) {
            out.put(p.id(), countOf(p, player));
        }
        return out;
    }

    /**
     * Every waiting reward from every provider, oldest first
     * (unknown arrival times sort first — they have waited longest),
     * registry order breaking ties.
     */
    public List<WaitingReward> allWaiting(UUID player) {
        List<WaitingReward> out = new ArrayList<>();
        for (RewardProvider p : providers.values()) {
            out.addAll(listOf(p, player));
        }
        List<String> order = new ArrayList<>(providers.keySet());
        out.sort(Comparator.comparingLong(WaitingReward::arrivedMillis)
                .thenComparingInt(r -> order.indexOf(r.providerId())));
        return out;
    }

    private int countOf(RewardProvider p, UUID player) {
        try {
            if (!p.isAvailable()) return 0;
            return Math.max(0, p.waitingCount(player));
        } catch (RuntimeException e) {
            warn("count", p, e);
            return 0;
        }
    }

    private List<WaitingReward> listOf(RewardProvider p, UUID player) {
        try {
            if (!p.isAvailable()) return List.of();
            List<WaitingReward> rows = p.waiting(player);
            if (rows == null) return List.of();
            List<WaitingReward> own = new ArrayList<>();
            for (WaitingReward r : rows) {
                // A provider may only list its own rewards: the id
                // is what routes the claim back to it.
                if (r != null && p.id().equals(r.providerId())) own.add(r);
            }
            return own;
        } catch (RuntimeException e) {
            warn("list", p, e);
            return List.of();
        }
    }

    // ------------------------------------------------------------- claims

    /** Routes one claim to exactly the owning provider, once. */
    public ClaimOutcome claimOne(Player player, String providerId, String rewardId) {
        RewardProvider p = providers.get(providerId);
        if (p == null) return ClaimOutcome.unavailable();
        try {
            if (!p.isAvailable()) return ClaimOutcome.unavailable();
            ClaimOutcome out = p.claimOne(player, rewardId);
            return out == null ? ClaimOutcome.unavailable() : out;
        } catch (RuntimeException e) {
            warn("claim", p, e);
            return ClaimOutcome.unavailable();
        }
    }

    /** Calls each enabled, available provider's claim-all exactly once. */
    public List<ClaimOutcome> claimAll(Player player) {
        List<ClaimOutcome> outs = new ArrayList<>();
        for (RewardProvider p : providers.values()) {
            try {
                if (!p.isAvailable()) continue;
                if (p.waitingCount(player.getUniqueId()) <= 0) continue;
                ClaimOutcome out = p.claimAll(player);
                outs.add(out == null ? ClaimOutcome.unavailable() : out);
            } catch (RuntimeException e) {
                warn("claim-all", p, e);
                outs.add(ClaimOutcome.unavailable());
            }
        }
        return outs;
    }

    private void warn(String what, RewardProvider p, RuntimeException e) {
        if (log != null) {
            log.warning("Rewards Inbox: provider " + p.id() + " " + what
                    + " failed: " + e);
        }
    }
}
