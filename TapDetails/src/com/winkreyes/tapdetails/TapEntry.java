package com.winkreyes.tapdetails;

import java.util.Objects;

/** One entry a caller offers in a TapDetails list.
 *  id: opaque string returned to the caller on Select.
 *  label: short text on the list button.
 *  detail: full text shown on the detail screen (may contain newlines). */
public record TapEntry(String id, String label, String detail) {
    public TapEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(label, "label");
        detail = detail == null ? "" : detail;
    }
}
