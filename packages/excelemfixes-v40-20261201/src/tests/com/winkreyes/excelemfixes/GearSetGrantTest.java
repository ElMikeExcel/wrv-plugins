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

        System.out.println("GearSetGrantTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
