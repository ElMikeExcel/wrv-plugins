# INSTALL PACKET (STAGED - NOT FILED) - ExcelProtect 0.1.17 Log Store (re-based)
- Item: P-AUDIT-PROTECT-LOG-STORE-20261130
- Status: staged by the re-base lane Nov 30, 2026. Filing owner: board
  supervisor. Desk build only: no MANIFEST edit, no install, no panel.
- Lint: 7489 bytes / max line 89 / non-ASCII 0
- SUPERSEDES: the staged ExcelProtect 0.1.16 log-store packet at
  ~/workspace/server-audit-20261130/protect-logstore-0.1.16/ - that
  candidate (311004 B / 4c5cf961...) was numbered 0.1.16 from the
  0.1.15 tree and COLLIDES with the different, already-installed
  0.1.16 below. Do not file or install the 0.1.16 log-store packet.
  The old staged folder is left untouched; this packet supersedes it.

## Candidate
- Jar: ~/workspace/protect-logstore-build-20261130/protect-0.1.17/ExcelProtect-0.1.17.jar
- Size: 310803 B
- SHA-256: d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65
- Fingerprint in jar: EXC-PROTECT-0.1.17-WRV-20261130-01-a17117 (gate PASS)
- Build: deterministic double-build, both builds the hash above.
- Tests: 144 found / 144 successful / 0 failed
  (135 base + 1 label-fix check + 8 log-store checks).
- Source tree: ~/workspace/protect-logstore-build-20261130/protect-0.1.17/
- README: this folder's README.md (3700 B /
  72b3872893ae717c63d6c61af74c1864fcc492a139ead1243ae86d776575962b)

## Lineage verdict (the reason for the re-base)
- Live is ExcelProtect 0.1.16 "DeathRecord label fix" (retired
  Protect's legacy /deathrecord registration), installed Nov 29, 2026
  (MANIFEST-ARCHIVE.md record, wrv-install-failsafe-20261129-2309).
- The first log-store build sat on the 0.1.15 tree and still carried
  the /deathrecord registration: installing it would have reverted
  the live label fix. Verified by diff: label delta vs 0.1.15 =
  plugin.yml, ExcelProtect.java, ProtectTest.java, local-build.sh,
  README; log-store delta vs 0.1.15 = config.yml, Ledger.java,
  Settings.java, NEW LogStorePolicy.java, ExcelProtect.java (boot
  line only), ProtectTest.java, plugin.yml, local-build.sh. The two
  deltas overlap only in version-stamped files and merge cleanly.
- 0.1.17 = the label-fix tree (the live lineage) PLUS the full
  log-store delta, version-stamped 0.1.17. The shipped jar's
  plugin.yml contains zero deathrecord command registrations and
  the jar contains LogStorePolicy - both halves proven in one jar.
- Base gate: PASS - a pristine copy of the 0.1.16 label-fix tree
  rebuilt byte-identical to its shipped jar (305806 B /
  d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a,
  136/136 tests in that build). The chosen base IS the live jar.

## G1 live-premise receipts (pulled this lane, Nov 30, 2026)
Route: bridge router, session-less (PC quiet mode inactive; no
session work used). Pulled 2026-11-30 04:46 CST (10:46 UTC); local
copies in ~/workspace/protect-logstore-rebase-20261130/live-pull/.
1. Live jar: D:/muse-servers/wrv/plugins/ExcelProtect-0.1.16.jar
   - size 305806 B; SHA-256
     d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a
   - PC LastWriteTime 2026-11-29 23:21:08 CT.
   - EQUALS the installed 0.1.16 DeathRecord jar of record
     (MANIFEST-ARCHIVE.md + protect-deathrecord-label-fix-20261129/
     INSTALLED.txt, same size + full hash). Lineage confirmed live.
2. Live config: D:/muse-servers/wrv/plugins/ExcelProtect/config.yml
   - size 16002 B; SHA-256
     c17204010170fe09d67bfeea348e89f50da071e3526bc834ee1897af69c98a9b
   - PC LastWriteTime 2026-11-16 23:10:12 CT.
   - NOTE: the live config is NOT the 0.1.15/0.1.16 source config
     (16393 B): it predates the detail.snapshot-payloads comment
     block (the code default is true, so behaviour matches) and has
     no log-store section. NEVER blind-replace the live config;
     merge only the log-store section (see Change shape).
3. Still owed at filing: a fresh same-day re-pull of both files
   (hashes must still equal the receipts above or STOP), the live
   data-folder census (file count + total bytes + dual-pair count)
   as the before-measure, and WINDOW-IN-PROGRESS.txt + failsafe
   state at filing.

## Change shape
- Jar swap PLUS one config addition: merge ONLY the log-store
  section (log-store.drop-plain-after-verified-gzip: true) from the
  candidate config.yml into the live config. Every other live value
  wins. If the merge cannot be proven, STOP rather than replace.
- No data migration. The first housekeeping after boot cleans the
  existing dual-format store in place (verified-gzip policy; see
  the build record PROTECT-LOG-STORE-BUILD.md for the root cause:
  the 0.1.15 housekeeping deleted the plain file while its input
  stream was still open, which silently fails on the Windows host).
  Expected reclaim ~105 MB on the Nov 30 store shape; measure
  before/after at install and record both.

## Gate hashes
- Outgoing live jar must equal d59057e3... (receipt 1) at swap.
- Live config must equal c1720401... (receipt 2) before the merge.
- Candidate jar re-verified fresh at the install provenance gate
  (must equal d217c84b... above).

## Install verification lines (script output, per template)
- Boot log: "Enabling ExcelProtect v0.1.17" x1; "[ExcelProtect] log
  store: ON drop-plain-after-verified-gzip (0.1.17)" x1; "READY
  version=0.1.17" x1; SEVERE 0.
- Console: "excelprotect status" answers version=0.1.17.
- Label-fix regression trio (the 0.1.16 self-test, must stay PASS):
  "deathrecord restore <name>" answered by ExcelDeathRecord, NOT
  Protect's old summary; "excelprotect deaths <name>" still answers.
- After the boot housekeeping: re-census the data folder - dual-pair
  count for days before the install day = 0 (any remainder named,
  with the reason: a corrupt .gz keeps its plain copy BY DESIGN);
  total bytes before vs after recorded; today's .jsonl files
  present and growing.
- Spot check: decompress one cleaned day file and line-count it
  against the pre-install census expectation for that file.
- Self-test after install (standing rule): Iris runs the
  post-install self-test in game - Protect records a session's
  events; /excelprotect status + one export read back clean;
  screenshots for Mike. EM-facing checks inside an EliteMobs world.

## Surfaces owed at install (same pass)
- What's New: website section AND in-game ExcelWhatsNew
  changelog.yml (verify the in-game file from the live pull, never
  assumed). NOTE: a version-free TEXT entry for this cleanup is
  already filed PENDING in the MANIFEST (2026-11-30-excelprotect-
  logstore); it survives this re-base unchanged and places only
  at/after this install lands.
- Guide: knowledge + intents check (expected: no player-facing
  behaviour change; record the check result either way).
- Rotation tips: checked (expected no change).
- Menus (ExcelMenu + ExcelBedrockMenu): checked (expected no change).
- Records: wrv-plugins OPEN DRAFT PR + Drive jar/source deposit +
  website plugin-table row bump 0.1.16 -> 0.1.17 (G2 duplicate
  check first; publication claim line in the close-out record).
- README (this packet's folder) ships with the records package.

## Rollback
- Restore the pre-install backup jar (live 0.1.16, d59057e3...) and
  the pre-install config; restart. The cleanup is one-way for plain
  copies already dropped, but every dropped plain copy was first
  proven byte-identical to (or merged into) its verified .gz, so
  no record is lost by rolling back the jar. Rolling back keeps
  the /deathrecord label fix (it is in 0.1.16 too).
