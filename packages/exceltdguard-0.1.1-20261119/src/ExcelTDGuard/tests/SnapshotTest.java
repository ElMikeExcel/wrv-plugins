import com.winkreyes.exceltdguard.core.Snapshot;

import java.util.Map;

/** Snapshot round-trip + clamp + stale purge pins (SCOPE sections 4-5). */
public final class SnapshotTest {
    public static void run() {
        System.out.println("SnapshotTest:");
        Snapshot s = new Snapshot(14, 3.5f, 1.25f, false, false, 0.1f,
                1763496000000L, "etd_spawn", false, false);
        Map<String, Object> m = s.toMap();
        Snapshot back = Snapshot.fromMap(m);
        Check.eq(s, back, "round-trip preserves every field");
        Check.eq(14, back.food(), "food survives round-trip");
        Check.close(3.5, back.saturation(), "saturation survives round-trip");
        Check.close(1.25, back.exhaustion(), "exhaustion survives round-trip");
        Check.close(0.1, back.flySpeed(), "flySpeed survives round-trip");
        Check.eq("etd_spawn", back.entryWorld(), "entry world survives round-trip");

        Snapshot flighty = new Snapshot(20, 5f, 0f, true, true, 0.3f,
                1000L, "world", true, true);
        Snapshot flightyBack = Snapshot.fromMap(flighty.toMap());
        Check.eq(flighty, flightyBack, "flight + flags round-trip");
        Check.ok(flightyBack.midSessionCapture(), "mid-session flag round-trips");
        Check.ok(flightyBack.flightStripPending(), "strip-pending flag round-trips");

        Snapshot clamped = new Snapshot(99, 99f, -5f, false, false, 9f, 0L, null, false, false);
        Check.eq(20, clamped.food(), "food clamps to 20");
        Check.close(20.0, clamped.saturation(), "saturation clamps to 20");
        Check.close(0.0, clamped.exhaustion(), "negative exhaustion clamps to 0");
        Check.close(1.0, clamped.flySpeed(), "flySpeed clamps to 1");
        Check.eq("", clamped.entryWorld(), "null entry world becomes empty");

        Snapshot nan = new Snapshot(10, Float.NaN, Float.NaN, false, false, Float.NaN, 0L, "w", false, false);
        Check.close(0.0, nan.saturation(), "NaN saturation degrades to 0");
        Check.close(0.1, nan.flySpeed(), "NaN flySpeed degrades to default 0.1");

        Check.eq(null, Snapshot.fromMap(null), "null map parses to null");

        Snapshot deferred = s.withFlightStripPending(true);
        Check.ok(deferred.flightStripPending(), "withFlightStripPending sets the flag");
        Check.eq(s.food(), deferred.food(), "withFlightStripPending keeps food");

        long now = 1763496000000L + 31L * 86_400_000L;
        Check.ok(s.isStale(now, 30), "31-day-old snapshot is stale at max-age 30");
        Check.ok(!s.isStale(1763496000000L + 29L * 86_400_000L, 30), "29-day-old snapshot is not stale");
        Check.ok(!s.isStale(now, 0), "max-age 0 never purges");
    }
}
