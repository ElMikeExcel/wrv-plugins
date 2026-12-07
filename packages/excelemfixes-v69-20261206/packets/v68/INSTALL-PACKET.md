# INSTALL PACKET - ExcelEMFixes v68 (GAP-3 expansions reconciler) - REBASED cumulative on rebased v67
Lint: 3354 B / max line 101 / non-ASCII 0
Version-scheme: PASS (rebased chain, Supervisor run 1541)

## PENDING - ExcelEMFixes v68 (Dec 4, 2026, rebased)
- **Packet:** /home/hatch/workspace/board-r1540-wave/GAP3/packet/INSTALL-PACKET.md
- **Live-premise receipts (G1):** see RECEIPTS.md in
  this folder: fresh bridge-router pull 2026-12-04T21:24Z
  of live plugins/ExcelEMFixes-v65.jar = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
  (no fallback used; copy in live-pull/).
- **Candidate:** /home/hatch/workspace/board-r1540-wave/GAP3/packet/ExcelEMFixes-v68.jar -
  1,362,010 B / SHA-256
  78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3; build:
  build.sh in board-r1541-wave/build-emfixes-v68-rebased
  (two consecutive builds byte-identical); tests:
  run-tests.sh TOTAL 2905 passed, 0 failed; expansions suite 196/196 incl.
  ReconcileTest 15/15;
  eliteladder/shareddungeonloot/rewardguard/seallog/guildgate suites exit 0;
  sealalerts suite 24 pass / 4 fail, same loopback environmental as v66.
- **Live-jar gate (STOP on mismatch):** live plugins/ExcelEMFixes-v67.jar =
  1,349,652 B /
  ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105 (the
  rebased v67 candidate, installed before v68)
  - re-pull at the window and require a match.
- **Scope: expansions module only, now cumulative on
rebased v67. Adds core/Reconciler.java: on enable + at
the head of every proposer tick, reconciles bundled
releases.yml rows vs release-state overlay vs live
anchored isEnabled flags; scans EliteMobs/
content_packages *.yml for packages no bundled row
references, registers them in plugins/ExcelEMFixes/
expansions/discovered-packs.txt and logs RECONCILE
UNKNOWN-PACK warnings; /excelexpansions reconcile runs
it on demand; status reports the last summary. Config
adds modules.expansions.reconcile.known-unregistered
(15 names). NO auto-release of unknown packs, NO
invented band/phase/floor, NO watcher/ladder change.
All v66+v67 content is retained.**
- **Gates:** marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two
  newest manuals); emptiness list = 0 twice. The old
  jar is renamed to .bak-<window>-failsafe in place;
  it does not stay loadable.
- **Boot verify:** "ExcelEMFixes v68 ready"; expansions enable line (57
  manifest rows); a RECONCILE summary line (rows 57, files 92, unknown packs 0
  on current live data, known-unregistered 15 - after the live config-encoding
  repair, see the original packet proof-owed note); the v66+v67 log lines
  present; SEVERE 0 attributable. Marker:
  /home/hatch/workspace/board-r1540-wave/GAP3/packet/INSTALLED.txt
- **Same-pass surfaces:** no player-facing behaviour change (operator
  visibility only). Guide/What's New/menus/tips checked - none owed.
- **Proof owed after install:** mirror-boot proof of
  the rebased candidate (follow-on drop filed by the
  rebase lane, D228) + post-install verification
  (exception 1) of the boot lines above.
- **Marker on install:** /home/hatch/workspace/board-r1540-wave/GAP3/packet/INSTALLED.txt
- **NOT filed in MANIFEST by this lane** - the
  Supervisor files the pointer stub on this return.
