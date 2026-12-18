# INSTALL PACKET - ExcelEMFixes v69 (tracker dungeons runtime derivation) - REBASED cumulative on rebased v68
Lint: 3436 B / max line 109 / non-ASCII 0
Version-scheme: PASS (rebased chain, Supervisor run 1541)

## PENDING - ExcelEMFixes v69 (Dec 4, 2026, rebased)
- **Packet:** /home/hatch/workspace/board-r1540-wave/packet-v69/INSTALL-PACKET.md
- **Live-premise receipts (G1):** see RECEIPTS.md in
  this folder: fresh bridge-router pull 2026-12-04T21:24Z
  of live plugins/ExcelEMFixes-v65.jar = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
  (no fallback used; copy in live-pull/).
- **Candidate:** /home/hatch/workspace/board-r1540-wave/packet-v69/ExcelEMFixes-v69.jar -
  1,369,040 B / SHA-256
  fca028819cd55d1d601e8e71d21e62b00d82bf9e60229fa2ffcc9c7eadfacb7c; build:
  build.sh in board-r1541-wave/build-emfixes-v69-rebased
  (two consecutive builds byte-identical); tests:
  run-tests.sh TOTAL 2915 passed, 0 failed (2905 rebased v67/v68 + 10
  dungeon-derivation checks); expansions suite exit 0;
  eliteladder/shareddungeonloot/rewardguard/seallog/guildgate suites exit 0;
  sealalerts suite 24 pass / 4 fail, same loop forward environmental as v66.
- **Live-jar gate (STOP on mismatch):** live plugins/ExcelEMFixes-v68.jar =
  1,362,010 B /
  78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3 (the
  rebased v68 candidate, installed before v69)
  - re-pull at the window and require a match.
- **Scope: progress-tracker module only, now cumulative
on rebased v68. At every load, in addition to v67
quest/boss regeneration, the tracker catalog's
DUNGEONS list is runtime-derived from EliteMobs
content_packages: enabled INSTANCED_DUNGEON /
DYNAMIC_DUNGEON packages missing from the loaded
catalog merge in (id = generator slug of the package
filename; world = worldName; objectives = cleaned root
names of dungeonObjectives boss files resolved through
phase-merged boss groups; bosses/bossFiles = group
roots by subfolder, objective, world, folder/stem -
the offline generator's rules). Hand/generated
dungeons always win; derived dungeons are logged by
id; scan failure leaves the catalog standing. Toggle:
"auto-regenerate" (absent = on). All v66+v67+v68
content is retained.**
- **Gates:** marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two
  newest manuals); emptiness list = 0 twice. The old
  jar is renamed to .bak-<window>-failsafe in place;
  it does not stay loadable.
- **Boot verify:** "ExcelEMFixes v69 ready"; tracker log "Progress Tracker
  auto-regenerate: ... N dungeon(s) generated" plus one "auto-registered
  dungeon: <id>" line per derived dungeon; the v66/v67/v68 log lines present;
  SEVERE 0 attributable. Marker:
  /home/hatch/workspace/board-r1540-wave/packet-v69/INSTALLED.txt
- **Same-pass surfaces:** owed at install - Guide note + What's New BOTH
  surfaces + website pair for the dungeon derivation; tips + menus checked (no
  change expected). Named owed per rule.
- **Proof owed after install:** mirror-boot proof of
  the rebased candidate (follow-on drop filed by the
  rebase lane, D228) + post-install verification
  (exception 1) of the boot lines above.
- **Marker on install:** /home/hatch/workspace/board-r1540-wave/packet-v69/INSTALLED.txt
- **NOT filed in MANIFEST by this lane** - the
  Supervisor files the pointer stub on this return.
