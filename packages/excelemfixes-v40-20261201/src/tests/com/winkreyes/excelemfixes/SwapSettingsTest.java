import excelemfixes.bedrockabilities.SwapSettings;

/**
 * Swap settings (ExcelEMFixes v35, bedrock-abilities):
 * the shipped defaults and the refresh-period clamps.
 */
public final class SwapSettingsTest {

    public static void run() {
        System.out.println("== SwapSettingsTest ==");
        settingsClamps();
    }

    private static void settingsClamps() {
        Check.ok(SwapSettings.DEFAULTS.enabled(), "the leg ships on");
        Check.ok(SwapSettings.DEFAULTS.fireOnUseClick(), "use-click firing ships on");
        Check.eq(20, SwapSettings.DEFAULTS.refreshTicks(), "refresh ships at 20 ticks");
        Check.ok(!SwapSettings.OFF.enabled(), "OFF is off");
        Check.eq(1, SwapSettings.of(true, true, 0).refreshTicks(),
                "refresh clamps at the 1-tick floor");
        Check.eq(1, SwapSettings.of(true, true, -50).refreshTicks(),
                "a negative refresh clamps at the floor");
        Check.eq(200, SwapSettings.of(true, true, 99999).refreshTicks(),
                "refresh clamps at the 200-tick ceiling");
        Check.eq(45, SwapSettings.of(false, false, 45).refreshTicks(),
                "an in-band refresh passes through");
        Check.ok(!SwapSettings.of(true, false, 20).fireOnUseClick(),
                "the use-click flag parses off");
    }
}
