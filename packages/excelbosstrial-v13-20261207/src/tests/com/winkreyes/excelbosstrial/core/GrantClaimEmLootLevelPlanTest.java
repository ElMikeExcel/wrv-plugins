/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.core;

import java.util.UUID;

/**
 * v13: the emlootlevel form's pure contract - the mode word,
 * the loot-file / level / key validation, and the once-scope
 * derivation. Garbage is refused at this layer with NO state
 * change; whether a well-formed file names a real EliteMobs
 * item is EM-registry-bound and stays adapter-side
 * (EmLootGateway.buildAtLevel), pinned by the rig proof.
 */
public final class GrantClaimEmLootLevelPlanTest {

    private static int passed;
    private static int failed;

    private static void check(boolean cond, String label) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + label);
        }
    }

    public static void main(String[] args) {
        check(GrantClaimPlan.isEmLootLevelForm("emlootlevel"), "the mode word matches");
        check(GrantClaimPlan.isEmLootLevelForm(" EmLootLevel "), "the mode word trims + folds case");
        check(!GrantClaimPlan.isEmLootLevelForm("emloot"), "emloot is not the emlootlevel form");
        check(!GrantClaimPlan.isEmLootForm("emlootlevel"), "emlootlevel is not the emloot form");
        check(!GrantClaimPlan.isEmLootLevelForm(null), "a null mode word is not the form");

        var ok = GrantClaimPlan.parseEmLootLevel("GK_loot_BO_staves.yml", "14",
                "primis_main_quest_21.yml:primis_terravilla_taking_out_the_trash_reward_sword.yml");
        check(ok.ok() && ok.plan().level() == 14
                        && "GK_loot_BO_staves.yml".equals(ok.plan().lootFile()),
                "the happy path parses file, level and key");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "1", "q.yml:r.yml").ok(), "level 1 allowed");
        check(GrantClaimPlan.parseEmLootLevel("a.yml",
                String.valueOf(GrantClaimPlan.MAX_LEVEL), "q.yml:r.yml").ok(), "the level bound itself is allowed");

        check(GrantClaimPlan.parseEmLootLevel("", "3", "q:r").error()
                == GrantClaimPlan.EmLootLevelError.LOOT_FILE, "empty loot file refused");
        check(GrantClaimPlan.parseEmLootLevel("a/b.yml", "3", "q:r").error()
                == GrantClaimPlan.EmLootLevelError.LOOT_FILE, "a path is not a bare file name");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "0", "q:r").error()
                == GrantClaimPlan.EmLootLevelError.LEVEL, "level zero refused");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "-1", "q:r").error()
                == GrantClaimPlan.EmLootLevelError.LEVEL, "negative level refused");
        check(GrantClaimPlan.parseEmLootLevel("a.yml",
                String.valueOf(GrantClaimPlan.MAX_LEVEL + 1), "q:r").error()
                == GrantClaimPlan.EmLootLevelError.LEVEL, "one over the level bound refused");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "abc", "q:r").error()
                == GrantClaimPlan.EmLootLevelError.LEVEL, "non-numeric level refused");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "3", "").error()
                == GrantClaimPlan.EmLootLevelError.KEY, "empty key refused");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "3", "has space").error()
                == GrantClaimPlan.EmLootLevelError.KEY, "a key with whitespace refused");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "3", "a/b").error()
                == GrantClaimPlan.EmLootLevelError.KEY, "a key with a slash refused (ledger id bound)");
        check(GrantClaimPlan.parseEmLootLevel("a.yml", "3", "x".repeat(121)).error()
                == GrantClaimPlan.EmLootLevelError.KEY, "an over-long key refused");

        UUID owner = UUID.fromString("e739fb4d-7cec-48f4-8a2b-7c25e27d8b9e");
        String scope = GrantClaimPlan.retroScope(owner, "q.yml:r.yml");
        check(scope.equals("retrogrant:" + owner + ":q.yml:r.yml"), "the scope names player + key");
        check(scope.length() <= 200 && !scope.contains("/"), "the scope fits the ledger id rules");
        check(!scope.equals(GrantClaimPlan.retroScope(
                UUID.fromString("d42cbce0-83f7-3e4b-9270-4bcab24ac603"), "q.yml:r.yml")),
                "a different player is a different scope");
        check(!scope.equals(GrantClaimPlan.retroScope(owner, "q2.yml:r.yml")),
                "a different key is a different scope");

        System.out.println("GrantClaimEmLootLevelPlanTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
