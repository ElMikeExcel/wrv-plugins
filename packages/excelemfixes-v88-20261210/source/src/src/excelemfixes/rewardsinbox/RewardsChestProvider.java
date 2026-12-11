package excelemfixes.rewardsinbox;

import excelemfixes.shared.ItemNames;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.nio.file.Files;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Provider: ExcelBossTrial's rewards chest (/rewardschest) — boss
 * fight rewards, gear-set grants, farmable grants and Vault picks,
 * all stored as BossTrial claims in team-rewards.dat.
 *
 * Reads: the claims file is read back fresh from disk the same way
 * the gear-sets ClaimRouter verifies a grant (never written, never
 * locked; fail-closed — see {@link RewardsChestFile}).
 *
 * Claims: BossTrial is the claims file's single writer and the only
 * code that can hand a claim over and mark it DELIVERED exactly once
 * (its ledger's OWED -> PENDING -> DELIVERED attempt machine, with
 * its inventory-safety and full-inventory checks). So a claim here
 * never touches the file: it opens BossTrial's own rewards chest
 * screen for the player — the same screen /rewardschest opened in
 * v86 — and the player takes the reward there. The gear-sets
 * grant route (ClaimRouter's verified grantclaim dispatch, which is
 * how these items ARRIVE in the chest) is not called or changed.
 * A claim that is no longer waiting on read-back is refused before
 * anything opens.
 */
public final class RewardsChestProvider implements RewardProvider {

    public static final String ID = "rewards-chest";

    /** The BossTrial side this provider wraps. */
    public interface Chest {
        /** True while ExcelBossTrial is enabled. */
        boolean present();
        /** Fresh read of team-rewards.dat (null when absent/unreadable). */
        byte[] readClaimsFile();
        /** Plain name of one reward unit's item payload. */
        String unitName(String payload);
        /** Java-menu icon of one unit's item, or null. */
        String unitIcon(String payload);
        /** Opens BossTrial's own rewards chest screen; false if it would not open. */
        boolean openChest(Player player);
    }

    private final Chest chest;
    private final ZoneId zone;

    /** Production: BossTrial's claims file and its own chest screen. */
    public RewardsChestProvider(ProviderContext ctx) {
        this(new LiveChest(ctx), ZoneId.systemDefault());
    }

    /** Test seam. */
    public RewardsChestProvider(Chest chest, ZoneId zone) {
        this.chest = chest;
        this.zone = zone;
    }

    @Override public String id() { return ID; }
    @Override public String displayName() { return "Rewards chest"; }
    @Override public boolean isAvailable() { return chest.present(); }

    @Override
    public List<WaitingReward> waiting(UUID player) {
        List<WaitingReward> out = new ArrayList<>();
        for (RewardsChestFile.Claim c : RewardsChestFile.waitingFor(chest.readClaimsFile(), player)) {
            String first = c.payloads().get(0);
            String name = chest.unitName(first);
            if (c.payloads().size() > 1) {
                name = name + " and " + (c.payloads().size() - 1) + " more";
            }
            out.add(new WaitingReward(ID, c.id(), name, RewardsChestFile.sourceLabel(c),
                    RewardsChestFile.arrivedMillis(c, zone), chest.unitIcon(first), true));
        }
        return out;
    }

    @Override
    public int waitingCount(UUID player) {
        return RewardsChestFile.waitingFor(chest.readClaimsFile(), player).size();
    }

    @Override
    public ClaimOutcome claimOne(Player player, String rewardId) {
        boolean stillWaiting = false;
        for (RewardsChestFile.Claim c : RewardsChestFile.waitingFor(
                chest.readClaimsFile(), player.getUniqueId())) {
            if (c.id().equals(rewardId)) { stillWaiting = true; break; }
        }
        if (!stillWaiting) return ClaimOutcome.alreadyClaimed();
        return handoff(player);
    }

    @Override
    public ClaimOutcome claimAll(Player player) {
        if (waitingCount(player.getUniqueId()) <= 0) return ClaimOutcome.nothing();
        return handoff(player);
    }

    private ClaimOutcome handoff(Player player) {
        return ClaimOutcome.opensSource(
                "Your rewards chest is open — click a reward there to take it.",
                () -> {
                    if (!chest.openChest(player)) {
                        player.sendMessage("Your rewards chest would not open right now."
                                + " Your rewards are still saved — try /rewards again in a moment.");
                    }
                });
    }

    // ------------------------------------------------------------ live

    /** The live BossTrial side: its plugin, its claims file, its screen. */
    static final class LiveChest implements Chest {
        private final ProviderContext ctx;

        LiveChest(ProviderContext ctx) {
            this.ctx = ctx;
        }

        @Override
        public boolean present() {
            Plugin bt = Bukkit.getPluginManager().getPlugin("ExcelBossTrial");
            return bt != null && bt.isEnabled();
        }

        @Override
        public byte[] readClaimsFile() {
            try {
                File folder = ctx.pluginsFolder();
                File f = folder != null
                        ? new File(new File(folder, "ExcelBossTrial"), "team-rewards.dat")
                        : new File("team-rewards.dat");
                return f.isFile() ? Files.readAllBytes(f.toPath()) : null;
            } catch (Throwable t) {
                return null;
            }
        }

        @Override
        public String unitName(String payload) {
            String n = ItemNames.ofSerialized(stripPrefix(payload));
            return n != null ? n : "Reward";
        }

        @Override
        public String unitIcon(String payload) {
            return ItemNames.materialOfSerialized(stripPrefix(payload));
        }

        @Override
        public boolean openChest(Player player) {
            return RewardsChestCommand.openBossTrialChest(player, ctx.logger());
        }

        private static String stripPrefix(String payload) {
            if (payload == null || !payload.startsWith("paper-item-v1:")) return null;
            return payload.substring("paper-item-v1:".length());
        }
    }
}
