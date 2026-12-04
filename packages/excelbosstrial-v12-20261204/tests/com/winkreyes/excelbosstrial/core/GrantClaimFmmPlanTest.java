/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.core;

/**
 * 0.5.11: the fmm form's pure contract - the mode word, the
 * item-id and count validation. Garbage is refused at this
 * layer with NO state change; whether a well-formed id names
 * a real FMM item is FMM-registry-bound and stays
 * adapter-side (FmmGateway), pinned by the mirror proof, the
 * same split the emloot form keeps with EM's registry.
 */
public final class GrantClaimFmmPlanTest {

    private static int passed;
    private static int failed;

    private static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }

    public static void main(String[] args) {
        check(GrantClaimPlan.isFmmForm("fmm"), "the mode word matches");
        check(GrantClaimPlan.isFmmForm(" FmM "), "the mode word trims + folds case");
        check(!GrantClaimPlan.isFmmForm("emloot"), "emloot is not the fmm form");
        check(!GrantClaimPlan.isFmmForm("signature"), "signature is not the fmm form");
        check(!GrantClaimPlan.isFmmForm(null), "a null mode word is not the fmm form");
        check(!GrantClaimPlan.isEmLootForm("fmm"), "fmm is not the emloot form");

        var bare = GrantClaimPlan.parseFmm("fmm_christmas_free_hot_cocoa", null);
        check(bare.ok() && bare.plan().count() == 1
                        && "fmm_christmas_free_hot_cocoa".equals(bare.plan().itemId()),
                "no count word defaults to 1");
        var counted = GrantClaimPlan.parseFmm("fmm_christmas_free_hot_cocoa", "3");
        check(counted.ok() && counted.plan().count() == 3, "an explicit count parses");
        check(GrantClaimPlan.parseFmm("some_item", String.valueOf(GrantClaimPlan.MAX_COUNT)).ok(),
                "the 64x64 bound itself is allowed");

        check(GrantClaimPlan.parseFmm("", "1").error() == GrantClaimPlan.FmmError.ITEM_ID, "empty id refused");
        check(GrantClaimPlan.parseFmm("   ", "1").error() == GrantClaimPlan.FmmError.ITEM_ID, "blank id refused");
        check(GrantClaimPlan.parseFmm(null, "1").error() == GrantClaimPlan.FmmError.ITEM_ID, "null id refused");
        check(GrantClaimPlan.parseFmm("a/b", "1").error() == GrantClaimPlan.FmmError.ITEM_ID, "a path refused");
        check(GrantClaimPlan.parseFmm("a\\b", "1").error() == GrantClaimPlan.FmmError.ITEM_ID, "a windows path refused");
        check(GrantClaimPlan.parseFmm("a b", "1").error() == GrantClaimPlan.FmmError.ITEM_ID, "whitespace refused");

        check(GrantClaimPlan.parseFmm("a", "0").error() == GrantClaimPlan.FmmError.COUNT, "zero refused");
        check(GrantClaimPlan.parseFmm("a", "-2").error() == GrantClaimPlan.FmmError.COUNT, "negative refused");
        check(GrantClaimPlan.parseFmm("a", String.valueOf(GrantClaimPlan.MAX_COUNT + 1)).error() == GrantClaimPlan.FmmError.COUNT, "one over the bound refused");
        check(GrantClaimPlan.parseFmm("a", "abc").error() == GrantClaimPlan.FmmError.COUNT, "non-numeric refused");
        check(GrantClaimPlan.parseFmm("a", "").error() == GrantClaimPlan.FmmError.COUNT, "an empty count word is junk");

        System.out.println("GrantClaimFmmPlanTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) { System.exit(1); }
    }
}
