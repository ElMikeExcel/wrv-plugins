# INSTALL PACKET - ExcelEMFixes v67 (drops-index + tracker-catalog runtime regeneration) - REBASED cumulative on rebased v66
Lint: 3521 B / max line 124 / non-ASCII 0
Version-scheme: PASS (rebased chain, Supervisor run 1541)

## PENDING - ExcelEMFixes v67 (Dec 4, 2026, rebased)
- **Packet:** /home/hatch/workspace/board-r1540-wave/packet-v67/INSTALL-PACKET.md
- **Live-premise receipts (G1):** see RECEIPTS.md in
  this folder: fresh bridge-router pull 2026-12-04T21:24Z
  of live plugins/ExcelEMFixes-v65.jar = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
  (no fallback used; copy in live-pull/).
- **Candidate:** /home/hatch/workspace/board-r1540-wave/packet-v67/ExcelEMFixes-v67.jar -
  1,349,652 B / SHA-256
  ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105; build:
  build.sh in board-r1541-wave/build-emfixes-v67-rebased
  (two consecutive builds byte-identical); tests:
  run-tests.sh TOTAL 2905 passed, 0 failed;
  expansions/eliteladder/shareddungeonloot/rewardguard/seallog/guildgate
  suites exit 0 (rewardguard/seallog/guildgate/sealalerts compile lists fixed
  in the rebase to include the dropguide/tracker regeneration classes
  EmDiscoveryScan needs - the original v67 scripts globbed shared/*.java
  without them); sealalerts suite 24 pass / 4 fail, same loopback
  environmental as v66.
- **Live-jar gate (STOP on mismatch):** live plugins/ExcelEMFixes-v66.jar =
  1,329,135 B /
  6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6 (the
  rebased v66 candidate, installed before v67)
  - re-pull at the window and require a match.
- **Scope: drop-guide + progress-tracker modules only, now
cumulative on rebased v66. At every load each module
scans the EliteMobs data folder and runtime-regenerates
entries its loaded index/catalog lacks: drop index gains
enabled bosses (phase-merged, drops resolved from
customitems); tracker catalog gains enabled quests
(incl. main-chain inserts) and bosses grouped by spawn
world. Hand/generated data always wins; generated
entries are logged by name; a scan failure leaves the
loaded data standing. Toggle: "auto-regenerate" in each
module's config section (absent = on). The tracker
dungeons list is NOT regenerated in v67 (v69 adds it).
All v66 farmable/Catacombs content is retained.**
- **Gates:** marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two
  newest manuals); emptiness list = 0 twice. The old
  jar is renamed to .bak-<window>-failsafe in place;
  it does not stay loadable.
- **Boot verify:** "ExcelEMFixes v67 ready"; drop-guide log "Drop Guide
  auto-regenerate: N mob(s) generated"; tracker log "Progress Tracker
  auto-regenerate: N quest(s) generated"; the v66 farmable registry coverage
  line present; SEVERE 0 attributable. Marker:
  /home/hatch/workspace/board-r1540-wave/packet-v67/INSTALLED.txt
- **Same-pass surfaces:** owed at install - Guide note + What's New BOTH
  surfaces + website pair for the regeneration behaviour; tips + menus checked
  (no change expected). Named owed per rule.
- **Proof owed after install:** mirror-boot proof of
  the rebased candidate (follow-on drop filed by the
  rebase lane, D228) + post-install verification
  (exception 1) of the boot lines above.
- **Marker on install:** /home/hatch/workspace/board-r1540-wave/packet-v67/INSTALLED.txt
- **NOT filed in MANIFEST by this lane** - the
  Supervisor files the pointer stub on this return.
