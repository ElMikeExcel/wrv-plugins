import com.winkreyes.excellogingrace.GraceSettings;

public final class GraceSettingsTest {
    public static void run() {
        System.out.println("GraceSettingsTest:");
        GraceSettings d = GraceSettings.defaults();
        Check.eq(10, d.graceSeconds(), "defaultsAre10sMessageOn: seconds 10");
        Check.ok(d.messageOnJoin(), "defaultsAre10sMessageOn: message on");
        Check.eq(10_000L, d.durationMillis(), "defaultsAre10sMessageOn: 10000ms");
        Check.ok(!d.debug(), "defaultsAre10sMessageOn: debug off");

        Check.eq(1, GraceSettings.clampSeconds(0), "clampLow: 0 -> 1");
        Check.eq(1, GraceSettings.clampSeconds(-5), "clampLow: -5 -> 1");
        Check.eq(120, GraceSettings.clampSeconds(999), "clampHigh: 999 -> 120");
        Check.eq(120, GraceSettings.clampSeconds(121), "clampHigh: 121 -> 120");
        Check.eq(10, GraceSettings.clampSeconds(10), "clampKeepsInRange: 10 stays 10");

        GraceSettings custom = new GraceSettings(30, false, "Grace %seconds%s.", true);
        Check.eq(30_000L, custom.durationMillis(), "customDurationMillis: 30s -> 30000ms");
        Check.ok(!custom.messageOnJoin(), "customMessageKept: message off");
        Check.eq("Grace 30s.", custom.formattedJoinMessage(), "customMessageKept: %seconds% substituted");

        GraceSettings nullMsg = new GraceSettings(10, true, null, false);
        Check.eq(GraceSettings.DEFAULT_JOIN_MESSAGE, nullMsg.joinMessage(),
                "nullJoinMessageFallsBackToDefault");
        Check.ok(nullMsg.formattedJoinMessage().contains("10"),
                "defaultJoinMessageCarriesSeconds");
    }
}
