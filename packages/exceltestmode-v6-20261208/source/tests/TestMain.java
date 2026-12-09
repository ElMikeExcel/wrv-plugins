public class TestMain {
    public static void main(String[] args) throws Exception {
        TestModeTest.run();
        GainSuppressionTest.run();
        DownedBlockTest.run();
        FloorGuardTest.run();
        CombatModeTest.run();
        PluginYmlParseTest.run();
        System.out.println("TOTAL: " + Check.passed + " passed, " + Check.failed + " failed");
        if (Check.failed > 0) System.exit(1);
    }
}
