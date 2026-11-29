package com.winkreyes.excelatlas;

import org.bukkit.map.MapView;

/** Per-player Atlas state: zoom slot, marker toggle, the player's MapView, last sent frame signature. */
public final class AtlasPlayerState {

    private int zoomSlot;
    private boolean markersOn;
    private MapView mapView;
    private String lastSignature = "";
    private long nextRefreshMs = 0;

    public AtlasPlayerState(int defaultZoomSlot, boolean markersDefaultOn) {
        this.zoomSlot = defaultZoomSlot;
        this.markersOn = markersDefaultOn;
    }

    public int zoomSlot() {
        return zoomSlot;
    }

    public void setZoomSlot(int zoomSlot) {
        this.zoomSlot = zoomSlot;
        this.mapView = null; // zoom change needs a fresh MapView (new scale)
        this.lastSignature = "";
    }

    public boolean markersOn() {
        return markersOn;
    }

    public void setMarkersOn(boolean markersOn) {
        this.markersOn = markersOn;
        this.lastSignature = "";
    }

    public MapView mapView() {
        return mapView;
    }

    public void setMapView(MapView mapView) {
        this.mapView = mapView;
    }

    public String lastSignature() {
        return lastSignature;
    }

    public void setLastSignature(String lastSignature) {
        this.lastSignature = lastSignature;
    }

    public long nextRefreshMs() {
        return nextRefreshMs;
    }

    public void setNextRefreshMs(long nextRefreshMs) {
        this.nextRefreshMs = nextRefreshMs;
    }
}
