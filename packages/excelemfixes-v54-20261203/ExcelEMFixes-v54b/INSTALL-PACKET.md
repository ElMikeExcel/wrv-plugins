# INSTALL PACKET - ExcelEMFixes v54 REVISED (v54b: M-29 band 100-150)
Lint: 8258 B / max line 75 / non-ASCII 0
Item: ExcelExpansions folds into ExcelEMFixes as the expansions
module, with the fixed-band auto-release extension (M-24/M-27/M-29)
inside the module build (Mike ruling Dec 3, 2026, 5:39 PM CT;
extension ruling 5:34 PM CT). This packet SUPERSEDES the standalone
ExcelExpansions 0.1.5 packet (packet-015 in
excelexpansions-fixedband-20261203) - do NOT file or install that
packet; the standalone work is banked as evidence in that folder's
RECORD.md.
Lane: WRV worker, Board Supervisor run 1481,
claim drop-1796341175178.json.
REVISION (v54b) SUPERSEDES packet-v54: M-29 Binder of Worlds now
asserts band 100-150 in the module releases data (Mike ruling
Dec 3, 2026, 6:07 PM CT, adopting the binder-of-worlds
investigation). packet-v54 evaluated M-29 on a contentLevel-50
floor via Watcher.EXISTING_BAND_FLOORS {M-29: 50}; that is
superseded - the asserted floor is 100, band_max 150 never
bounds DUE, storyline order holds the finale last. File THIS
packet instead of packet-v54; everything else in v54 stands.

## Live-premise receipts (G1, fresh pulls, bridge router chisel,
## no fallback used)
- Live jar plugins/ExcelEMFixes-v53.jar - receipt:
  live-pull/ExcelEMFixes-v53-live.jar, 969,133 B, SHA-256
  804ffa561f020944c0199a42229d1b7e4e9cf91cb990863a396b783ae298528d,
  pulled 2026-12-04T00:15Z.
- Live config plugins/ExcelEMFixes/config.yml - receipt:
  live-pull/emfixes-config.yml, 134,710 B, SHA-256
  63f6bd9da3ba169a07d1b88fd4daae31272729723fb4eba82829190c7ea0698b.
  Spot check: the live config has NO modules.expansions section
  (grep count 0), so at first enable the module imports the legacy
  ExcelExpansions config wholesale (see Migration).
- Live jar plugins/ExcelExpansions-0.1.4.jar = 69,733 B /
  0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca
  and live ExcelExpansions config/state/store receipts: see
  excelexpansions-fixedband-20261203/RECEIPTS.md (fresh pull
  Dec 3, 2026 23:39 UTC, same evening).

## Candidate
- packet-v54b/ExcelEMFixes-v54.jar - 1,039,718 B, SHA-256
  bf6eaf18af6dfbd30539890e1092970efc8d045a676e1f56a35a9394c9b3af7b;
  deterministic (rebuild byte-identical, verified this lane).
- packet-v54b/config-addition-expansions-section.yml - 6,971 B,
  SHA-256 8edacee0574fe603f2cc43a03f294c223adce807eeccde9598d80d8aba0c33eb:
  the modules.expansions section to append to the live EMFixes
  config in the window (values = the standalone's live gates).
- Tests: expansions suites 181/181 PASS in module form (WatcherTest
  60, ReleaseTest 41, MirrorProof 7, LadderTest 23, AutoReleaseTest
  15, FixedBandAutoReleaseTest 28 incl. the two NEW M-29 watcher
  tests - DUE at HLK 100/100 actives, NOT_DUE at HLK 100/99 -
  MigrationTest 7). Pack suites: 2863/2863 PASS on the v54b re-run
  (first v54b run 2862/2863, only the pre-existing flaky
  "Jester-shaped: armor named first on the tie", which also fails
  in v53 baseline runs; unrelated to this module).
- Mirror proof (MIRROR venue, closes the test): see
  BAND-REVISION-RECORD.md - v54b Boot B3 AUTO-RELEASE M-29 at
  HLK 100/100 with the asserted-band reason line, binder flip,
  SEVERE 0, restore byte-identical (EM DB back at 25/25).

## Live-jar gates (STOP on mismatch)
- plugins/ExcelEMFixes-v53.jar = 969,133 B /
  804ffa561f020944c0199a42229d1b7e4e9cf91cb990863a396b783ae298528d
- plugins/ExcelExpansions-0.1.4.jar = 69,733 B /
  0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca

## Scope - what changes in the window (ONE window, in this order)
1. BACKUP FIRST (jar, both configs, both data folders) + cap-at-6.
2. Append the modules.expansions section (packet file above) to
   plugins/ExcelEMFixes/config.yml. No other config value changes.
3. Swap plugins/ExcelEMFixes-v53.jar -> ExcelEMFixes-v54.jar.
4. REMOVE plugins/ExcelExpansions-0.1.4.jar from plugins/ (move it
   into the window backup, not a delete). The standalone data
   folder plugins/ExcelExpansions/ STAYS in place untouched - it is
   the module's migration source and the rollback net.
5. Start the server. NEVER both running: steps 3+4 land in the same
   shutdown, so no boot ever sees both jars.
What the module does on first enable (all logged):
- Migrates release-state.txt and level-store.txt from
  plugins/ExcelExpansions/ into plugins/ExcelEMFixes/expansions/
  byte-identical (log line names size + SHA-256 per file) - only
  when the module copies are absent, so a restart never re-migrates
  or overwrites module state.
- Settings: if the live EMFixes config file carries a readable
  modules.expansions gate section it uses it; otherwise it imports
  the legacy plugins/ExcelExpansions/config.yml wholesale. Either
  way the gates are identical: dynamic floor 25, ladder M-03=35 ..
  M-28=120, active floor 2, exclusions Mike + Rylie, persons map,
  release.auto-release true. (Settings are file-parsed by design:
  Bukkit jar-default sections report keys while leaf values read
  null - that defect was caught and fixed in this build's mirror
  proof, boots 1-2 vs boot 3.)
- Registers /excelexpansions (alias /expansions) dynamically - the
  same command, token tap flow, join delivery and rundown as the
  standalone. Seasonal + retirement proposals keep the tap path;
  ladder packs and fixed-band M-24/M-27/M-29 auto-release on DUE.
What does NOT change: every other EMFixes module (v53 behavior,
2863 pack tests); EliteMobs files; player data; the standalone's
data folder (read-only source at install; the module writes only
its own folder from first enable on).

## Gates
Marker discipline with re-checks before Shut Down and before
Start; BACKUP FIRST + cap-at-6 (name prunees; never the Daily
newest or the two newest manuals); emptiness list = 0/10 twice.

## Boot verify (script-named lines)
- Log contains "EXPANSIONS MIGRATION: copied legacy
  release-state.txt (2517 B, sha256 20fdf15a...)" and the matching
  level-store line (live sizes/hashes from the receipts above;
  mirror proof produced this shape with fixture bytes).
- Log contains "ExcelExpansions module (ExcelEMFixes v54;
  standalone 0.1.5 fold): 57 manifest rows loaded ... dynamic
  floor: 25; per-pack dynamic floors: M-03=35 ... M-28=120".
- Log contains "module enabled: Expansions (ExcelExpansions fold)
  (expansions)" and the v54 ready line lists expansions among the
  modules.
- RCON "excelexpansions status" answers with the module header and
  "9 released" (8 migrated + M-01 baseline), 0 proposed, 0 due.
- No ExcelExpansions standalone enable line in the log (its jar is
  gone); guild LOCKED count unchanged; SEVERE 0 attributable.
Marker on install:
~/workspace/excelexpansions-fold-v54-20261203/INSTALLED.txt

## Retire-standalone close-out (after post-install verify passes)
- Archive plugins/ExcelExpansions/ (data folder) + the removed
  0.1.4 jar into the records package; only then may the folder be
  removed from plugins/. Until that close-out, the folder staying
  in place is harmless: no jar loads it.
- Rollback (any time before close-out): restore the window backup
  (v53 jar back, 0.1.4 jar back, configs back) and restart; the
  standalone resumes from its own untouched data folder. Module
  state written since the window stays in
  plugins/ExcelEMFixes/expansions/ for reconciliation - name any
  auto-release that fired in between before rolling back.

## Same-pass surfaces
- What's New (both surfaces) + Guide: drafts staged in the
  standalone lane's surfaces folder apply with module wording
  swapped (see RECORD.md surfaces section); owed at install.
- Expansion Roadmap Space update: staged in
  excelexpansions-fixedband-20261203/surfaces/ (publication owned
  by lane drop-1796340874169).
- Beacon-sync: no pack flips state in this window; per-release
  beacon verification rides the automatic follow-on when a live
  AUTO-RELEASE line fires.
- Menus/tips: /excelexpansions command name unchanged; checked,
  no change owed.

## Proof owed after install
Post-install verification leg (LIVE exception 1, data-side):
migration log lines vs live receipts, status header, first
proposer tick, release-state stability in the MODULE folder, and
confirmation the standalone jar is absent from plugins/.
