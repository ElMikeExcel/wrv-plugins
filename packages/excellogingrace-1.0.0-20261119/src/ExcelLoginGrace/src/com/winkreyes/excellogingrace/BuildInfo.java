package com.winkreyes.excellogingrace;

/** Build identity. Fingerprint suffix is the first 6 hex chars of the
 * SHA-256 of SPEC.md in this tree (deterministic, derived, not random). */
public final class BuildInfo {
    public static final String VERSION = "1.0.0";
    public static final String FINGERPRINT = "EXC-GRACE-1.0.0-WRV-20261119-01-b47174";

    private BuildInfo() {
    }
}
