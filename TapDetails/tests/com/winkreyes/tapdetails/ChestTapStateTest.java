package com.winkreyes.tapdetails;

/** Plain-main unit tests for the pure ChestTapState machine (no JUnit dep). */
public final class ChestTapStateTest {
    static int pass = 0, fail = 0;
    static void check(String name, boolean ok) {
        if (ok) { pass++; System.out.println("PASS " + name); }
        else { fail++; System.out.println("FAIL " + name); }
    }
    public static void main(String[] args) {
        ChestTapState s = new ChestTapState(30_000L);
        check("first tap arms", s.tap(3, "APPLE|", 1_000L) == ChestTapState.Result.ARM);
        check("armed slot recorded", s.armedSlot() == 3 && s.isArmed(2_000L));
        check("second tap same slot+item passes", s.tap(3, "APPLE|", 2_000L) == ChestTapState.Result.PASS);
        check("pass disarms", !s.isArmed(2_001L) && s.armedSlot() == -1);
        check("tap after pass re-arms", s.tap(3, "APPLE|", 3_000L) == ChestTapState.Result.ARM);

        ChestTapState d = new ChestTapState(30_000L);
        d.tap(3, "APPLE|", 0L);
        check("different slot re-arms not pass", d.tap(4, "APPLE|", 100L) == ChestTapState.Result.ARM && d.armedSlot() == 4);
        check("different item re-arms not pass", d.tap(4, "BOOK|", 200L) == ChestTapState.Result.ARM);

        ChestTapState t = new ChestTapState(30_000L);
        t.tap(0, "APPLE|", 0L);
        check("tap after timeout re-arms not pass", t.tap(0, "APPLE|", 30_001L) == ChestTapState.Result.ARM);
        check("tap at exactly timeout passes", t.tap(0, "APPLE|", 60_001L) == ChestTapState.Result.PASS);

        ChestTapState c = new ChestTapState(30_000L);
        c.tap(1, "APPLE|", 0L); c.clear();
        check("clear disarms; next tap arms", !c.isArmed(10L) && c.tap(1, "APPLE|", 20L) == ChestTapState.Result.ARM);

        boolean threw = false;
        try { new ChestTapState(0L); } catch (IllegalArgumentException e) { threw = true; }
        check("non-positive timeout rejected", threw);

        check("chest types include CHEST/BARREL/SHULKER_BOX",
            ChestTypes.includes("CHEST") && ChestTypes.includes("BARREL")
            && ChestTypes.includes("SHULKER_BOX") && ChestTypes.includes("ENDER_CHEST"));
        check("chest types exclude PLAYER/CRAFTING",
            !ChestTypes.includes("PLAYER") && !ChestTypes.includes("CRAFTING")
            && !ChestTypes.includes(null));

        System.out.println("RESULT pass=" + pass + " fail=" + fail);
        if (fail > 0) System.exit(1);
    }
}
