/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.core;

/**
 * Build identity (Fingerprint Standard, Layer B): the per-build
 * ID minted for this artifact, carried in three homes - this
 * constant (assembled from fragments at class-init, so a
 * one-string edit does not cleanly remove it), the jar-root
 * excel-build.txt resource, and the boot log line that prints
 * it as ordinary build metadata (the support surface: "tell me
 * your build line"). Passive only: the ID is read for display,
 * never transmitted, never gates anything.
 *
 * Build ID: EXC-BOSSTRIAL-v14-WRV-20261208-01-bv14
 * (SKU BOSSTRIAL, version v14, channel WRV - the family's own
 * server build, never distributed - minted Dec 8, 2026, seq 01.
 * The tag is FRESH for v14: neither v13's rg13, 0.5.10's rn510, 0.5.9's e8be92, 0.5.8's 2c5e05, 0.5.7.1's
 * 471aa6, 0.5.7's bb18, 0.5.6's 3c9e56, 0.5.5's 887e6f,
 * 0.5.4's 5371d5, 0.5.3's 35bd2b, 0.5.2's 13447a nor 0.5.1's
 * a3aa16 is ever reused, so no two jars can fuse under one
 * ID. This build carries the stamp in all three homes from
 * the start - the 0.5.7 lesson, whose shipped jar carried
 * the stale 0.5.6 stamp and needed the 0.5.7.1 correction.)
 */
public final class BuildInfo {

    private static final String PART_A = "EXC-BOSSTRIAL-";
    private static final String PART_B = "v14-WRV-";
    private static final String PART_C = "20261208-01-bv14";

    /** The full build ID for this artifact. */
    public static final String BUILD_ID = PART_A + PART_B + PART_C;

    /** The plugin version this build was minted for. */
    public static final String VERSION = "v14";

    private BuildInfo() {
    }
}
