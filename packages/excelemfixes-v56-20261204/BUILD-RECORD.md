# RECORD — Plugin dependency-declaration remaining legs (build/prep)

- Lane: WRV worker, Board Supervisor run 1512
- Claim handle: drop-1796369522284.json, claimer board-supervisor, run 1512 — leg (3) only
- Venue for tests: MIRROR declared; no server test was run — all three legs are
  declarative plugin.yml changes verified by full builds + unit suites + jar
  readback (the run-1482 seams/sweep lanes' precedent). Mirror-boot proof is
  owed before install and is filed as a D228 follow-on (below), naming the
  last-used snapshot snapshot-12062026.1136.
- Landed work NOT redone (verified in MANIFEST tombstones): MagicGate 0.3.7,
  Attunement 0.1.9, Details 0.2.3, AutoSort 0.2.4, BossTrial 0.5.11.

## G1 live-premise verification (fresh, this lane)

Bridge router, Dec 4, 2026, 07:41 UTC, chisel, no fallback (probe: 5/5
transports up). Full receipts: `RECEIPTS.md` in this folder.

| Plugin | Live jar (pulled) | Size | SHA-256 | plugin.yml softdepend (live) |
|---|---|---|---|---|
| ExcelEMFixes | ExcelEMFixes-v55.jar | 1,039,824 B | fcc0b9ca2c1feca48a50f5bf9414c01fa82073cb53387422d616ceb991f19b29 | EliteMobs, Geyser-Spigot, floodgate, Jobs, ExcelItems, Vault, mcMMO — siblings NOT declared |
| ExcelBossTrial | ExcelBossTrial-0.5.11.jar | 511,925 B | 44da4b9cd122c90429b9810c9391fd66e875838b0e5dcfbce327440bda403f96 | ExcelGuildGate, Magic, GriefPrevention, EliteMobs, ExcelProtect, ExcelTrainingWheels, FreeMinecraftModels — floodgate/mcMMO/Vault NOT declared |
| ExcelProtect | ExcelProtect-0.1.17.jar | 310,803 B | d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65 | GriefPrevention, Vault, mcMMO, Magic, EliteMobs, WorldEdit, ExcelSummons — Jobs NOT declared |

All three live jars byte-identical to their candidates of record (v55 packet,
0.5.11 packet jar, protect-0.1.17 build jar). All three premises hold: none of
the three declaration legs has landed.

## Leg (a) — ExcelProtect Jobs reference (fix #10) — BUILT as v18

- Source verified: `protect-logstore-build-20261130/protect-0.1.17` tree
  (byte-identical to live). The Jobs seam is in
  `src/com/winkreyes/excelprotect/Adapters.java:139-155` — `hookJobs` hooks
  `com.gamingmesh.jobs.api.JobsPaymentEvent` reflectively via
  `getPlugin("Jobs")`, fail-soft, feeding the economy stream. It is an economy
  payment feed, not telemetry-only. **Disposition: DECLARE, not drop.**
- Change (build tree `protect-v18/build-tree/`): plugin.yml version
  '0.1.17' → 'v18' and softdepend += Jobs; READY/status version strings in
  ExcelProtect.java; one ProtectTest version pin. Nothing else.
- Version naming: v18 per D247 fleet-wide (count on from 0.1.17's last moving
  number 17). No separate Protect conversion record existed — flagged for the
  Supervisor; the P4 version check requires a plain v-number for Excel*.
- Candidate: `candidates/ExcelProtect-v18.jar` — 310,801 B, SHA-256
  cde5b4e28f496116f07caf6f2cc79c05695f5d9f09e3f99a7441adabd7899bb1;
  double-build byte-identical; fingerprint gate PASS
  (EXC-PROTECT-v18-WRV-20261204-01-dep18).
- Tests: JUnit ProtectTest **144/144 successful, 0 failed** (build.log,
  build2.log). Jar readback: version 'v18', softdepend ends `…, ExcelSummons, Jobs]`.

## Leg (b) — ExcelEMFixes sibling-seam declarations (fix #8) — BUILT as v56

- Run-1482 staging found: `plugin-dependency-fixes-20261203/emfixes-seams/`
  (RECORD.md + staged/plugin.yml 17,018 B / cbd2aad5…). Its base was the v54b
  source; live is now v55, whose plugin.yml was re-verified this lane to still
  lack the three names, and whose seams are unchanged (v55 was a data-only
  M-33 update built from the v54 tree).
- Change (build tree `emfixes-v56/build/`, copied from the v55 tree
  `m33-next-data-update-20261203/build-emfixes-v55`): plugin.yml version
  v55 → v56 and the staged one-line softdepend change
  (+ ExcelBossTrial, ExcelDowned, ExcelSummons); VERSION constant and the two
  version-pinning tests bumped. No Java behaviour change.
- Candidate: `candidates/ExcelEMFixes-v56.jar` — 1,039,835 B, SHA-256
  c36f73878b405ddbe6e330eb5ee9ca2a5fad9d5424dde2af5102fe8baa660807;
  double-build byte-identical. Jar readback: version v56, 10-entry softdepend.
- Tests: pack suites **2863/2863 PASS** (emfixes-v56/run-tests.log — the
  documented flaky Jester-shaped test passed this run); expansions suites
  **181/181 PASS** (run-tests-expansions.log).

## Leg (c) — ExcelBossTrial minor declaration sweep (fix #9) — BUILT as v12

- Run-1482 staging found: `plugin-dependency-fixes-20261203/bosstrial-sweep/
  staged-src-tree/` (2-file diff vs 0.5.11: plugin.yml softdepend +=
  floodgate, mcMMO, Vault + 3 PluginYmlParseTest pins; sweep-verified
  107/107, PluginYmlParseTest 71/71).
- Change (build tree `bosstrial-v12/build-tree/` = the staged sweep tree plus
  only the version stamp): plugin.yml version 0.5.11 → v12 + one v12
  description sentence; BuildInfo + excel-build.txt fresh build ID
  EXC-BOSSTRIAL-v12-WRV-20261204-01-dep12; PluginYmlParseTest version pin.
  Version v12 per the D247 conversions record (0.5.11 → next v12).
- Candidate: `candidates/ExcelBossTrial-v12.jar` — 511,984 B, SHA-256
  0d4d6ff73d99f97476d4c60a6ffa00af9c2ab05aa362b828325f10e4ca4d605a.
  Jar readback: version v12, softdepend ends `…, FreeMinecraftModels,
  floodgate, mcMMO, Vault]`.
- Tests: compile clean (110 src / 107 test files); house suite **107/107
  harnesses PASS** (bosstrial-v12/test-run.log; ExcelMarkerReview initially
  hit the sweep lane's documented missing-classpath-jar issue and passes
  49/49 with adventure-text-logger-slf4j added); PluginYmlParseTest **71/71**;
  BuildInfoStampTest **8/8**.

## Packets drafted (PACKET-TEMPLATE shape, in `packets/`)

| Packet | Lint (pre-stamp) | Version-scheme |
|---|---|---|
| INSTALL-PACKET-EMFIXES-v56.md | 2536 B / max line 178 / non-ASCII 6 | PASS (packet_version_check.py) |
| INSTALL-PACKET-BOSSTRIAL-v12.md | 2779 B / max line 178 / non-ASCII 6 | PASS |
| INSTALL-PACKET-PROTECT-v18.md | 2653 B / max line 176 / non-ASCII 6 | PASS |

Each packet carries its G1 receipt reference, candidate hash, STOP-on-mismatch
live-jar gate, scope, and the owed mirror-boot proof. NOT filed by this lane.

## Exact MANIFEST stub texts for the Supervisor to file

### Stub 1 — ExcelEMFixes v56
```
## PENDING — ExcelEMFixes v56 (sibling-seam declarations, dependency fix #8) — Dec 4, 2026
- **Packet:** ~/workspace/dependency-legs-20261204/packets/INSTALL-PACKET-EMFIXES-v56.md
- **Candidate:** ~/workspace/dependency-legs-20261204/candidates/ExcelEMFixes-v56.jar — 1,039,835 B / SHA-256 c36f73878b405ddbe6e330eb5ee9ca2a5fad9d5424dde2af5102fe8baa660807; tests pack 2863/2863 + expansions 181/181; double-build byte-identical
- **Live-jar gate (STOP on mismatch):** plugins/ExcelEMFixes-v55.jar = 1,039,824 B / fcc0b9ca2c1feca48a50f5bf9414c01fa82073cb53387422d616ceb991f19b29 (G1 pull Dec 4, 2026 07:41 UTC, bridge)
- **Scope:** declaration-only — plugin.yml softdepend gains ExcelBossTrial, ExcelDowned, ExcelSummons; no behaviour/config/data change.
- **Marker:** ~/workspace/dependency-legs-20261204/packets/INSTALLED-EMFIXES-v56.txt
- **Proof owed:** mirror-boot proof before install (follow-on filed); post-install verification (LIVE exception 1) after install.
```

### Stub 2 — ExcelBossTrial v12
```
## PENDING — ExcelBossTrial v12 (minor declaration sweep, dependency fix #9) — Dec 4, 2026
- **Packet:** ~/workspace/dependency-legs-20261204/packets/INSTALL-PACKET-BOSSTRIAL-v12.md
- **Candidate:** ~/workspace/dependency-legs-20261204/candidates/ExcelBossTrial-v12.jar — 511,984 B / SHA-256 0d4d6ff73d99f97476d4c60a6ffa00af9c2ab05aa362b828325f10e4ca4d605a; tests 107/107 harnesses, PluginYmlParseTest 71/71
- **Live-jar gate (STOP on mismatch):** plugins/ExcelBossTrial-0.5.11.jar = 511,925 B / 44da4b9cd122c90429b9810c9391fd66e875838b0e5dcfbce327440bda403f96 (G1 pull Dec 4, 2026 07:41 UTC, bridge)
- **Scope:** declaration-only — plugin.yml softdepend gains floodgate, mcMMO, Vault; no behaviour/config/data change.
- **Marker:** ~/workspace/dependency-legs-20261204/packets/INSTALLED-BOSSTRIAL-v12.txt
- **Proof owed:** mirror-boot proof before install (follow-on filed); post-install verification (LIVE exception 1) after install.
```

### Stub 3 — ExcelProtect v18
```
## PENDING — ExcelProtect v18 (Jobs declaration, dependency fix #10) — Dec 4, 2026
- **Packet:** ~/workspace/dependency-legs-20261204/packets/INSTALL-PACKET-PROTECT-v18.md
- **Candidate:** ~/workspace/dependency-legs-20261204/candidates/ExcelProtect-v18.jar — 310,801 B / SHA-256 cde5b4e28f496116f07caf6f2cc79c05695f5d9f09e3f99a7441adabd7899bb1; tests 144/144; double-build byte-identical
- **Live-jar gate (STOP on mismatch):** plugins/ExcelProtect-0.1.17.jar = 310,803 B / d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65 (G1 pull Dec 4, 2026 07:41 UTC, bridge)
- **Scope:** declaration-only — plugin.yml softdepend gains Jobs (the fail-soft JobsPaymentEvent economy feed in Adapters.hookJobs, already live); no behaviour/config/data change.
- **Marker:** ~/workspace/dependency-legs-20261204/packets/INSTALLED-PROTECT-v18.txt
- **Proof owed:** mirror-boot proof before install (follow-on filed); post-install verification (LIVE exception 1) after install.
```

## GitHub
No push made and none needed for build/prep. Records pushes for the three
source changes are follow-on work (drop filed); the working route when that
lane runs is Homebase native git via the bridge — this lane staged everything
locally with exact packet/stub texts, no connector used.

## Follow-ons filed (D228)
- drop-1796370492681.json — Supervisor files the three MANIFEST stubs above.
- drop-1796370492682.json — Mirror-boot proof (MIRROR) for the three
  candidates; gates the installs.
- drop-1796370492683.json — Post-install records push + same-pass surfaces
  close-out for the three builds.

## Constraints honored
No installs, no MANIFEST edits, no purchases, no sends. All original source
trees untouched (builds ran in copies under this folder; live jars re-pulled
read-only).
