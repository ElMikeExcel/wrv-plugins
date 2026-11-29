public class TestMain {
    public static void main(String[] args) throws Exception {
        SnapshotTest.run();
        TDPredicateTest.run();
        TransitionLogicTest.run();
        FlightDecisionTest.run();
        TDGuardSettingsTest.run();
        PluginYmlGuardTest.run();
        SessionBoundaryTest.run();
        System.out.println("TOTAL: " + Check.passed + " passed, " + Check.failed + " failed");
        if (Check.failed > 0) System.exit(1);
    }
}
