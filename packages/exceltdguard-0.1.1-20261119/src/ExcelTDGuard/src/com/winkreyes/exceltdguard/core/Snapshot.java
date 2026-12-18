package com.winkreyes.exceltdguard.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One player's pre-TD state, captured at the non-TD -> TD crossing
 * (SCOPE.md sections 4-5). Pure data, Bukkit-free so the JVM suites
 * can pin its round-trip and purge behaviour.
 *
 * Fields mirror SCOPE section 4 exactly: food trio (foodLevel,
 * saturation, exhaustion), flight trio (allowFlight, flying,
 * flySpeed), taken-at epoch ms, entry world name, the
 * mid-session-capture flag (join/onEnable reconciliation inside TD
 * with no prior snapshot - food may already be drained), and the
 * flight-strip-pending flag (exit restore deferred the flight strip
 * because the player was airborne; the sweep applies it on ground).
 */
public record Snapshot(
        int food,
        float saturation,
        float exhaustion,
        boolean allowFlight,
        boolean flying,
        float flySpeed,
        long takenAt,
        String entryWorld,
        boolean midSessionCapture,
        boolean flightStripPending) {

    public Snapshot {
        // Clamp to vanilla ranges; a corrupt file degrades, never throws.
        food = Math.max(0, Math.min(20, food));
        saturation = Float.isFinite(saturation) ? Math.max(0f, Math.min(20f, saturation)) : 0f;
        exhaustion = Float.isFinite(exhaustion) ? Math.max(0f, exhaustion) : 0f;
        flySpeed = Float.isFinite(flySpeed) ? Math.max(-1f, Math.min(1f, flySpeed)) : 0.1f;
        if (entryWorld == null) entryWorld = "";
    }

    public Snapshot withFlightStripPending(boolean pending) {
        return new Snapshot(food, saturation, exhaustion, allowFlight, flying,
                flySpeed, takenAt, entryWorld, midSessionCapture, pending);
    }

    /** Serialize to the snapshots.yml entry shape (SCOPE section 4). */
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("food", food);
        m.put("saturation", (double) saturation);
        m.put("exhaustion", (double) exhaustion);
        m.put("allow-flight", allowFlight);
        m.put("flying", flying);
        m.put("fly-speed", (double) flySpeed);
        m.put("taken-at", takenAt);
        m.put("entry-world", entryWorld);
        m.put("mid-session-capture", midSessionCapture);
        m.put("flight-strip-pending", flightStripPending);
        return m;
    }

    /** Parse one snapshots.yml entry; null/missing pieces degrade to defaults. */
    public static Snapshot fromMap(Map<String, Object> m) {
        if (m == null) return null;
        int food = asInt(m.get("food"), 20);
        float sat = (float) asDouble(m.get("saturation"), 5.0);
        float exh = (float) asDouble(m.get("exhaustion"), 0.0);
        boolean allow = asBool(m.get("allow-flight"), false);
        boolean flying = asBool(m.get("flying"), false);
        float speed = (float) asDouble(m.get("fly-speed"), 0.1);
        long taken = asLong(m.get("taken-at"), 0L);
        Object ew = m.get("entry-world");
        String entry = ew == null ? "" : ew.toString();
        boolean mid = asBool(m.get("mid-session-capture"), false);
        boolean pending = asBool(m.get("flight-strip-pending"), false);
        return new Snapshot(food, sat, exh, allow, flying, speed, taken, entry, mid, pending);
    }

    static int asInt(Object o, int dflt) {
        return o instanceof Number n ? n.intValue() : dflt;
    }

    static double asDouble(Object o, double dflt) {
        return o instanceof Number n ? n.doubleValue() : dflt;
    }

    static long asLong(Object o, long dflt) {
        return o instanceof Number n ? n.longValue() : dflt;
    }

    static boolean asBool(Object o, boolean dflt) {
        return o instanceof Boolean b ? b : dflt;
    }

    /** Stale purge rule (SCOPE section 4): older than maxAgeDays at enable. */
    public boolean isStale(long nowMs, int maxAgeDays) {
        if (maxAgeDays <= 0) return false;
        long maxMs = maxAgeDays * 86_400_000L;
        return takenAt > 0 && (nowMs - takenAt) > maxMs;
    }
}
