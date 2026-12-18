# BUILD RECORD — ExcelProtect 0.1.17 (log-store cleanup, re-based)

Item: P-AUDIT-PROTECT-LOG-STORE-20261130
Built: Nov 30, 2026. Installed: Nov 30, 2026 (see INSTALLED.txt).

## What changed (0.1.16 -> 0.1.17)

Log-store cleanup only, on top of the live 0.1.16 DeathRecord
label-fix lineage. No recording, command, or staff read path changes.

Root cause (code-proven, build record
~/workspace/server-audit-20261130/PROTECT-LOG-STORE-BUILD.md):
Ledger.housekeepFile (0.1.15 lineage) gzipped a past-day file inside
try (FileInputStream in; GZIPOutputStream out) { in.transferTo(out);
in.delete(); } — the plain file was deleted WHILE its input stream
was still open and BEFORE the gzip stream closed, and the delete's
return value was ignored. On POSIX an unlink of an open file
succeeds; on the Windows host the server moved to on Nov 21, 2026 it
fails silently every time — matching the evidence exactly (dual
pairs start 2026-11-21; pre-Nov 21 days are .gz-only). Two secondary
defects in the same code: no verification of the .gz before the
plain copy was dropped, and housekeeping flushed only the Ledger's
own writers, not the Timelines writers.

Fix shape: a cleanup-policy fix inside the existing housekeeping,
not a retention-days cap (retention, 30 days, already existed and
was never the problem — the store held each day TWICE inside the
retention window). New pure-policy class LogStorePolicy (no Bukkit
types): decide(enabled, fileDay, today, gzExists, gzVerified,
contentEqual) -> KEEP_TOGGLE_OFF / KEEP_ACTIVE_DAY /
COMPRESS_THEN_DROP / DROP_PLAIN_VERIFIED_DUPLICATE /
MERGE_THEN_DROP / KEEP_PLAIN_GZ_CORRUPT. IO discipline: gzip to a
temp file, fully close it, verify by complete decompress + CRC
(GZIP trailer checked at EOF) + byte-compare, atomic replace, then
a CHECKED delete of the plain copy. Divergent plain content is
merged into the .gz, never discarded. Covers the root data folder
plus the players/ and audit/ subfolders. Housekeeping now also
flushes the Timelines writers before cleanup.

Config: new key log-store.drop-plain-after-verified-gzip (default
true). Settings.dropPlainAfterGzip() reads it; toggle off =
housekeeping never gzips and never drops a plain copy (retention
unchanged). Boot logs the state:
"[ExcelProtect] log store: ON drop-plain-after-verified-gzip (0.1.17)".

## The re-base (why 0.1.17 is not the first log-store build)

The first log-store build was numbered 0.1.16 off the 0.1.15 tree
(311,004 B / 4c5cf961...) and COLLIDED with the different,
already-installed 0.1.16 DeathRecord label-fix build. It also still
carried Protect's retired /deathrecord registration, so installing
it would have reverted the live label fix. 0.1.17 = the label-fix
tree (the live lineage) PLUS the full log-store delta,
version-stamped 0.1.17. The shipped jar's plugin.yml contains zero
deathrecord command registrations and the jar contains
LogStorePolicy — both halves proven in one jar. Full re-base record:
~/workspace/protect-logstore-rebase-20261130/REBASE-RECORD.md.

## Changed files vs the 0.1.16 label-fix tree

NEW LogStorePolicy.java; Ledger.java (cleanupDualFormat + Timelines
flush; the open-stream delete removed); Settings.java (one getter);
config.yml (log-store section); plugin.yml (0.1.17 + description);
ExcelProtect.java (READY 0.1.17 + log-store boot line);
local-build.sh (pinned 2026-11-30 build identity);
ProtectTest.java (+8 log-store tests, +1 label-fix check carried).

## Tests

144 found / 144 successful / 0 failed (135 base + 1 label-fix check
+ 8 log-store checks): logStorePolicyDecisions (all six actions),
logStorePlainDroppedOnlyAfterVerifiedGz,
logStorePlainOnlyIsCompressedVerifiedThenDropped,
logStoreCurrentDayUntouched, logStoreCorruptGzKeepsPlain
(truncated .gz), logStoreToggleOffMeansNoDeletions,
logStoreDivergentPlainIsMergedNeverLost,
logStoreCleansPlayersAndAuditSubdirs.

Deterministic double-build: PASS (two builds, identical SHA-256).
Base gate: PASS — a pristine copy of the 0.1.16 label-fix tree
rebuilt byte-identical to its shipped jar (305,806 B /
d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a,
136/136 tests in that build). The chosen base IS the live jar.

## Install outcome (Nov 30, 2026)

Installed by wrv-install-failsafe window
wrv-install-failsafe-20261130-0504; boot verified ~05:11 CT
(boot Done 05:11:57 CT, SEVERE 0). First housekeeping at boot:
data folder 810 files / 174,605,679 B -> 612 files / 69,225,510 B
(reclaimed 105,380,169 B); dual-format pairs for pre-install days
199 -> 0; gzip spot checks byte-exact (players-2026-11-29:
38,569 B; snapshots-2026-11-28: 73,781 B). Full run record:
~/workspace/wrv-install-queue/runs/20261130-0504-failsafe/RUN-RECORD.md.
