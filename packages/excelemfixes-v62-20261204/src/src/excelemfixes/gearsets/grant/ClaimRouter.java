package excelemfixes.gearsets.grant;

import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The verified rewards-chest route, shared (Dec 3, 2026 -
 * farmable sets build): dispatch the grantclaim console command,
 * then trust ONLY the read-back of BossTrial's claims storage
 * (team-rewards.dat) - the dispatch boolean alone is never
 * proof, and a cold claims file can lag the persist, so a miss
 * is polled on the scheduler for the verify window before it may
 * fail (the Dec 1, 2026 exactly-once pattern from
 * GearSetGrantService, factored out so the Vault and the
 * unwired-slot grants ride the same rails instead of growing a
 * second copy).
 *
 * Callbacks fire exactly once per routed piece: onLanded when
 * the claim count for the player rises inside the window,
 * onFailed when it never does. Callers ledger / spend ONLY from
 * onLanded.
 */
public final class ClaimRouter {

    /** What to do when a routed piece's landing is decided. */
    public interface Callback {
        void onLanded();
        void onFailed(String reason);
    }

    private record Pending(UUID uuid, String playerName, String itemFile,
                           ClaimVerification.PollTracker tracker, Callback callback) {}

    private final ModuleContext ctx;
    private final String commandTemplate;
    private final boolean verifyClaimLanding;
    private final long verifyPollMs;
    private final Supplier<File> claimsFile;
    private final List<Pending> pending = new ArrayList<>();

    public ClaimRouter(ModuleContext ctx, String commandTemplate, boolean verifyClaimLanding,
                       long verifyPollMs, Supplier<File> claimsFile) {
        this.ctx = ctx;
        this.commandTemplate = commandTemplate;
        this.verifyClaimLanding = verifyClaimLanding;
        this.verifyPollMs = verifyPollMs;
        this.claimsFile = claimsFile;
    }

    /** Route one EliteMobs item file into the player's rewards chest. */
    public void route(UUID uuid, String playerName, String itemFile, Callback callback) {
        String command = GrantPolicy.routeCommand(commandTemplate, playerName, itemFile);
        byte[] before = verifyClaimLanding ? readClaims() : null;
        int beforeCount = verifyClaimLanding
                ? ClaimVerification.countClaimRecords(before, uuid) : 0;
        boolean dispatched;
        try {
            dispatched = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        } catch (Throwable t) {
            ctx.logger().warning("ClaimRouter route threw for " + playerName
                    + " / " + itemFile + ": " + t);
            dispatched = false;
        }
        if (!dispatched) { callback.onFailed("dispatch refused"); return; }
        if (!verifyClaimLanding) { callback.onLanded(); return; }
        if (ClaimVerification.landed(before, readClaims(), uuid)) { callback.onLanded(); return; }
        if (verifyPollMs <= 0) { callback.onFailed("no claim appeared on read-back"); return; }
        int maxPolls = ClaimVerification.maxPolls(verifyPollMs, 250L);
        pending.add(new Pending(uuid, playerName, itemFile,
                new ClaimVerification.PollTracker(beforeCount, maxPolls), callback));
        ctx.logger().info("ClaimRouter verify pending player=" + playerName + " item=" + itemFile
                + " - polling BossTrial claims storage for up to " + verifyPollMs + " ms.");
    }

    /** Scheduler tick (call every ~5 ticks): advance pending verifications. */
    public void tick() {
        if (pending.isEmpty()) return;
        Iterator<Pending> it = pending.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            int now = ClaimVerification.countClaimRecords(readClaims(), p.uuid());
            ClaimVerification.PollState state = p.tracker().onPoll(now);
            if (state == ClaimVerification.PollState.LANDED) {
                it.remove();
                p.callback().onLanded();
            } else if (state == ClaimVerification.PollState.FAILED) {
                it.remove();
                ctx.logger().warning("ClaimRouter FAILED player=" + p.playerName()
                        + " item=" + p.itemFile() + " - no new claim appeared within "
                        + verifyPollMs + " ms; nothing ledgered or spent.");
                p.callback().onFailed("no claim appeared within the verify window");
            }
        }
    }

    public boolean hasPendingFor(UUID uuid) {
        for (Pending p : pending) if (p.uuid().equals(uuid)) return true;
        return false;
    }

    private byte[] readClaims() {
        try {
            File f = claimsFile.get();
            return f != null && f.isFile() ? Files.readAllBytes(f.toPath()) : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
