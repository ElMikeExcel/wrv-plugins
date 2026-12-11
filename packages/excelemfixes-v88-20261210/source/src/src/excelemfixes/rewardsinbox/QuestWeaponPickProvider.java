package excelemfixes.rewardsinbox;

import excelemfixes.questclassrewards.PendingChoiceStore;
import excelemfixes.questclassrewards.QuestClassRewardsModule;
import excelemfixes.questclassrewards.RewardChoiceMenu;
import excelemfixes.shared.ItemNames;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Provider: quest weapon rewards waiting for the player's pick (the
 * quest-class-rewards module's pending choices). Every notice that
 * module sends says these are "saved in /rewardschest", and the
 * brief lists them among the rewards chest's contents, so they are
 * shown with the rewards chest's label.
 *
 * A pick is a choice, not a hand-over: claiming opens the module's
 * existing pick-your-weapon screen (/rewardchoice — Java chest GUI or
 * Bedrock form, with its own confirm step), which delivers through
 * its own path. That screen always starts from the OLDEST waiting
 * pick, as it did before v87.
 */
public final class QuestWeaponPickProvider implements RewardProvider {

    public static final String ID = "quest-weapon-picks";
    public static final String LABEL = "Rewards chest — quest weapon pick";

    /** The quest-class-rewards side this provider wraps. */
    public interface Picks {
        List<PendingChoiceStore.Choice> pending(UUID player);
        void openPicker(Player player);
    }

    private final Supplier<Picks> picks;

    /** Production: the live quest-class-rewards module, looked up per call. */
    public QuestWeaponPickProvider(ProviderContext ctx) {
        this(() -> {
            if (!(ctx.module("quest-class-rewards") instanceof QuestClassRewardsModule m)) return null;
            PendingChoiceStore store = m.choiceStore();
            RewardChoiceMenu menu = m.choiceMenu();
            if (store == null || menu == null) return null;
            return new Picks() {
                @Override public List<PendingChoiceStore.Choice> pending(UUID player) {
                    return store.pendingFor(player);
                }
                @Override public void openPicker(Player player) {
                    menu.openMenu(player);
                }
            };
        });
    }

    /** Test seam (null = picks are off). */
    public QuestWeaponPickProvider(Supplier<Picks> picks) {
        this.picks = picks;
    }

    @Override public String id() { return ID; }
    @Override public String displayName() { return "Quest weapon picks"; }
    @Override public boolean isAvailable() { return picks.get() != null; }

    @Override
    public List<WaitingReward> waiting(UUID player) {
        Picks p = picks.get();
        List<WaitingReward> out = new ArrayList<>();
        if (p == null || player == null) return out;
        for (PendingChoiceStore.Choice c : p.pending(player)) {
            out.add(new WaitingReward(ID, c.key(), nameOf(c), LABEL,
                    c.createdEpochMs(), "IRON_SWORD", true));
        }
        return out;
    }

    @Override
    public int waitingCount(UUID player) {
        Picks p = picks.get();
        return p == null || player == null ? 0 : p.pending(player).size();
    }

    static String nameOf(PendingChoiceStore.Choice c) {
        String n = c.rewardName() == null ? "" : excelemfixes.shared.TextUtil.plain(c.rewardName());
        if (n.isBlank()) {
            String file = c.rewardFile() == null ? "" : c.rewardFile().replaceAll("(?i)\\.yml$", "");
            n = ItemNames.prettyMaterial(file);
        }
        return "Pick your weapon: " + n;
    }

    @Override
    public ClaimOutcome claimOne(Player player, String rewardId) {
        Picks p = picks.get();
        if (p == null) return ClaimOutcome.unavailable();
        boolean waiting = false;
        for (PendingChoiceStore.Choice c : p.pending(player.getUniqueId())) {
            if (c.key().equals(rewardId)) { waiting = true; break; }
        }
        if (!waiting) return ClaimOutcome.alreadyClaimed();
        return handoff(p, player);
    }

    @Override
    public ClaimOutcome claimAll(Player player) {
        Picks p = picks.get();
        if (p == null) return ClaimOutcome.unavailable();
        if (p.pending(player.getUniqueId()).isEmpty()) return ClaimOutcome.nothing();
        return handoff(p, player);
    }

    private static ClaimOutcome handoff(Picks p, Player player) {
        return ClaimOutcome.opensSource("Pick the weapon you want, then confirm it.",
                () -> p.openPicker(player));
    }
}
