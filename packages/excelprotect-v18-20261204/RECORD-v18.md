# RECORD - ExcelProtect v18 (Jobs declaration, dependency fix #10)
Installed Dec 4, 2026, failsafe run 20261204-0222.
Candidate: ExcelProtect-v18.jar 310,801 B / SHA-256 cde5b4e28f496116f07caf6f2cc79c05695f5d9f09e3f99a7441adabd7899bb1
Change: plugin.yml version 0.1.17 -> v18, softdepend += Jobs (fail-soft JobsPaymentEvent economy feed in Adapters.hookJobs, already live); READY/status strings; one test pin. No behaviour/config/data change.
Tests: JUnit ProtectTest 144/144 PASS. Mirror-boot PASS (MIRROR-BOOT-RECORD.md, snapshot-12042026.0032; boot line 'economy: Jobs payment feed hooked').
Surfaces: declaration-only, closed no-player-visible-change per packet terms (MANIFEST-ARCHIVE chained-window record).
Full build record: BUILD-RECORD.md. Receipts: RECEIPTS.md.
