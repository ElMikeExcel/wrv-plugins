# INSTALL PACKET — ExcelAtlas v1 (async chunk-load fix)

Lint:  5338 B / max line  85 / non-ASCII 20

## PENDING — ExcelAtlas v1 (2026-11-28)
- **Packet:** `~/workspace/excelatlas-async-20261128/INSTALL-PACKET.md`
- **Packet id:** P-EXCELATLAS-V1-ASYNC-20261128
- **Why:** nightly plugin audit 2026-11-28 finding 2 (MEDIUM) — ExcelAtlas
  0.1.0 stalled the main thread twice on Nov 27, 2026 (Paper Watchdog,
  10 s each) sync-loading unloaded chunks during tile renders. Full
  evidence + build detail: `BUILD-RECORD.md` + `RECEIPTS.md` in this
  folder (hashes in `SHA256SUMS`).
- **Live-premise receipts (G1):** same-day pull
  `~/workspace/plugin-audit/pulls/20261128-040919/` (panel-CF, Panel file
  API read-only GETs, PULL-RECEIPT.json present; pull 04:09–04:22 CT
  Nov 28, 2026). (1) Live `plugins/ExcelAtlas-0.1.0.jar` — 38,441 B /
  SHA-256 `200b16e486b53749adf2c317ac398e83d649682d3f259839c32fef67dbfb2c04`
  (census-remote.json in the pull; pulled copy re-hashed locally,
  identical; also identical to the 0.1.0 build of record).
  (2) Live `plugins/ExcelItems-0.1.0.jar` — 20,214 B / SHA-256
  `85dbb9ea001bfe020aa33cb2db37228e3e8b21a4645a91b026c2cef6dc58685d`
  (census-remote.json — matches the build pin exactly).
  (3) Live Paper 26.3-256: pull `logs/latest.log` boot line `[03:19:58]`
  Nov 28, 2026 ("Paper version 26.3-256-main@1eda666 ... API version
  26.3.build.256-stable"); same boot enables ExcelAtlas 0.1.0.
- **Candidate:** `~/workspace/excelatlas-async-20261128/ExcelAtlas-v1.jar`
  — 42,007 B / SHA-256
  `005c786a7b7f6b14cf26afce142639c27a3c7537551e904c0fcce9969a08678f`;
  build `EXC-ATLAS-v1-WRV-20261128-01-atlasasync1`; tests 53/53 PASS
  (44 legacy + 9 new, double-build byte-identical, fingerprint gate
  PASS); rig: VM-local Paper 26.2-123, Done (77.904s), SEVERE 0, ready
  lines verbatim, clean stop (log `rig/vm-rig-boot.log`).
- **Live-jar gate (STOP on mismatch):** live `plugins/ExcelAtlas-0.1.0.jar`
  hash MUST equal `200b16e4…` above and live `plugins/ExcelItems-0.1.0.jar`
  MUST equal `85dbb9ea…` (Atlas hard-depends on ExcelItems). Any mismatch
  is a STOP, re-scope, never a silent install.
- **Staged artifacts:** `~/workspace/excelatlas-async-20261128/`
  (candidate + repro jar, BUILD-RECORD.md, RECEIPTS.md, SHA256SUMS,
  rig log, src/, tests/).
- **Scope:** ONE jar swap — `plugins/ExcelAtlas-0.1.0.jar` out,
  `plugins/ExcelAtlas-v1.jar` in. The change: tile builds become async
  (Paper getChunkAtAsync + chunk snapshots, sampling off the main
  thread; unready tiles defer instead of stalling). NO config change
  (no new keys; the live `plugins/ExcelAtlas/config.yml` stays as-is),
  NO data/world/earned files touched. Player-visible behavior is
  unchanged except the freezes are gone: same tiles, same shading,
  same zooms, same menus and commands.
- **Gates:** marker discipline with re-checks before Shut Down and
  before Start; BACKUP FIRST + cap-at-6 (name prunees; never the Daily
  newest or the two newest manuals); emptiness `list` = 0/10 twice.
  Rollback: restore the backed-up `ExcelAtlas-0.1.0.jar`.
- **Boot verify:** enable lines `ExcelAtlas: registered Atlas item in
  ExcelItems registry as ID 5 (key atlas, handler excelatlas:atlas).`
  and `ExcelAtlas v1 ready — build EXC-ATLAS-v1-WRV-20261128-01-atlasasync1;
  refresh 4 ticks; zooms 128/512/2048 blocks; registry id 5; tile cache
  cap 512.`; guild LOCKED 5 of 5; SEVERE 0 attributable. Marker:
  `~/workspace/excelatlas-async-20261128/INSTALLED.txt` (written at install).
- **Same-pass surfaces (owed at install, per the same-pass rule):**
  What's New BOTH surfaces (website section + in-game ExcelWhatsNew
  changelog, verified from the live file) with one short entry — the
  map no longer freezes the server while it draws new ground. Website
  pair check: the Atlas feature text stays accurate as-is (no behavior
  change to describe); record the check in the close-out. Tips check +
  in-game menus check: no Atlas menu/command changed; record the check.
  Guide leg SUSPENDED (Guide development hibernated, Mike Nov 16, 2026);
  website stays canon.
- **Proof owed after install:** (1) player-held render proof — Marvin
  or Jester holds an Atlas on live, walks toward ground they have not
  loaded before, and confirms the terrain draws in with NO server
  freeze; discharged only by the tester's own report/screenshot.
  (2) the next nightly plugin audit shows no new Paper Watchdog dump
  naming ExcelAtlas/TerrainSampler.

## Verification by script output
- Candidate hash: `sha256sum ~/workspace/excelatlas-async-20261128/ExcelAtlas-v1.jar`
  — expect `005c786a7b7f6b14cf26afce142639c27a3c7537551e904c0fcce9969a08678f`.
- Double-build: `cmp ExcelAtlas-v1.jar ExcelAtlas-v1-repro.jar` in the
  build folder — expect byte-identical.
- Tests: `bash local-build.sh` in the build folder — expect
  `53 tests successful / 0 tests failed` + `fingerprint gate: PASS`.
- Rig boot: `grep -c SEVERE rig/vm-rig-boot.log` — expect `0`;
  `grep "ExcelAtlas v1 ready" rig/vm-rig-boot.log` — expect the ready line.
- No-sync-load gate: `grep -rn "getHighestBlockYAt\|getBlockAt"
  src/com/winkreyes/excelatlas/TerrainSampler.java` — expect matches ONLY
  inside the history comment (no live-world call sites remain; sampling
  reads ChunkView/ChunkSnapshot only).
