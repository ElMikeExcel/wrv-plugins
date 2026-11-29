package com.winkreyes.excelatlas.core;

/**
 * Phase 1 settings (DESIGN.md §2, §11): refresh a few times per
 * second, tunable; degrade gracefully by stepping the rate down as
 * player count rises. Pure data + validation. Pure JVM.
 */
public final class AtlasSettings {

    /** Default refresh: every 4 ticks = 5 frames/sec. */
    public static final int DEFAULT_REFRESH_TICKS = 4;
    public static final int MIN_REFRESH_TICKS = 2;
    public static final int MAX_REFRESH_TICKS = 20;

    private final int refreshTicks;
    private final boolean markersDefaultOn;
    private final int defaultZoomSlot;

    public AtlasSettings(int refreshTicks, boolean markersDefaultOn, int defaultZoomSlot) {
        if (refreshTicks < MIN_REFRESH_TICKS || refreshTicks > MAX_REFRESH_TICKS) {
            throw new IllegalArgumentException("refreshTicks must be " + MIN_REFRESH_TICKS
                    + ".." + MAX_REFRESH_TICKS + ": " + refreshTicks);
        }
        if (defaultZoomSlot < 0 || defaultZoomSlot >= ZoomLevel.PHASE1_INDICES.length) {
            throw new IllegalArgumentException("defaultZoomSlot must be 0..2: " + defaultZoomSlot);
        }
        this.refreshTicks = refreshTicks;
        this.markersDefaultOn = markersDefaultOn;
        this.defaultZoomSlot = defaultZoomSlot;
    }

    public static AtlasSettings defaults() {
        return new AtlasSettings(DEFAULT_REFRESH_TICKS, true, 1);
    }

    public int refreshTicks() {
        return refreshTicks;
    }

    public boolean markersDefaultOn() {
        return markersDefaultOn;
    }

    public int defaultZoomSlot() {
        return defaultZoomSlot;
    }

    /** Graceful degradation: step the refresh interval up once past 10 holders, again past 25. */
    public int effectiveRefreshTicks(int holderCount) {
        if (holderCount > 25) return Math.min(MAX_REFRESH_TICKS, refreshTicks * 2);
        if (holderCount > 10) return Math.min(MAX_REFRESH_TICKS, refreshTicks + 2);
        return refreshTicks;
    }
}
