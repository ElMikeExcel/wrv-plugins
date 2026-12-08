/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.dragon;

import com.winkreyes.excelbosstrial.dragon.DamageGovernor;
import com.winkreyes.excelbosstrial.dragon.ElitePhaseCarry;
import com.winkreyes.excelbosstrial.dragon.TrialConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v14 D: the tester cap exemption as GATED TEST INSTRUMENTATION.
 * The exemption requires ALL THREE conditions - config gate
 * testmode.cap-exempt.enabled ON, the damager carrying the
 * in-game tester tag, AND the damager's account on the tester
 * list. Every missing condition stays capped at 45 HP/hit.
 * The four required cases run end-to-end through DamageGovernor
 * with a 992-damage hit against the shipped 45 HP cap.
 */
public final class CapExemptGateTest {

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

    /** Govern one 992 hit the way DragonChapter does: the pure
     *  rule decides the flag, the governor applies it. */
    private static double governed(boolean gate, boolean tagged, boolean listed) {
        Map<String, Object> m = new HashMap<>();
        m.put("caps.per-event-damage", 45.0);
        m.put("caps.explosion-per-tick", 60.0);
        boolean exempt = ElitePhaseCarry.capExempt(gate, tagged, listed);
        return new DamageGovernor().govern(992, false, 1, TrialConfig.fromMap(m), exempt).damage;
    }

    public static void main(String[] args) {
        // (1) untagged + listed stays capped.
        check(governed(true, false, true) == 45.0,
                "(1) gate on, untagged, listed -> capped at 45");
        // (2) tagged + unlisted stays capped.
        check(governed(true, true, false) == 45.0,
                "(2) gate on, tagged, unlisted -> capped at 45");
        // (3) gate off + tagged + listed stays capped.
        check(governed(false, true, true) == 45.0,
                "(3) gate off, tagged, listed -> capped at 45");
        // (4) gate on + tagged + listed is exempt.
        check(governed(true, true, true) == 992.0,
                "(4) gate on, tagged, listed -> exempt (992 through)");

        // Defaults: gate OFF, tester list EMPTY.
        TrialConfig d = TrialConfig.defaults();
        check(!d.capExemptEnabled, "defaults: cap-exempt gate is OFF");
        check(d.capExemptTesters.isEmpty(), "defaults: tester list is EMPTY");
        check(!ElitePhaseCarry.capExempt(d.capExemptEnabled, true, true),
                "defaults: even tagged+listed cannot be exempt with the shipped defaults");

        // Config parsing: gate + list come through fromMap.
        Map<String, Object> m = new HashMap<>();
        m.put("testmode.cap-exempt.enabled", true);
        m.put("testmode.cap-exempt.testers", List.of("MikeExcel", "00000000-0000-0000-0000-000000000001"));
        TrialConfig c = TrialConfig.fromMap(m);
        check(c.capExemptEnabled, "fromMap: gate parses on");
        check(c.capExemptListed("mikeexcel", null), "fromMap: listed by name, case-insensitive");
        check(c.capExemptListed("Nobody", "00000000-0000-0000-0000-000000000001"),
                "fromMap: listed by UUID");
        check(!c.capExemptListed("Nobody", "00000000-0000-0000-0000-000000000099"),
                "fromMap: unlisted account is not listed");

        System.out.println("CapExemptGateTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
