# RECORD - ExcelEMFixes v54: ExcelExpansions fold-in module +
# fixed-band auto-release (M-24/M-27/M-29)
Item: ExcelExpansions folds into ExcelEMFixes as a module (Mike
ruling Dec 3, 2026, 5:39 PM CT, D245/D246 fold-in law); the
fixed-band extension (ruling 5:34 PM CT) lands inside the module
build. The standalone plugin retires in the install window.
Lane: WRV worker, Board Supervisor run 1480, claim
drop-1796340914128.json (redirected mid-lane by the parent seat).
Venue: MIRROR (closes the test; no live re-run).

## Verdict: BUILT + PROVEN ON MIRROR + PACKET READY
## (Supervisor files the packet; this lane does not install)
## The standalone 0.1.5 packet from the pre-redirect leg is NOT
## to be filed - see "Banked standalone work" below.

## Module structure inside ExcelEMFixes (v54, from the v53 tree)
- New package excelemfixes.expansions with two layers:
  - excelemfixes.expansions.core - the standalone's core, ported
    class-for-class (package rename only): Watcher, Proposer,
    ReleaseService, Releaser, ReleaseState, LevelStore,
    ManifestLoader, ManifestRow, EmDbReader, CombatLevelSource,
    StoreCombatLevelSource, TbdCombatLevelSource. The fixed-band
    extension is inside ReleaseService/Watcher exactly as built in
    the standalone leg (autoReleasable scope {M-24, M-27, M-29};
    Watcher.EXISTING_BAND_FLOORS {M-29: 50}).
  - excelemfixes.expansions.ExpansionsModule - the FixModule host
    (id "expansions"), adapted from the standalone plugin class:
    same proposer tick cadence (1 min after enable, then
    watcher.cadence-hours), same level-store refresh, same join
    card delivery, same tap/rundown/list/store commands.
    Registered in ModuleRegistry.all() with one line, per the
    pack's module contract; commands register dynamically via
    ModuleContext (/excelexpansions, alias /expansions), so
    disabling the module removes the command completely.
- Manifest: the 57-row releases.yml ships in the jar as
  expansions-releases.yml (no name collision with pack resources).
- Config: modules.expansions section added to the pack config.yml
  carrying the standalone's live settings verbatim (watcher,
  persons, in-band-source, level-store, seasonal, proposal,
  release blocks). plugin.yml: version v54 + a description
  paragraph for the module; ExcelEMFixes.VERSION = v54. The two
  pack tests that pin the version string were bumped v53 -> v54
  (the pack's standing per-version practice).
- Data: the module's state lives in plugins/ExcelEMFixes/
  expansions/ (release-state.txt, level-store.txt). Nothing else
  in the pack's data folder is touched.

## Migration of release state + gates - identical semantics
- State: on first enable, if the module's release-state.txt /
  level-store.txt are absent and the legacy files exist in
  plugins/ExcelExpansions/, the module copies them BYTE-IDENTICAL
  and logs each copy with size + SHA-256 ("EXPANSIONS MIGRATION:
  copied legacy ..."). A restart never re-migrates (module copies
  win once present). Unit proof: MigrationTest loads the actual
  Dec 3 live-pull legacy bytes through the module core - 8/8
  released rows read back RELEASED, unreleased rows (incl.
  M-24/M-27/M-29) stay unreleased, save/load round-trip is
  field-identical, level store 12/12 players.
- Gates: settings resolve from parsed FILES only, in this order:
  (1) the live EMFixes config file's modules.expansions section,
  if it yields gate values; (2) the legacy plugins/ExcelExpansions/
  config.yml imported wholesale; (3) empty defaults with a warning.
  Live premise (fresh pull Dec 4, 2026 00:15 UTC): the live
  EMFixes config has NO expansions section (grep 0), so at install
  the module takes path (2) on first enable - the exact live
  gates: dynamic floor 25, ladder M-03=35 .. M-28=120, active
  floor 2, Mike + Rylie excluded, persons map, auto-release true.
  The packet also stages the section addition for the live config
  so later enables take path (1) with the same values.
- DEFECT FOUND AND FIXED IN THIS BUILD (mirror boots 1-2): the
  first resolveSettings read Bukkit's live config sections; a
  section that exists only through jar defaults reports
  subsections and keys while leaf values read null, so the module
  booted with floor unset and no ladder. Fixed by file-parsing
  both sources; boot 3 (below) proves floor 25 + the full ladder.

## Fixed-band extension (inside the module, identical to the
## banked standalone build - same core code, same tests)
autoReleasable = (dynamic AND ladder-listed) OR (fixed-band AND
id in {M-24, M-27, M-29}); seasonal false first; retirement
proposals never auto-release (autoRelease on a retirement-proposed
row returns REJECTED_NOT_PROPOSED, state unchanged). M-29 is
evaluable on its existing proposer band (contentLevel 50 via
Watcher.EXISTING_BAND_FLOORS; manifest untouched, discrepancy a
records note). One headline per evaluation cycle, storyline order,
same automatic surfaces follow-on per release as ladder rows.

## Tests (structured counts)
- Expansions suites in module form (run-tests-expansions.sh):
  181/181 PASS - WatcherTest 60, ReleaseTest 41, MirrorProof 7,
  LadderTest 23, AutoReleaseTest 15, FixedBandAutoReleaseTest 28
  (incl. seasonal M-30/M-31 NOT autoReleasable, retirement
  tap-held, M-02/M-06/M-08/M-25 negatives, DUE/NOT_DUE per row,
  M-24 end-to-end flip, M-27 flip-failure), MigrationTest 7.
- Pack suites (run-tests.sh): 2863/2863 PASS on the v54 run. A
  later re-run on the final jar showed 2862/2863, the single
  failure being the pre-existing flaky "Jester-shaped: armor
  named first on the tie" - it also fails in v53's own baseline
  runs (run-tests-v53.log, run-tests-v53-r2.log) and passes in
  run-tests-v53-full.log; unrelated to this module.
- Candidate: ExcelEMFixes-v54.jar 1,039,552 B / SHA-256
  103367fa979f1009fbe58da54d4d0d5c5bac4b4becf0f6ee7701e161d88d053a,
  deterministic (rebuild byte-identical).

## Mirror proof (MIRROR - PC wrv-testserver; refresh: mirror
## standing snapshot state verified at stage by hashes - pre-state
## jars ExcelEMFixes-v53 969,133 B / 804ffa56... and
## ExcelExpansions-0.1.3 68,624 B / 33c967bf...; hold jars per
## MIRROR-BOOT-PROCEDURE: DungeonRig absent, ExcelRestartCountdown
## held; EM signal staged at its source as in the standalone leg -
## mirror EM player_data.db HLK for Jester/Marvin set 60/70 with
## backup, restored after and verified back at 25/25)
Setup per boot: standalone jar HELD (retired on the mirror - never
both running), v53 jar held, v54 candidate placed, legacy folder
carrying the live-pulled EE config + fixture state (M-01..M-23 +
M-30 released, M-24 next in phase order) + L60 store; module data
folder absent before boot.
- Boots 1-2 (defect hunts, both banked in mirror-stage/
  evidence-boot1|2): module enabled, migration copies logged,
  AUTO-RELEASE M-24 fired - but the enable line showed floor
  unset / no ladder (the Bukkit-defaults defect above). Not
  accepted as proof.
- Boot 3 (final jar 103367fa...): PASS on every line -
  "EXPANSIONS MIGRATION: copied legacy release-state.txt (4259 B,
  sha256 0cf2f107fe43078a9bb4ca4ce4f88686147192f9e70b0a8291621cf8a7103c98)"
  + the level-store line (1306 B, sha256 7436370a...);
  "EXPANSIONS MIGRATION: settings source = legacy
  plugins/ExcelExpansions/config.yml (imported wholesale;
  identical gates)"; enable line "ExcelExpansions module
  (ExcelEMFixes v54; standalone 0.1.5 fold): 57 manifest rows
  loaded ... dynamic floor: 25; per-pack dynamic floors:
  M-03=35 ... M-28=120"; then "AUTO-RELEASE M-24 Iron League
  Arena - 2 of 2 active person(s) in band | Iron League Arena
  auto-released by auto-release 2026-12-03 (ExcelExpansions
  0.1.5; Mike Dec 3 2026 ruling - DUE pack, no tap)" + flip
  FLIPPED; the release landed in the MODULE folder's
  release-state (mirror-stage/module-release-state.txt:
  f2f9681e1e3c68019fdf30b128e430a9d3d28ab0ba02e18692d670d5bc6a8d56,
  M-24|released with the auto-release releasedBy); SEVERE 0.
- Restore: mirror restored byte-identical (restore-log.txt: both
  jars + all EE data files match=True, iron file match=True, 0
  .held files, module expansions folder removed) and the EM
  player_data.db restored (HLK verified 25/25).
Evidence: mirror-stage/{stage-log-3,boot-log,restore-log}.txt,
module-release-state.txt, evidence-boot1|2/.

## Retire-standalone plan (install-time, in the packet)
One window: backup first; append the modules.expansions section
to the live EMFixes config; swap v53 -> v54 jar; move
ExcelExpansions-0.1.4.jar out of plugins/ into the window backup
in the SAME shutdown (no boot ever sees both jars); start; boot
verify (migration lines vs live receipts, module enable line with
floor 25 + full ladder, RCON status 9 released / 0 proposed /
0 due, no standalone enable line, SEVERE 0). The standalone data
folder stays in place as migration source + rollback net until
the post-install verify passes; the retire close-out (a fired
follow-on) then archives folder + jar into the records package
before removing the folder. Rollback = restore the window backup;
the standalone resumes from its untouched folder.

## Surfaces
- README-v54.md (plain-language Q&A) in this folder.
- What's New + Guide: the drafts staged in
  excelexpansions-fixedband-20261203/surfaces/ apply at install
  with "ExcelExpansions 0.1.5" wording swapped for "ExcelEMFixes
  v54 - expansions module"; owed at install, named in the packet.
- Expansion Roadmap Space staging (same folder's surfaces/)
  unchanged in substance - publication owned by lane
  drop-1796340874169, which must also swap the version wording.
- Menus/tips: /excelexpansions name unchanged; checked, none owed.

## Packet (ready for the Supervisor to file in MANIFEST)
packet-v54/INSTALL-PACKET.md: 7,536 B / SHA-256
fd98debf5a18bd91980eaaa385c292e32a65196028386e8c9cab8248c0357b8f
Lint: 7536 B / max line 75 / non-ASCII 0 (P3 PASS)
packet-v54/ also carries ExcelEMFixes-v54.jar (hash above) +
config-addition-expansions-section.yml (6,971 B /
8edacee0574fe603f2cc43a03f294c223adce807eeccde9598d80d8aba0c33eb).

Exact MANIFEST stub text for the Supervisor to file:
## PENDING - ExcelEMFixes v54 (ExcelExpansions fold-in module + fixed-band auto-release) - Dec 3, 2026
- **Packet:** `~/workspace/excelexpansions-fold-v54-20261203/packet-v54/INSTALL-PACKET.md`
- **Candidate:** `packet-v54/ExcelEMFixes-v54.jar` - 1,039,552 B / SHA-256 `103367fa979f1009fbe58da54d4d0d5c5bac4b4becf0f6ee7701e161d88d053a`; tests: expansions 181/181, pack 2863/2863; mirror proof PASS (migration byte-identical, legacy gates imported floor 25 + full ladder, AUTO-RELEASE M-24 in module state, SEVERE 0, restore byte-identical)
- **Live-jar gates (STOP on mismatch):** live `plugins/ExcelEMFixes-v53.jar` = 969,133 B / `804ffa561f020944c0199a42229d1b7e4e9cf91cb990863a396b783ae298528d`; live `plugins/ExcelExpansions-0.1.4.jar` = 69,733 B / `0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca` (receipts in `~/workspace/excelexpansions-fold-v54-20261203/RECEIPTS.md` + the fixedband folder's RECEIPTS.md)
- **Scope:** ONE window - append modules.expansions section to EMFixes config, swap v53 jar to v54, move the standalone ExcelExpansions jar out of plugins/ in the same shutdown (never both running); module migrates release-state + level-store byte-identical on first enable; standalone data folder stays as rollback net until post-install verify passes.
- **Marker on install:** `~/workspace/excelexpansions-fold-v54-20261203/INSTALLED.txt`
- **Proof owed after install:** post-install verification leg (LIVE exception 1, data-side) + retire-standalone close-out after it passes.

## Banked standalone work (pre-redirect leg, evidence only)
~/workspace/excelexpansions-fixedband-20261203/RECORD.md: the
standalone ExcelExpansions 0.1.5 was built, unit-proven (174/174)
and mirror-proven (Boot B2 AUTO-RELEASE M-24) before the redirect.
Its packet-015 is marked SUPERSEDED there (SUPERSEDED.md) and
must NOT be filed. The module build reuses that exact core code,
so the standalone proof carries into this record's test counts.
Drops drop-1796341938792/8793/8794 from that leg named the
standalone packet; their substance is repointed: post-install
verify + records publication drops below cover v54, the
first-auto-release surfaces follow-on (drop-1796341938793) applies
unchanged to the module's first live AUTO-RELEASE, and
drop-1796341938795 was the fold-in reconciliation this lane
executed.

## Follow-ons fired (D228)
1. drop-1796343402825.json - v54 post-install verification.
2. drop-1796343402826.json - retire-standalone close-out (archive
   folder + jar after verify passes).
3. drop-1796343402827.json - v54 records publication (OPEN DRAFT
   PR, Homebase native git, duplicate check first).
No GitHub push was attempted from this seat.
