# Deposit note — IrisBody records package (Dec 9, 2026)

At deposit time (attended finish, Iris parent seat, after 5 fleet-worker attempts timed out), two packaged files were corrected to match this package's own BODY-RESULT.md provenance correction:

- `IrisBody-0.1.0.jar`: the packaged copy was e07d7e27... — the QUARANTINED, never-proof-run chase-on-range-gate build. Replaced with 816e1895af310f0ebb9f2ffe1062efbb75905d26a632d54da1eef6751f53cd82, the rebuild of the proven source (class-byte equivalent to the staging-proven build 7b1201ee, 13/13 classes, per the jar provenance guard FO-DROP-1796794524258).
- `source/src/com/excelmc/irisbody/BodyCore.java`: the packaged copy carried the chase code. Replaced with the reverted, proven source the 816e1895 jar was built from.

All other packaged files were verified byte-identical to the live body tree (ControlServer.java, IrisBodyMod.java, Json.java, fabric.mod.json, build.sh). The chase build remains preserved in body/quarantine/ and may only return after its own staging proof.

Deposit approved by Mike, Dec 9, 2026, 1:06 AM CT. Ledger row: NX-FO-DROP-1796794401104-DESK-GITHUB-DEPOSIT.
