public class TestMain {
    public static void main(String[] args) throws Exception {
        GraceStateTest.run();
        GraceSettingsTest.run();
        PluginYmlGuardTest.run();
        ListenerWiringTest.run();
        System.out.println("TOTAL: " + Check.passed + " passed, " + Check.failed + " failed");
        if (Check.failed > 0) System.exit(1);
    }
}
