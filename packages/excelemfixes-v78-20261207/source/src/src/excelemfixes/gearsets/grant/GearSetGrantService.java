package excelemfixes.gearsets.grant;

import excelemfixes.ModuleContext;
import excelemfixes.gearsets.GearSetDef;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The gear-set grant service (BRIEF gear-sets SS6.3), the
 * Bukkit-facing half of the grant package.
 *
 * MILESTONE REWORK (Dec 1, 2026, Mike's ruling 12:23 PM CT -
 * corrects the v42 completion-only shape): pieces are earned
 * PROGRESSIVELY through a quest line. Milestone spacing =
 * the line's total quest count / the number of set pieces
 * (MilestonePolicy); completing a milestone earns ONE piece,
 * routed through /bossrewards exactly as before. The v42
 * completion grant survives ONLY as the end-state catch-up:
 * every check reads the player's quest-completion record and
 * routes every piece whose milestone they have already passed
 * and that the ledger has not granted - so a player who
 * finished the whole line automatically receives ALL pieces,
 * and the retroactive sweep is this same computation run on
 * join / on demand. One mechanism serves both triggers:
 *  - going forward: an EliteMobs QuestCompleteEvent on ANY
 *    quest of a grant line schedules an earned-piece check a
 *    few ticks later (EliteMobs settles its own completion
 *    markers inside its flow first - the questchain module's
 *    shape);
 *  - retroactive: a sweep (on join, and the /gearsets sweep
 *    command) checks every sweep-eligible line, Primis first,
 *    for every player it runs on, backfilling anything owed.
 *
 * Completion is verified from EliteMobs' own markers - the
 * questLockoutPermission elitequest.<questfile> permissions the
 * player holds. Pieces go ONLY through the standing item route:
 * the console form of ExcelBossTrial's claims system,
 * "bosstrial grantclaim <player> emloot <loot-file> 1", which
 * builds the genuine EliteMobs item and stores it in the
 * player's /bossrewards chest (offline-safe, auto-presented at
 * next join, with BossTrial's own "boss rewards are waiting"
 * line). This service never adds an item to an inventory
 * itself. The ledger is marked and saved after EVERY routed
 * piece, and only when the routed claim VERIFIES as landed.
 *
 * HARDENING (Dec 1, 2026, rig proof RIG-PROOF.md): the dispatch
 * boolean is NOT proof - BossTrial's handler returns true even
 * when it rejects the emloot form with a usage line, and the
 * pre-hardening service ledgered 4 phantom Pontis pieces on a
 * BossTrial without the form while zero claims were stored.
 * Now every dispatch is bracketed by read-backs of BossTrial's
 * claims storage (plugins/ExcelBossTrial/team-rewards.dat):
 * the piece ledgers only when the player's stored claim-record
 * count rose (ClaimVerification). EXACTLY-ONCE FIX (Dec 1,
 * 2026, RIG-PROOF-058.md): on a cold claims file the emloot
 * persist lags the immediate read-back, so a dispatch whose
 * immediate read misses is NOT failed at once - it enters a
 * pending queue and a scheduler task re-reads the count
 * every 5 ticks (~250 ms) inside a bounded window (config
 * grant.verify-poll-ms, default 4000 ms = 16 polls). The
 * polling MUST be scheduler-driven, never a sleep on the
 * main thread: BossTrial's grant/persist completes on a
 * later main-thread pass, so sleeping starves the very work
 * being waited for (rig-proven: a sleep window expired
 * while the granted claim sat queued behind it, then
 * landed unledgered the moment the sweep returned). While
 * a piece is pending, the rest of its line waits (count
 * attribution stays unambiguous) and sweeps never
 * re-dispatch it. When the count rises inside the window
 * the piece ledgers and the verifier chains the player's
 * next sweep, so a cold line still completes in one
 * session; when the window expires the plain GEAR-SETS
 * grant FAILED line logs, nothing ledgers, and the piece
 * stays retryable on the next sweep. Sweeps also
 * reconcile first: ledger entries in excess of the player's
 * stored claim records are phantoms and are un-ledgered
 * (newest first) so an already-poisoned ledger heals itself;
 * /gearsets reconcile runs the same pass on demand.
 */
public final class GearSetGrantService {

    private final ModuleContext ctx;
    private final List<GearSetDef> sets;
    private final List<GearSetGrantDef> lines;
    private final File ledgerFile;
    private final File claimsFile;
    private final String commandTemplate;
    private final boolean notifyPlayer;
    private final boolean verifyClaimLanding;
    private final long verifyPollMs;
    /** Poll cadence of the deferred verifier, in ticks (5 ticks = ~250 ms). */
    private static final long VERIFY_TASK_TICKS = 5L;
    /** Pieces dispatched but not yet verified as landed (main-thread confined). */
    private final java.util.List<PendingGrant> pending = new java.util.ArrayList<>();
    private org.bukkit.scheduler.BukkitTask verifyTask;

    private static final class PendingGrant {
        final UUID uuid;
        final String playerName;
        final String setId;
        final int slot;
        final String itemFile;
        final String source;
        final ClaimVerification.PollTracker tracker;

        PendingGrant(UUID uuid, String playerName, String setId, int slot,
                     String itemFile, String source, ClaimVerification.PollTracker tracker) {
            this.uuid = uuid;
            this.playerName = playerName;
            this.setId = setId;
            this.slot = slot;
            this.itemFile = itemFile;
            this.source = source;
            this.tracker = tracker;
        }
    }

    private GrantLedger ledger = new GrantLedger();
    private boolean ledgerBroken;

    public GearSetGrantService(ModuleContext ctx, List<GearSetDef> sets,
                               List<GearSetGrantDef> lines, File dataFolder,
                               String commandTemplate, boolean notifyPlayer) {
        this(ctx, sets, lines, dataFolder, commandTemplate, notifyPlayer, true);
    }

    public GearSetGrantService(ModuleContext ctx, List<GearSetDef> sets,
                               List<GearSetGrantDef> lines, File dataFolder,
                               String commandTemplate, boolean notifyPlayer,
                               boolean verifyClaimLanding) {
        this(ctx, sets, lines, dataFolder, commandTemplate, notifyPlayer, verifyClaimLanding,
                ClaimVerification.DEFAULT_VERIFY_POLL_MS);
    }

    public GearSetGrantService(ModuleContext ctx, List<GearSetDef> sets,
                               List<GearSetGrantDef> lines, File dataFolder,
                               String commandTemplate, boolean notifyPlayer,
                               boolean verifyClaimLanding, long verifyPollMs) {
        this.ctx = ctx;
        this.sets = sets;
        this.lines = lines;
        this.ledgerFile = new File(dataFolder, "gear-set-grants.yml");
        // BossTrial's claims storage sits in the sibling plugin folder
        // (plugins/ExcelBossTrial/team-rewards.dat) - resolved from the
        // file layout, not the plugin object, so load order cannot
        // hide it. Absent file = zero stored claims = fail-closed.
        File pluginsFolder = dataFolder != null ? dataFolder.getParentFile() : null;
        this.claimsFile = pluginsFolder != null
                ? new File(new File(pluginsFolder, "ExcelBossTrial"), "team-rewards.dat")
                : new File("team-rewards.dat");
        this.commandTemplate = commandTemplate;
        this.notifyPlayer = notifyPlayer;
        this.verifyClaimLanding = verifyClaimLanding;
        this.verifyPollMs = Math.max(0L, Math.min(30_000L, verifyPollMs));
        try {
            this.ledger = GrantLedger.load(ledgerFile);
        } catch (java.io.IOException e) {
            this.ledgerBroken = true;
            ctx.logger().severe("Gear Sets grant ledger unreadable - grants DISABLED "
                    + "this session (refusing to risk a double grant): " + e);
        }
        // Deferred verifier: re-reads pending pieces' claim
        // counts on the scheduler (see class header). Started
        // only in a live Bukkit environment; a scheduler
        // failure leaves the immediate-read path intact and
        // pending pieces simply fail at their next sweep's
        // reconcile/retry cycle via the window check in
        // processPendingGrants being unreachable - so log it.
        if (verifyClaimLanding && verifyPollMs > 0) {
            try {
                this.verifyTask = Bukkit.getScheduler().runTaskTimer(ctx.plugin(),
                        this::processPendingGrants, VERIFY_TASK_TICKS, VERIFY_TASK_TICKS);
            } catch (Throwable t) {
                ctx.logger().warning("Gear Sets: deferred grant verifier could not start (" + t
                        + ") - lagged grants will fail closed and retry on later sweeps.");
            }
        }
    }

    public boolean ledgerBroken() { return ledgerBroken; }
    public int ledgerGrantCount() { return ledger.grantCountTotal(); }

    /** A completed quest file: if it belongs to any grant line (a
     *  milestone may have been crossed), re-check that player shortly. */
    public void onQuestFileCompleted(Player player, String questFile) {
        if (player == null || questFile == null) return;
        for (GearSetGrantDef line : lines) {
            if (line.grantEnabled() && (GrantPolicy.isTrigger(line, questFile)
                    || GrantPolicy.isLineQuest(line, questFile))) {
                UUID uuid = player.getUniqueId();
                Bukkit.getScheduler().runTaskLater(ctx.plugin(), () -> {
                    Player online = Bukkit.getPlayer(uuid);
                    if (online != null && online.isOnline()) {
                        grantLineIfComplete(online, line, "quest:" + questFile);
                    }
                }, 10L);
                return;
            }
        }
    }

    /**
     * Retroactive sweep for one player: every grant-enabled,
     * sweep-eligible line, in registry order (Primis first).
     * Returns the SweepOutcome (verified routes + deferred-
     * verification dispatches).
     */
    public SweepOutcome sweepPlayer(Player player, String source) {
        if (player != null) reconcilePlayer(player.getUniqueId(), player.getName());
        SweepOutcome outcome = SweepOutcome.ZERO;
        for (GearSetGrantDef line : lines) {
            if (!line.grantEnabled() || !line.sweepEligible()) continue;
            outcome = outcome.plus(grantLineIfComplete(player, line, source));
        }
        return outcome;
    }

    /**
     * Check one line for one player and route any EARNED pieces
     * still owed: milestone-earned (MilestonePolicy over the
     * player's completion record), minus pieces provably owned,
     * minus pieces the ledger already granted (exactly-once).
     * A completed line earns every piece - the end-state
     * catch-up. Returns the SweepOutcome (verified routes +
     * deferred-verification dispatches).
     */
    public SweepOutcome grantLineIfComplete(Player player, GearSetGrantDef line, String source) {
        if (ledgerBroken || player == null || line == null || !line.grantEnabled()) return SweepOutcome.ZERO;
        GearSetDef set = setById(line.setId());
        if (set == null || !set.enabled() || !set.wellFormed()) return SweepOutcome.ZERO;
        Set<String> held = new HashSet<>();
        // Probe the whole line plus the triggers (a trigger file
        // outside the line list still counts toward completion).
        Set<String> probe = new HashSet<>(line.lineQuestFiles());
        probe.addAll(line.triggerQuestFiles());
        for (String file : probe) {
            String perm = GearSetGrantDef.lockoutPermission(file);
            if (player.hasPermission(perm)) held.add(perm);
        }
        boolean complete = GrantPolicy.lineComplete(line, held);
        Set<Integer> earned = MilestonePolicy.earnedPieces(line, held,
                Math.min(4, set.pieceNames().size()), complete);
        if (earned.isEmpty()) return SweepOutcome.ZERO;
        List<Integer> missing = GrantPolicy.missingPieces(set, ownedNames(player),
                ledger.grantedPieces(player.getUniqueId(), line.setId()));
        missing.retainAll(earned);
        missing.sort(Integer::compareTo);
        int routed = 0; int pendingInitiated = 0;
        for (int slot : missing) {
            // A piece already awaiting deferred verification is
            // never re-dispatched (that re-dispatch is exactly
            // the duplicate the exactly-once fix exists to kill),
            // and the rest of the line waits behind it so the
            // count rise can only be attributed to that piece.
            if (hasPending(player.getUniqueId(), line.setId())) break;
            String itemFile = line.itemFiles().get(slot);
            String command = GrantPolicy.routeCommand(commandTemplate, player.getName(), itemFile);
            // Read-back bracket: the dispatch boolean alone is
            // never trusted (it is true even for a usage-line
            // rejection). The immediate read is the fast path;
            // on a cold claims file the emloot persist lags it,
            // so a miss is polled (below) before it may fail.
            byte[] claimsBefore = verifyClaimLanding ? readClaimsFile() : null;
            int claimsBeforeCount = verifyClaimLanding
                    ? ClaimVerification.countClaimRecords(claimsBefore, player.getUniqueId()) : 0;
            boolean ok;
            try {
                ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (Throwable t) {
                ctx.logger().warning("Gear Sets grant route threw for " + player.getName()
                        + " / " + line.setId() + " piece " + slot + ": " + t);
                ok = false;
            }
            if (ok && verifyClaimLanding) {
                ok = ClaimVerification.landed(claimsBefore, readClaimsFile(), player.getUniqueId());
                if (!ok && verifyPollMs > 0 && verifyTask != null) {
                    // Lag window: hand the piece to the deferred
                    // verifier instead of failing it. The plain
                    // FAILED line is logged only if the window
                    // expires with no rise (processPendingGrants).
                    int maxPolls = ClaimVerification.maxPolls(verifyPollMs,
                            VERIFY_TASK_TICKS * 50L);
                    pending.add(new PendingGrant(player.getUniqueId(), player.getName(),
                            line.setId(), slot, itemFile, source,
                            new ClaimVerification.PollTracker(claimsBeforeCount, maxPolls)));
                    ctx.logger().info("GEAR-SETS grant verify pending player=" + player.getName()
                            + " set=" + line.setId() + " piece=" + slot + " item=" + itemFile
                            + " - no new claim on the immediate read-back; polling BossTrial"
                            + " claims storage for up to " + verifyPollMs + " ms before"
                            + " declaring failure (lagged emloot persist).");
                    pendingInitiated = 1;
                    break;
                }
                if (!ok) {
                    ctx.logger().warning("GEAR-SETS grant FAILED player=" + player.getName()
                            + " set=" + line.setId() + " piece=" + slot + " item=" + itemFile
                            + " - dispatch reported success but no new claim for this player"
                            + " appeared in BossTrial claims storage (team-rewards.dat) within"
                            + " the " + verifyPollMs + " ms verify window; the"
                            + " emloot route was rejected or is unavailable. NOT ledgered;"
                            + " the next sweep retries it.");
                    continue;
                }
            }
            if (!ok) {
                ctx.logger().warning("Gear Sets grant route FAILED for " + player.getName()
                        + " / " + line.setId() + " piece " + slot + " (" + itemFile
                        + ") - not ledgered; the next sweep retries it.");
                continue;
            }
            ledgerPiece(player.getUniqueId(), player.getName(), line.setId(), slot, itemFile, source);
            routed++;
        }
        notifyEarned(player, set, routed);
        return new SweepOutcome(routed, pendingInitiated);
    }

    /** Player-facing "you earned" notification for {@code count}
     *  pieces of one set (chat line + title). Used by the
     *  synchronous grant path and by the deferred verifier when
     *  a pending piece lands, so deferred pieces are announced
     *  too (SWEEP-REPLY-FIX-SPEC-20261201.md §3.4). */
    private void notifyEarned(Player player, GearSetDef set, int count) {
        if (count <= 0 || !notifyPlayer || player == null || set == null) return;
        player.sendMessage("§6[Gear Set] §fYou earned " + count + " " + set.displayName()
                + " set piece" + (count == 1 ? "" : "s")
                + " - waiting in §e/rewardschest§f.");
        try {
            player.sendTitle("§6Gear set piece earned!", "§fCheck /rewardschest for your pieces", 10, 70, 20);
        } catch (Throwable ignored) {
            // Title is decoration; the chat line + BossTrial's own presentation carry it.
        }
    }

    /** Mark + persist one verified piece and log the grant line. */
    private void ledgerPiece(UUID uuid, String playerName, String setId, int slot,
                             String itemFile, String source) {
        ledger.markGranted(uuid, setId, slot, OffsetDateTime.now().toString(), source);
        try {
            ledger.save(ledgerFile);
        } catch (java.io.IOException e) {
            ctx.logger().severe("Gear Sets grant ledger SAVE FAILED after routing "
                    + playerName + " / " + setId + " piece " + slot + ": " + e);
        }
        ctx.logger().info("GEAR-SETS grant player=" + playerName + " set=" + setId
                + " piece=" + slot + " item=" + itemFile + " source=" + source
                + " route=/bossrewards");
    }

    private boolean hasPending(UUID uuid, String setId) {
        for (PendingGrant p : pending) {
            if (p.uuid.equals(uuid) && p.setId.equals(setId)) return true;
        }
        return false;
    }

    public int pendingCount() { return pending.size(); }

    /**
     * Deferred verifier tick (scheduler, every 5 ticks): one
     * re-read per pending piece. LANDED ledgers the piece and
     * chains the player's next sweep (if online) so the rest
     * of the line follows in the same session; FAILED (window
     * expired, count never rose) logs the plain failure line
     * and drops the piece - nothing ledgered, retryable on
     * the next sweep. WAITING keeps the piece queued.
     */
    private void processPendingGrants() {
        if (pending.isEmpty() || ledgerBroken) return;
        byte[] claims = readClaimsFile();
        java.util.List<PendingGrant> landedNow = new java.util.ArrayList<>();
        java.util.Iterator<PendingGrant> it = pending.iterator();
        while (it.hasNext()) {
            PendingGrant p = it.next();
            int count = ClaimVerification.countClaimRecords(claims, p.uuid);
            ClaimVerification.PollState state = p.tracker.onPoll(count);
            if (state == ClaimVerification.PollState.LANDED) {
                it.remove();
                ctx.logger().info("GEAR-SETS grant verify: claim for player=" + p.playerName
                        + " set=" + p.setId + " piece=" + p.slot
                        + " appeared after " + p.tracker.pollsUsed() + " poll(s) inside the "
                        + verifyPollMs + " ms window (lagged emloot persist) - ledgering.");
                ledgerPiece(p.uuid, p.playerName, p.setId, p.slot, p.itemFile, p.source);
                landedNow.add(p);
            } else if (state == ClaimVerification.PollState.FAILED) {
                it.remove();
                ctx.logger().warning("GEAR-SETS grant FAILED player=" + p.playerName
                        + " set=" + p.setId + " piece=" + p.slot + " item=" + p.itemFile
                        + " - dispatch reported success but no new claim for this player"
                        + " appeared in BossTrial claims storage (team-rewards.dat) within"
                        + " the " + verifyPollMs + " ms verify window; the"
                        + " emloot route was rejected or is unavailable. NOT ledgered;"
                        + " the next sweep retries it.");
            }
        }
        // Deferred landings get the same player notification the
        // synchronous path sends - one per player + set, with that
        // set's landed count (SWEEP-REPLY-FIX-SPEC-20261201.md §3.4).
        if (!landedNow.isEmpty()) {
            java.util.Map<String, PendingGrant> firstByKey = new java.util.LinkedHashMap<>();
            java.util.Map<String, Integer> landedCounts = new java.util.LinkedHashMap<>();
            for (PendingGrant p : landedNow) {
                String key = p.uuid + "|" + p.setId;
                firstByKey.putIfAbsent(key, p);
                landedCounts.merge(key, 1, Integer::sum);
            }
            for (java.util.Map.Entry<String, Integer> e : landedCounts.entrySet()) {
                PendingGrant p = firstByKey.get(e.getKey());
                Player online = Bukkit.getPlayer(p.uuid);
                if (online != null && online.isOnline()) {
                    notifyEarned(online, setById(p.setId), e.getValue());
                }
            }
        }
        for (PendingGrant p : landedNow) {
            Player online = Bukkit.getPlayer(p.uuid);
            if (online != null && online.isOnline()) {
                SweepOutcome chained = sweepPlayer(online, p.source);
                if (chained.routed() > 0 || chained.pendingInitiated() > 0) {
                    ctx.logger().info("GEAR-SETS sweep (deferred chain) player=" + p.playerName
                            + " set=" + p.setId + " routed=" + chained.routed()
                            + " pending=" + chained.pendingInitiated());
                }
            }
        }
    }

    /** Raw BossTrial claims storage; absent/unreadable reads as empty (fail-closed). */
    private byte[] readClaimsFile() {
        try {
            return claimsFile.isFile() ? java.nio.file.Files.readAllBytes(claimsFile.toPath())
                    : new byte[0];
        } catch (java.io.IOException e) {
            ctx.logger().warning("Gear Sets: BossTrial claims storage unreadable (" + e
                    + ") - treating as zero stored claims.");
            return new byte[0];
        }
    }

    public File claimsFile() { return claimsFile; }
    public boolean verifyClaimLanding() { return verifyClaimLanding; }
    public long verifyPollMs() { return verifyPollMs; }

    /**
     * Un-ledger phantom entries for one player: ledger entries in
     * excess of the player's stored claim records in BossTrial's
     * claims storage cannot correspond to any real claim (the
     * pre-hardening rig case: 4 ledgered, 0 claims). Removes the
     * excess newest-first (reverse registry order, highest slot
     * first - a deterministic order that keeps the earliest,
     * most-likely-genuine entries), saves the ledger, and logs
     * every removal. Returns entries removed. No-op when claim
     * verification is disabled or the ledger is broken.
     */
    public int reconcilePlayer(UUID uuid, String playerName) {
        if (!verifyClaimLanding || ledgerBroken || uuid == null) return 0;
        int claimRecords = ClaimVerification.countClaimRecords(readClaimsFile(), uuid);
        int excess = ClaimVerification.phantomExcess(ledger.grantCountForPlayer(uuid), claimRecords);
        if (excess <= 0) return 0;
        int removed = 0;
        for (int li = lines.size() - 1; li >= 0 && removed < excess; li--) {
            String setId = lines.get(li).setId();
            java.util.List<Integer> slots =
                    new java.util.ArrayList<>(ledger.grantedPieces(uuid, setId));
            slots.sort(java.util.Comparator.reverseOrder());
            for (int slot : slots) {
                if (removed >= excess) break;
                if (ledger.removeGranted(uuid, setId, slot)) {
                    removed++;
                    ctx.logger().warning("GEAR-SETS reconcile removed phantom ledger entry"
                            + " player=" + playerName + " uuid=" + uuid + " set=" + setId
                            + " piece=" + slot + " - ledger held more grants for this player"
                            + " than BossTrial claims storage holds claims; entry un-ledgered"
                            + " and retryable on the next sweep.");
                }
            }
        }
        if (removed > 0) {
            try {
                ledger.save(ledgerFile);
            } catch (java.io.IOException e) {
                ctx.logger().severe("Gear Sets grant ledger SAVE FAILED after reconcile for "
                        + playerName + ": " + e);
            }
        }
        return removed;
    }

    /** Reconcile every player in the ledger (the /gearsets reconcile sweep form). */
    public int reconcileAll() {
        int removed = 0;
        for (UUID uuid : ledger.playerUuids()) {
            Player online = Bukkit.getPlayer(uuid);
            removed += reconcilePlayer(uuid, online != null ? online.getName() : uuid.toString());
        }
        return removed;
    }

    private GearSetDef setById(String setId) {
        for (GearSetDef def : sets) if (def.id().equals(setId)) return def;
        return null;
    }

    /** Every display name the player provably owns: inventory, armour, ender chest. */
    private static Set<String> ownedNames(Player player) {
        Set<String> owned = new HashSet<>();
        collect(owned, player.getInventory().getContents());
        collect(owned, player.getInventory().getArmorContents());
        collect(owned, player.getEnderChest().getContents());
        return owned;
    }

    private static void collect(Set<String> owned, ItemStack[] items) {
        if (items == null) return;
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                owned.add(GrantPolicy.normalizeOwned(meta.getDisplayName()));
            }
        }
    }

    /** Snapshot for the /gearsets status command. */
    public Map<String, Integer> statusByPlayer(UUID uuid) {
        Map<String, Integer> out = new HashMap<>();
        for (GearSetGrantDef line : lines) {
            out.put(line.setId(), ledger.grantedPieces(uuid, line.setId()).size());
        }
        return out;
    }
}
