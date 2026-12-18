package com.winkreyes.excellogingrace;

/**
 * Bukkit-free settings holder for ExcelLoginGrace. Values come from
 * config.yml via the plugin main class; this class owns the defaults
 * and the clamping so both are unit-testable without a server.
 */
public final class GraceSettings {

    public static final int DEFAULT_SECONDS = 10;
    public static final int MIN_SECONDS = 1;
    public static final int MAX_SECONDS = 120;
    public static final boolean DEFAULT_MESSAGE_ON_JOIN = true;
    public static final String DEFAULT_JOIN_MESSAGE =
            "Login grace: no damage for %seconds% seconds. It ends when you move or attack.";

    private final int graceSeconds;
    private final boolean messageOnJoin;
    private final String joinMessage;
    private final boolean debug;

    public GraceSettings(int graceSeconds, boolean messageOnJoin, String joinMessage, boolean debug) {
        this.graceSeconds = clampSeconds(graceSeconds);
        this.messageOnJoin = messageOnJoin;
        this.joinMessage = (joinMessage == null || joinMessage.isEmpty())
                ? DEFAULT_JOIN_MESSAGE : joinMessage;
        this.debug = debug;
    }

    public static GraceSettings defaults() {
        return new GraceSettings(DEFAULT_SECONDS, DEFAULT_MESSAGE_ON_JOIN, DEFAULT_JOIN_MESSAGE, false);
    }

    /** D132 fixes 10 seconds; the config may move it, but never to an
     * abusive or useless value. */
    public static int clampSeconds(int seconds) {
        if (seconds < MIN_SECONDS) {
            return MIN_SECONDS;
        }
        if (seconds > MAX_SECONDS) {
            return MAX_SECONDS;
        }
        return seconds;
    }

    public int graceSeconds() {
        return graceSeconds;
    }

    public long durationMillis() {
        return (long) graceSeconds * 1000L;
    }

    public boolean messageOnJoin() {
        return messageOnJoin;
    }

    public String joinMessage() {
        return joinMessage;
    }

    /** Join message with %seconds% substituted. */
    public String formattedJoinMessage() {
        return joinMessage.replace("%seconds%", Integer.toString(graceSeconds));
    }

    public boolean debug() {
        return debug;
    }
}
