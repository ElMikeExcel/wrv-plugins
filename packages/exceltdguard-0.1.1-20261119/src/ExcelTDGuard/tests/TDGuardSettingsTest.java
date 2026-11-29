import com.winkreyes.exceltdguard.core.TDGuardSettings;

import java.util.List;

/** Settings parse pins (SCOPE section 4 config shape + probe defaults). */
public final class TDGuardSettingsTest {
    public static void run() {
        System.out.println("TDGuardSettingsTest:");
        TDGuardSettings d = TDGuardSettings.defaults();
        Check.ok(d.tdNames().contains("etd_spawn"), "default names carry the hub");
        Check.ok(d.tdNamePrefixes().contains("etd_"), "default name prefixes carry the probe prefix rule");
        Check.ok(d.tdKeys().contains("minecraft:etd_spawn"), "default keys carry the hub key");
        Check.ok(d.tdKeyPrefixes().contains("minecraft:etd_"), "default key prefixes carry the probe prefix rule");
        Check.ok(d.keepFlightPermissions().contains("essentials.fly"), "default keep-flight carries essentials.fly");
        Check.ok(d.keepFlightPermissions().contains("exceltdguard.keepflight"), "default keep-flight carries the plugin permission");
        Check.eq(100, d.sweepPeriodTicks(), "default sweep is 100 ticks");
        Check.eq(30, d.snapshotMaxAgeDays(), "default max age is 30 days");
        Check.ok(!d.debug(), "default debug off");
        Check.eq(200, d.entryFlightGuardMaxTicks(), "default entry guard window is 200 ticks");

        TDGuardSettings clamped = TDGuardSettings.of(null, null, null, null, null, 1, 99999, null, 1);
        Check.eq(20, clamped.sweepPeriodTicks(), "sweep clamps up to 20");
        Check.eq(3650, clamped.snapshotMaxAgeDays(), "max age clamps to 3650");
        Check.eq(20, clamped.entryFlightGuardMaxTicks(), "guard window clamps up to 20");
        TDGuardSettings clamped2 = TDGuardSettings.of(null, null, null, null, null, 999999, -5, true, 99999);
        Check.eq(72000, clamped2.sweepPeriodTicks(), "sweep clamps down to 72000");
        Check.eq(0, clamped2.snapshotMaxAgeDays(), "negative max age clamps to 0 (never purge)");
        Check.eq(1200, clamped2.entryFlightGuardMaxTicks(), "guard window clamps down to 1200");
        Check.ok(clamped2.debug(), "explicit debug true honored");

        TDGuardSettings custom = TDGuardSettings.of(
                List.of(" etd_spawn ", "", "etd_spawn", "custom_hub"), null, null, null,
                List.of("my.perm"), null, null, null, null);
        Check.eq(2, custom.tdNames().size(), "provided names normalized (trim, blanks dropped, dupes collapsed)");
        Check.ok(custom.tdNames().contains("custom_hub"), "provided custom name kept");
        Check.eq(1, custom.keepFlightPermissions().size(), "provided keep-flight list replaces defaults");

        TDGuardSettings emptyList = TDGuardSettings.of(List.of(), null, null, null, null, null, null, null, null);
        Check.ok(emptyList.tdNames().isEmpty(), "explicitly empty name list is honored, not second-guessed");
    }
}
