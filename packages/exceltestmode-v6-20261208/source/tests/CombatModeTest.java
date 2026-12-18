import exceltestmode.CombatMode;

import java.time.Instant;

/** v6 Combat Mode pure-logic checks: dial clamping, session lifecycle, markers, log lines. */
public final class CombatModeTest {
    public static void run() {
        System.out.println("CombatModeTest:");
        // dial clamping
        Check.close(100.0, CombatMode.sanitizeAccuracy(150), "accuracy clamps at 100");
        Check.close(0.0, CombatMode.sanitizeAccuracy(-5), "accuracy clamps at 0");
        Check.close(50.0, CombatMode.sanitizeAccuracy(50), "accuracy 50 passes through");
        Check.close(100.0, CombatMode.sanitizeAccuracy(Double.NaN), "NaN accuracy falls back to 100");

        // session lifecycle: default OFF
        CombatMode.Session s = new CombatMode.Session();
        Check.ok(!s.armed(), "new session starts DISARMED (default OFF)");
        Check.close(100.0, s.accuracy(), "new session dial defaults to 100");
        s.setAccuracy(50);
        Check.close(50.0, s.accuracy(), "dial set while disarmed is stored");
        Check.ok(!s.armed(), "setting the dial does not arm");
        s.arm(Instant.parse("2026-12-08T22:36:00Z"), "Rcon");
        Check.ok(s.armed(), "arm() arms");
        Check.close(50.0, s.accuracy(), "arm keeps the stored dial");
        Check.ok("Rcon".equals(s.armedBy()), "arm records who armed");
        s.arm(25, Instant.parse("2026-12-08T22:37:00Z"), "Rcon");
        Check.close(25.0, s.accuracy(), "arm(accuracy) sets the dial in one step");
        s.disarm();
        Check.ok(!s.armed(), "disarm() disarms");
        Check.ok(s.armedAt() == null, "disarm clears armedAt");

        // markers the body parses
        Check.ok(CombatMode.markerArmed(50).equals("[ExcelTestMode] COMBATMODE ARMED accuracy=50.0"),
                "ARMED marker format");
        Check.ok(CombatMode.markerArmed(100).contains("accuracy=100.0"), "ARMED marker at 100");
        Check.ok(CombatMode.markerDisarmed().equals("[ExcelTestMode] COMBATMODE DISARMED"),
                "DISARMED marker format");

        // log line carries player, action, accuracy, issuer
        String line = CombatMode.logLine(Instant.parse("2026-12-08T22:36:00Z"),
                "BodyProof", "0715ccae-0747-35ea-9647-3739827d3db2", "ARM", 50.0, "Rcon");
        Check.ok(line.contains("player=BodyProof") && line.contains("action=ARM")
                && line.contains("accuracy=50.0") && line.contains("by=Rcon")
                && line.contains("2026-12-08T22:36:00Z"), "log line format");
        String dline = CombatMode.logLine(Instant.parse("2026-12-08T22:40:00Z"),
                "BodyProof", "0715ccae-0747-35ea-9647-3739827d3db2", "DISARM", null, "Rcon");
        Check.ok(!dline.contains("accuracy="), "DISARM log line carries no accuracy");
    }
}
