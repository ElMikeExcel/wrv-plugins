package com.winkreyes.excelemfixes;

import excelemfixes.gearsets.GearSetDefaults;
import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.grant.GearSetGrantDef;
import excelemfixes.gearsets.grant.GearSetGrantDefaults;
import excelemfixes.gearsets.grant.GrantLedger;
import excelemfixes.gearsets.grant.GrantPolicy;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Plain-JVM suite for the gear-sets grant service pure logic + ledger. */
public final class GearSetGrantTest {
    static int passed, failed;
    static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }

    public static void main(String[] args) throws Exception {
        List<GearSetGrantDef> lines = GearSetGrantDefaults.all();
        check(lines.size() == 3, "3 grant lines registered");
        check(lines.stream().allMatch(GearSetGrantDef::wellFormed), "every grant line well-formed (triggers + 4 item files)");
        check(lines.get(0).setId().equals("pontis-mille") && lines.get(0).sweepEligible(),
                "Primis first and sweep-eligible (retroactive sweep order)");
        check(lines.stream().filter(GearSetGrantDef::grantEnabled).count() == 2,
                "only the two designated sets grant (Pontis + Kingdom)");
        check(!lines.get(2).grantEnabled(), "Trickster's grant off while the set ships disabled");

        GearSetGrantDef pontis = lines.get(0);
        Set<String> allFour = Set.of(
                GearSetGrantDef.lockoutPermission("primis_main_quest_.yml"),
                GearSetGrantDef.lockoutPermission("primis_main_quest_10.yml"),
                GearSetGrantDef.lockoutPermission("primis_main_quest_11.yml"),
                GearSetGrantDef.lockoutPermission("primis_main_quest_12.yml"));
        check(GrantPolicy.lineComplete(pontis, allFour), "ALL mode: line complete with all 4 lockouts");
        check(!GrantPolicy.lineComplete(pontis, Set.of(
                GearSetGrantDef.lockoutPermission("primis_main_quest_10.yml"))), "ALL mode: partial line not complete");
        GearSetGrantDef kingdom = lines.get(1);
        check(GrantPolicy.lineComplete(kingdom, Set.of(
                GearSetGrantDef.lockoutPermission("GoblinKingdom_quest7b.yml"))), "ANY mode: one terminal branch completes the line");
        check(!GrantPolicy.lineComplete(kingdom, Set.of(
                GearSetGrantDef.lockoutPermission("GoblinKingdom_quest6a.yml"))), "ANY mode: mid-chain quest does not complete the line");
        check(GrantPolicy.isTrigger(pontis, "primis_main_quest_11.yml"), "trigger quest recognised");
        check(!GrantPolicy.isTrigger(pontis, "primis_main_quest_99.yml"), "unrelated quest not a trigger");

        GearSetDef pontisSet = GearSetDefaults.all().stream()
                .filter(d -> d.id().equals("pontis-mille")).findFirst().orElseThrow();
        check(GrantPolicy.missingPieces(pontisSet, Set.of(), Set.of()).equals(List.of(0, 1, 2, 3)),
                "nothing owned + nothing granted = all 4 missing");
        check(GrantPolicy.missingPieces(pontisSet,
                Set.of(GrantPolicy.normalizeOwned("Pontis Mille Helm")), Set.of())
                .equals(List.of(1, 2, 3)), "owned piece skipped");
        check(GrantPolicy.missingPieces(pontisSet, Set.of(), Set.of(0, 2)).equals(List.of(1, 3)),
                "ledger-granted pieces never re-granted (idempotent)");
        check(GrantPolicy.missingPieces(pontisSet,
                Set.of(GrantPolicy.normalizeOwned("<gradient:#FFD700>Pontis Mille Helm</gradient>")), Set.of())
                .equals(List.of(1, 2, 3)), "markup-wrapped owned name still recognised");

        check(GrantPolicy.routeCommand(null, "MikeExcel", "primis_pontis_mille_reward_boots.yml")
                .equals("bosstrial grantclaim MikeExcel emloot primis_pontis_mille_reward_boots.yml 1"),
                "route command is the /bossrewards grantclaim emloot form");

        // Ledger round-trip + corrupt-file refusal
        Path dir = Files.createTempDirectory("gearset-grant-test");
        File file = dir.resolve("gear-set-grants.yml").toFile();
        GrantLedger ledger = new GrantLedger();
        UUID uuid = UUID.randomUUID();
        ledger.markGranted(uuid, "pontis-mille", 0, "2026-12-01T00:00:00-06:00", "join-sweep");
        ledger.markGranted(uuid, "pontis-mille", 2, "2026-12-01T00:00:00-06:00", "join-sweep");
        ledger.save(file);
        GrantLedger reloaded = GrantLedger.load(file);
        check(reloaded.isGranted(uuid, "pontis-mille", 0) && reloaded.isGranted(uuid, "pontis-mille", 2),
                "ledger round-trip keeps granted pieces");
        check(!reloaded.isGranted(uuid, "pontis-mille", 1), "ungranted piece stays ungranted after reload");
        check(reloaded.grantCountTotal() == 2, "ledger total = 2");
        File corrupt = dir.resolve("corrupt.yml").toFile();
        Files.writeString(corrupt.toPath(), "players: [unclosed");
        boolean threw = false;
        try { GrantLedger.load(corrupt); } catch (java.io.IOException e) { threw = true; }
        check(threw, "corrupt ledger throws (caller refuses to grant) instead of reading as empty");
        check(GrantLedger.load(dir.resolve("absent.yml").toFile()).grantCountTotal() == 0,
                "missing ledger file loads empty");

        // --- Hardening (Dec 1, 2026): claim-landing verification + reconcile ---
        // Synthetic TRW1-shaped bytes: claim ids are "<encounter>/<uuid>".
        UUID rig = UUID.fromString("14d09c01-016e-31d0-ae70-da2e4ca07e3e");
        java.util.function.Function<String, byte[]> bytes =
                s -> s.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] empty = new byte[0];
        byte[] oneClaim = bytes.apply("TRW1 console-grant:20261201-1/" + rig + " OWED grant:" + rig + ":0");
        byte[] twoClaims = bytes.apply("TRW1 console-grant:1/" + rig + " console-grant:2/" + rig);
        check(excelemfixes.gearsets.grant.ClaimVerification.countClaimRecords(empty, rig) == 0,
                "claims count: absent file = 0 records (fail-closed)");
        check(excelemfixes.gearsets.grant.ClaimVerification.countClaimRecords(oneClaim, rig) == 1,
                "claims count: one claim id for the player = 1 (unit id 'grant:<uuid>' does not double-count)");
        check(excelemfixes.gearsets.grant.ClaimVerification.countClaimRecords(twoClaims, rig) == 2,
                "claims count: two claim ids = 2");
        check(excelemfixes.gearsets.grant.ClaimVerification.countClaimRecords(twoClaims, UUID.randomUUID()) == 0,
                "claims count: another player's claims do not count");
        check(!excelemfixes.gearsets.grant.ClaimVerification.landed(oneClaim, oneClaim, rig),
                "landing: unchanged claims file after dispatch = NOT landed (the 0.5.7 usage-line case)");
        check(!excelemfixes.gearsets.grant.ClaimVerification.landed(empty, empty, rig),
                "landing: no claims file before or after = NOT landed");
        check(excelemfixes.gearsets.grant.ClaimVerification.landed(oneClaim, twoClaims, rig),
                "landing: claim count rose = landed");
        check(excelemfixes.gearsets.grant.ClaimVerification.landed(empty, oneClaim, rig),
                "landing: first-ever claim created the file = landed");
        check(excelemfixes.gearsets.grant.ClaimVerification.phantomExcess(4, 0) == 4,
                "reconcile: rig case - 4 ledgered, 0 claims = 4 phantoms");
        check(excelemfixes.gearsets.grant.ClaimVerification.phantomExcess(4, 4) == 0,
                "reconcile: ledger fully backed by claims = 0 phantoms");
        check(excelemfixes.gearsets.grant.ClaimVerification.phantomExcess(2, 5) == 0,
                "reconcile: unrelated boss claims never make entries phantom (excess floors at 0)");
        // Ledger removal (reconcile's write path) + round-trip
        GrantLedger poisoned = new GrantLedger();
        for (int slot = 0; slot < 4; slot++) {
            poisoned.markGranted(rig, "pontis-mille", slot, "2026-12-01T08:27:54Z", "manual-sweep");
        }
        check(poisoned.grantCountForPlayer(rig) == 4, "ledger per-player total = 4");
        check(poisoned.removeGranted(rig, "pontis-mille", 3) && poisoned.removeGranted(rig, "pontis-mille", 2),
                "ledger removeGranted removes phantom entries");
        check(!poisoned.removeGranted(rig, "pontis-mille", 3), "ledger removeGranted on absent entry = false");
        check(poisoned.grantedPieces(rig, "pontis-mille").equals(Set.of(0, 1)),
                "ledger keeps the surviving entries after reconcile removal");
        File poisonFile = dir.resolve("poisoned.yml").toFile();
        poisoned.save(poisonFile);
        check(GrantLedger.load(poisonFile).grantedPieces(rig, "pontis-mille").equals(Set.of(0, 1)),
                "reconciled ledger persists across reload");
        check(poisoned.playerUuids().contains(rig), "ledger playerUuids lists the reconciled player");

        // --- Exactly-once fix (Dec 1, 2026, RIG-PROOF-058): polling before FAILED ---
        // Lag case: the count stays flat for the first polls and
        // rises mid-window (the cold-file emloot persist arriving
        // late) - the wait must report landed and stop polling.
        java.util.concurrent.atomic.AtomicInteger lagReads = new java.util.concurrent.atomic.AtomicInteger();
        excelemfixes.gearsets.grant.ClaimVerification.PollOutcome lag =
                excelemfixes.gearsets.grant.ClaimVerification.awaitLanded(
                        () -> lagReads.incrementAndGet() >= 3 ? 1 : 0, 0, 16, 250, ms -> { });
        check(lag.landed(), "polling: count rising mid-window = landed (lag case ledgers)");
        check(lag.pollsUsed() == 3, "polling: lag case stops at the poll that saw the rise (3)");
        // Ledger-once simulation of the service path: a lagged
        // landing marks the piece exactly once.
        GrantLedger lagLedger = new GrantLedger();
        if (lag.landed()) lagLedger.markGranted(rig, "pontis-mille", 0, "2026-12-01T09:00:00Z", "manual-sweep");
        check(lagLedger.grantCountForPlayer(rig) == 1 && lagLedger.isGranted(rig, "pontis-mille", 0),
                "polling: lagged landing ledgers the piece exactly once");
        // Never rises: the full window is consumed, outcome is
        // FAILED, and the service path ledgers nothing.
        excelemfixes.gearsets.grant.ClaimVerification.PollOutcome never =
                excelemfixes.gearsets.grant.ClaimVerification.awaitLanded(() -> 0, 0, 16, 250, ms -> { });
        check(!never.landed(), "polling: count never rises = FAILED after the window");
        check(never.pollsUsed() == 16, "polling: never-rise case consumes the whole window (16 polls at 4000/250)");
        GrantLedger neverLedger = new GrantLedger();
        if (never.landed()) neverLedger.markGranted(rig, "pontis-mille", 0, "2026-12-01T09:00:00Z", "manual-sweep");
        check(neverLedger.grantCountForPlayer(rig) == 0, "polling: FAILED after window ledgers nothing (retryable)");
        // Window arithmetic + zero-window = pre-fix behaviour.
        check(excelemfixes.gearsets.grant.ClaimVerification.maxPolls(4000, 250) == 16,
                "polling: default window 4000 ms at 250 ms = 16 polls");
        check(excelemfixes.gearsets.grant.ClaimVerification.maxPolls(0, 250) == 0,
                "polling: verify-poll-ms 0 = no polls (immediate read only)");
        check(!excelemfixes.gearsets.grant.ClaimVerification.awaitLanded(() -> 1, 0, 0, 250, ms -> { }).landed(),
                "polling: zero poll budget never waits, even for a count that would rise");
        // Shared-budget shape: a lagging first piece draws from
        // the same pool the next piece would use, so one line
        // can never stall for more than the window in total.
        int[] sharedBudget = { excelemfixes.gearsets.grant.ClaimVerification.maxPolls(4000, 250) };
        java.util.concurrent.atomic.AtomicInteger pieceReads = new java.util.concurrent.atomic.AtomicInteger();
        excelemfixes.gearsets.grant.ClaimVerification.PollOutcome firstPiece =
                excelemfixes.gearsets.grant.ClaimVerification.awaitLanded(
                        () -> pieceReads.incrementAndGet() >= 5 ? 1 : 0, 0, sharedBudget[0], 250, ms -> { });
        sharedBudget[0] -= firstPiece.pollsUsed();
        check(firstPiece.landed() && sharedBudget[0] == 11,
                "polling: shared per-line budget - first lagging piece used 5 of 16 polls, 11 remain");

        // PollTracker: the scheduler-driven form the service
        // actually uses (one read per tick of the verifier).
        excelemfixes.gearsets.grant.ClaimVerification.PollTracker tracker =
                new excelemfixes.gearsets.grant.ClaimVerification.PollTracker(0, 8);
        check(tracker.onPoll(0) == excelemfixes.gearsets.grant.ClaimVerification.PollState.WAITING,
                "tracker: flat count inside window = WAITING");
        check(tracker.onPoll(0) == excelemfixes.gearsets.grant.ClaimVerification.PollState.WAITING,
                "tracker: still flat = WAITING");
        check(tracker.onPoll(1) == excelemfixes.gearsets.grant.ClaimVerification.PollState.LANDED,
                "tracker: count rises mid-window = LANDED");
        check(tracker.pollsUsed() == 3, "tracker: polls used counted (3)");
        excelemfixes.gearsets.grant.ClaimVerification.PollTracker dryTracker =
                new excelemfixes.gearsets.grant.ClaimVerification.PollTracker(2, 2);
        check(dryTracker.onPoll(2) == excelemfixes.gearsets.grant.ClaimVerification.PollState.WAITING,
                "tracker: first flat poll of 2 = WAITING");
        check(dryTracker.onPoll(2) == excelemfixes.gearsets.grant.ClaimVerification.PollState.FAILED,
                "tracker: window exhausted with no rise = FAILED (nothing ledgered)");

        // ---- Milestone rework (Dec 1, 2026, Mike's ruling) ----
        // Spacing: total / pieces, Mike's own example first.
        check(excelemfixes.gearsets.grant.MilestonePolicy.thresholds(100, 4)
                .equals(List.of(25, 50, 75, 100)), "milestone spacing: 100 quests / 4 pieces = 25/50/75/100");
        check(excelemfixes.gearsets.grant.MilestonePolicy.thresholds(12, 4)
                .equals(List.of(3, 6, 9, 12)), "milestone spacing: 12 / 4 = 3/6/9/12");
        check(excelemfixes.gearsets.grant.MilestonePolicy.thresholds(31, 4)
                .equals(List.of(8, 16, 24, 31)), "milestone spacing: 31 / 4 = 8/16/24/31 (ceil, last = total)");
        check(excelemfixes.gearsets.grant.MilestonePolicy.thresholds(10, 4)
                .equals(List.of(3, 5, 8, 10)), "milestone spacing: 10 / 4 = 3/5/8/10");
        check(excelemfixes.gearsets.grant.MilestonePolicy.thresholds(0, 4).isEmpty()
                && excelemfixes.gearsets.grant.MilestonePolicy.thresholds(12, 0).isEmpty(),
                "milestone spacing: degenerate inputs give no thresholds");

        // Shipped line lists carry the full ordered quests.
        check(pontis.lineQuestFiles().size() == 31
                && pontis.lineQuestFiles().get(0).equals("primis_main_quest_.yml")
                && pontis.lineQuestFiles().get(30).equals("primis_main_quest_30.yml"),
                "Pontis line list = the 31 Primis main quests in order");
        check(kingdom.lineQuestFiles().size() == 12, "Kingdom line list = its 12 chain quests");
        check(GrantPolicy.isLineQuest(pontis, "primis_main_quest_7.yml")
                && !GrantPolicy.isLineQuest(pontis, "primis_main_quest_99.yml"),
                "line-quest membership recognised (milestone trigger surface)");

        // Earned pieces grow progressively with progress.
        java.util.function.IntFunction<Set<String>> primisProgress = n -> {
            Set<String> held = new java.util.HashSet<>();
            for (int i = 0; i < n; i++) {
                String f = i == 0 ? "primis_main_quest_.yml" : "primis_main_quest_" + i + ".yml";
                held.add(GearSetGrantDef.lockoutPermission(f));
            }
            return held;
        };
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, primisProgress.apply(0), 4, false)
                .isEmpty(), "milestone grant: 0 of 31 quests = no pieces earned");
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, primisProgress.apply(7), 4, false)
                .isEmpty(), "milestone grant: 7 of 31 = still short of the first milestone (8)");
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, primisProgress.apply(8), 4, false)
                .equals(Set.of(0)), "milestone grant: 8 of 31 = piece 0 earned");
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, primisProgress.apply(16), 4, false)
                .equals(Set.of(0, 1)), "milestone grant: 16 of 31 = pieces 0-1 earned");
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, primisProgress.apply(24), 4, false)
                .equals(Set.of(0, 1, 2)), "milestone grant: 24 of 31 = pieces 0-2 earned");
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, primisProgress.apply(31), 4, false)
                .equals(Set.of(0, 1, 2, 3)), "milestone grant: 31 of 31 = all pieces earned by count alone");
        // Milestone-quest clause: completing the milestone quest itself earns
        // its piece even when the raw count is short (branching lines).
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis,
                Set.of(GearSetGrantDef.lockoutPermission("primis_main_quest_7.yml")), 4, false)
                .equals(Set.of(0)), "milestone grant: milestone quest 8 (file _7) completed = piece 0 earned");
        // End-state catch-up: a completed line earns everything regardless of count.
        check(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(pontis, Set.of(), 4, true)
                .equals(Set.of(0, 1, 2, 3)), "sweep backfill: lineComplete earns all 4 (catch-up)");
        check(excelemfixes.gearsets.grant.MilestonePolicy.completedCount(pontis, primisProgress.apply(16)) == 16,
                "completed count reads the line list, not just triggers");

        // Sweep backfill + exactly-once: owed = earned minus ledgered minus owned.
        {
            List<Integer> owed = GrantPolicy.missingPieces(pontisSet, Set.of(), Set.of(0));
            owed.retainAll(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(
                    pontis, primisProgress.apply(31), 4, false));
            check(owed.equals(List.of(1, 2, 3)),
                    "sweep backfill: full progress + piece 0 already ledgered = backfill 1-3 only (exactly-once)");
            List<Integer> owed2 = GrantPolicy.missingPieces(pontisSet, Set.of(), Set.of(0, 1, 2, 3));
            owed2.retainAll(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(
                    pontis, primisProgress.apply(31), 4, true));
            check(owed2.isEmpty(),
                    "exactly-once: v42 completion-granted player is owed nothing by the rework (no loss, no dupe)");
            List<Integer> owed3 = GrantPolicy.missingPieces(pontisSet,
                    Set.of(GrantPolicy.normalizeOwned("Pontis Mille Helm")), Set.of());
            owed3.retainAll(excelemfixes.gearsets.grant.MilestonePolicy.earnedPieces(
                    pontis, primisProgress.apply(8), 4, false));
            check(owed3.isEmpty(), "milestone grant: earned piece already owned is skipped");
        }

        // ---- Sweep reply outcome (SWEEP-REPLY-FIX-SPEC-20261201.md) ----
        // The /gearsets sweep reply reports verified routes AND
        // deferred-verification dispatches. v45 self-test leg 2
        // (Dec 1, 2026): the reply said "0 piece(s) routed" while
        // the same sweep ledgered 2 pieces - one through the
        // deferred verify poll, one through its chained re-sweep.
        {
            excelemfixes.gearsets.grant.SweepOutcome none =
                    new excelemfixes.gearsets.grant.SweepOutcome(0, 0);
            check(none.replyText("MikeExcel").equals(
                    "Gear Sets sweep for MikeExcel: 0 piece(s) routed to /rewardschest."),
                    "sweep reply: nothing pending = pre-fix wording byte-identical");
            check(new excelemfixes.gearsets.grant.SweepOutcome(2, 0).replyText("MikeExcel").equals(
                    "Gear Sets sweep for MikeExcel: 2 piece(s) routed to /rewardschest."),
                    "sweep reply: verified-only routes keep the plain wording");
            String leg2 = new excelemfixes.gearsets.grant.SweepOutcome(0, 1).replyText("MikeExcel");
            check(leg2.contains("0 piece(s) routed")
                    && leg2.contains("1 piece(s) dispatched, claim verification pending"),
                    "sweep reply: leg-2 regression - a deferred piece is named pending, not a bare 0");
            // Aggregation across lines: sweepPlayer sums per-line
            // outcomes with plus(), starting from ZERO.
            check(new excelemfixes.gearsets.grant.SweepOutcome(1, 0)
                    .plus(new excelemfixes.gearsets.grant.SweepOutcome(0, 1))
                    .plus(excelemfixes.gearsets.grant.SweepOutcome.ZERO)
                    .equals(new excelemfixes.gearsets.grant.SweepOutcome(1, 1)),
                    "sweep outcome: plus() aggregates routed + pending across lines");
            // Invariant pin: one grantLineIfComplete call contributes
            // at most 1 pending - the pending branch breaks, and the
            // hasPending guard blocks a second dispatch for the line -
            // so SweepOutcome(0, 1) is the max-pending shape per line,
            // and a two-line sweep of two lagging lines reads (0, 2).
            check(excelemfixes.gearsets.grant.SweepOutcome.ZERO
                    .plus(new excelemfixes.gearsets.grant.SweepOutcome(0, 1))
                    .plus(new excelemfixes.gearsets.grant.SweepOutcome(0, 1))
                    .equals(new excelemfixes.gearsets.grant.SweepOutcome(0, 2)),
                    "sweep outcome: at most 1 pending per line - two lagging lines read (0, 2)");
        }

        System.out.println("GearSetGrantTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
