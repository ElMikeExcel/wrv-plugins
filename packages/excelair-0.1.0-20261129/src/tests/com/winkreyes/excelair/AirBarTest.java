import excelair.AirBar;

/** Bar rendering: segment counts, colour thresholds, seconds math. */
public final class AirBarTest {

    private static AirBar.Rendered r(int remaining, int max) {
        return AirBar.render(remaining, max, 10, 50, 30, true);
    }

    public static void run() {
        System.out.println("AirBarTest:");

        // Full air: 300 ticks max = 15 s, all 10 segments, OK.
        AirBar.Rendered full = r(300, 300);
        Check.eq(10, full.filledSegments(), "100% fills 10/10 segments");
        Check.eq(100, full.percent(), "100% percent");
        Check.eq(15, full.seconds(), "300 ticks = 15 s");
        Check.eq(AirBar.Level.OK, full.level(), "100% is OK");
        Check.eq("Air ▰▰▰▰▰▰▰▰▰▰ 15s", full.text(), "100% text");
        Check.ok(!full.text().contains("LOW AIR"), "100% has no LOW AIR");

        // 65%: 195 ticks. round(6.5) = 7 segments, still OK (> 50),
        // ceil(9.75) = 10 s.
        AirBar.Rendered r65 = r(195, 300);
        Check.eq(7, r65.filledSegments(), "65% fills 7/10 segments");
        Check.eq(65, r65.percent(), "65% percent");
        Check.eq(10, r65.seconds(), "195 ticks = 10 s (ceil)");
        Check.eq(AirBar.Level.OK, r65.level(), "65% is OK");

        // Warn boundary: exactly 50% is WARN (at or below warn).
        AirBar.Rendered r50 = r(150, 300);
        Check.eq(50, r50.percent(), "50% percent");
        Check.eq(AirBar.Level.WARN, r50.level(), "50% is WARN");
        Check.eq(5, r50.filledSegments(), "50% fills 5/10 segments");
        Check.eq(8, r50.seconds(), "150 ticks = 8 s (ceil)");
        Check.ok(!r50.text().contains("LOW AIR"), "50% has no LOW AIR");

        // Just above the warn boundary stays OK.
        Check.eq(AirBar.Level.OK, r(153, 300).level(), "51% is OK");

        // Critical boundary: exactly 30% is CRITICAL with LOW AIR.
        AirBar.Rendered r30 = r(90, 300);
        Check.eq(30, r30.percent(), "30% percent");
        Check.eq(3, r30.filledSegments(), "30% fills 3/10 segments");
        Check.eq(AirBar.Level.CRITICAL, r30.level(), "30% is CRITICAL");
        Check.ok(r30.text().contains("LOW AIR"), "30% shows LOW AIR");
        Check.eq(5, r30.seconds(), "90 ticks = 5 s (ceil)");

        // Empty: pinned empty red bar, 0 s, LOW AIR.
        AirBar.Rendered r0 = r(0, 300);
        Check.eq(0, r0.filledSegments(), "0% fills 0/10 segments");
        Check.eq(0, r0.percent(), "0% percent");
        Check.eq(0, r0.seconds(), "0 ticks = 0 s");
        Check.eq(AirBar.Level.CRITICAL, r0.level(), "0% is CRITICAL");
        Check.eq("Air ▱▱▱▱▱▱▱▱▱▱ 0s LOW AIR", r0.text(), "0% text");

        // Seconds math across the range (ceil; any air left >= 1 s).
        Check.eq(15, r(300, 300).seconds(), "seconds 300 -> 15");
        Check.eq(9, r(180, 300).seconds(), "seconds 180 -> 9");
        Check.eq(1, r(20, 300).seconds(), "seconds 20 -> 1");
        Check.eq(1, r(19, 300).seconds(), "seconds 19 -> 1");
        Check.eq(1, r(1, 300).seconds(), "seconds 1 -> 1");
        Check.eq(0, r(0, 300).seconds(), "seconds 0 -> 0");

        // show-seconds off: bar only, no trailing seconds.
        AirBar.Rendered noSec = AirBar.render(300, 300, 10, 50, 30, false);
        Check.eq("Air ▰▰▰▰▰▰▰▰▰▰", noSec.text(), "no-seconds text");

        // Bar length is honoured: 20 segments at 50% fills 10.
        AirBar.Rendered wide = AirBar.render(150, 300, 20, 50, 30, true);
        Check.eq(10, wide.filledSegments(), "bar-length 20 at 50% fills 10");

        // Clamps: over-max renders as full, negative as empty.
        Check.eq(100, r(450, 300).percent(), "over-max clamps to 100%");
        Check.eq(10, r(450, 300).filledSegments(), "over-max fills bar");
        Check.eq(0, r(-20, 300).percent(), "negative clamps to 0%");
        Check.eq(0, r(-20, 300).filledSegments(), "negative fills none");

        // Degenerate max air: no crash, treated as nothing to warn on.
        AirBar.Rendered degenerate = r(0, 0);
        Check.eq(100, degenerate.percent(), "maxAir 0 -> 100%");
        Check.eq(AirBar.Level.OK, degenerate.level(), "maxAir 0 -> OK");
    }
}
