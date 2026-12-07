# INSTALL PACKET - ExcelEMFixes v66 (GAP-2 farmable registry + GAP-5 Catacombs sets) - REBASED cumulative on live v65
Lint: 3691 B / max line 117 / non-ASCII 0
Version-scheme: PASS (rebased chain, Supervisor run 1541)

## PENDING - ExcelEMFixes v66 (Dec 4, 2026, rebased)
- **Packet:** /home/hatch/workspace/board-r1540-wave/packet-v66-gap2/INSTALL-PACKET.md
- **Live-premise receipts (G1):** see RECEIPTS.md in
  this folder: fresh bridge-router pull 2026-12-04T21:24Z
  of live plugins/ExcelEMFixes-v65.jar = 1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
  (no fallback used; copy in live-pull/).
- **Candidate:**
  /home/hatch/workspace/board-r1540-wave/packet-v66-gap2/ExcelEMFixes-v66.jar
  -
  1,329,135 B / SHA-256
  6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6; build:
  build.sh in board-r1541-wave/build-emfixes-v66-rebased
  (two consecutive builds byte-identical); tests:
  run-tests.sh TOTAL 2877 passed, 0 failed (2868 original v66 + 9 retained v65
  QuestDiscovery checks); FarmableSetsTest 69/69; GearSetAutoRegisterTest
  52/52;
  expansions/eliteladder/shareddungeonloot/rewardguard/seallog/guildgate
  suites exit 0; sealalerts suite 24 pass / 4 fail - loopback HTTP
  environmental in this seat (pinned ports 39117-39121 intact; same failure
  the original v66 lane recorded), module untouched by this rebase.
- **Live-jar gate (STOP on mismatch):** live plugins/ExcelEMFixes-v65.jar =
  1,321,972 B /
  16b21c68101d9fb1942d06495a5657d4a46cd22400621c3fd6bab6a7e313386d
  - re-pull at the window and require a match.
- **Scope: farmable set registry only, now ON the v65 lineage.
(0) GAP-5 fold: the 4 Catacombs (M-03) farmable sets
(Crypt/Rattler tank+dps, fully wired) registered - 4
GearSetDefs + 4 PackBindings (unreleased; auto-register
at ladder gate 35); registry 21 -> 25 sets. (1) The
hardcoded FarmableGrantDefaults list is retired; defs
load from the bundled farmable-grants.yml (7 grant defs
with census-identical splits + 18 fully-wired sets).
(2) farmable-grants.defs in config overrides/appends a
def by set id - a future grant is a config edit. (3) At
enable the module logs the registry coverage line and
warns by name for any uncovered farmable set. The v65
quest-xp generic QuestDiscovery registration is
RETAINED (it was absent from the original v66 base).**
- **Gates:** marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two
  newest manuals); emptiness list = 0 twice. The old
  jar is renamed to .bak-<window>-failsafe in place;
  it does not stay loadable.
- **Boot verify:** "ExcelEMFixes v66 ready"; gear-sets logs "Farmable grant
  registry ready - 7 grant defs, 18 fully-wired sets, 25 of 25 farmable sets
  covered." and "Farmable unwired-slot grants ready - 7 grant defs live
  (registry + config)"; ZERO "has NO registry entry" warnings; quest-xp
  auto-register line present (v65 discovery retained); SEVERE 0 attributable.
  Marker:
  /home/hatch/workspace/board-r1540-wave/packet-v66-gap2/INSTALLED.txt
- **Same-pass surfaces:** staged in packet-v66-gap2/surfaces/ (What's New
  website + ExcelWhatsNew changelog + Guide note) - placed by the window /
  surfaces lane; tips + menus checked, no delta.
- **Proof owed after install:** mirror-boot proof of
  the rebased candidate (follow-on drop filed by the
  rebase lane, D228) + post-install verification
  (exception 1) of the boot lines above.
- **Marker on install:**
  /home/hatch/workspace/board-r1540-wave/packet-v66-gap2/INSTALLED.txt
- **NOT filed in MANIFEST by this lane** - the
  Supervisor files the pointer stub on this return.
