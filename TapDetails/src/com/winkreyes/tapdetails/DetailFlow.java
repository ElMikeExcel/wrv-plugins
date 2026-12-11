package com.winkreyes.tapdetails;

import java.util.List;
import java.util.Objects;

/**
 * Pure two-tap state machine (no Bukkit), unit-tested directly.
 * States: LIST -> (tap entry i) -> DETAIL(i) -> Select => SELECTED(id)
 *                                          -> Back   => LIST
 * Closing any screen => CLOSED (no selection is ever reported).
 */
public final class DetailFlow {

    public enum State { LIST, DETAIL, SELECTED, CLOSED }

    private final List<TapEntry> entries;
    private State state = State.LIST;
    private int detailIndex = -1;
    private String selectedId = null;

    public DetailFlow(List<TapEntry> entries) {
        this.entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        if (this.entries.isEmpty()) throw new IllegalArgumentException("entries must not be empty");
    }

    public State state() { return state; }
    public List<TapEntry> entries() { return entries; }
    public TapEntry detailEntry() { return state == State.DETAIL ? entries.get(detailIndex) : null; }
    public String selectedId() { return state == State.SELECTED ? selectedId : null; }

    /** Player tapped button {@code index} on whichever screen is showing. */
    public void tap(int index) {
        switch (state) {
            case LIST -> {
                if (index >= 0 && index < entries.size()) {
                    detailIndex = index;
                    state = State.DETAIL;
                } else {
                    state = State.CLOSED;
                }
            }
            case DETAIL -> {
                // Detail screen buttons: 0 = Select, 1 = Back (order fixed by TapDetailsAPI).
                if (index == 0) {
                    selectedId = entries.get(detailIndex).id();
                    state = State.SELECTED;
                } else if (index == 1) {
                    detailIndex = -1;
                    state = State.LIST;
                } else {
                    state = State.CLOSED;
                }
            }
            case SELECTED, CLOSED -> { /* terminal: ignore */ }
        }
    }

    /** Player closed the form without tapping a button. Never a selection. */
    public void close() {
        if (state == State.LIST || state == State.DETAIL) state = State.CLOSED;
    }
}
