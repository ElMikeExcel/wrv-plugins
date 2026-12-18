# excelemfixes-v89-20261211 — SOURCE record

ExcelEMFixes v89 (single-version increment on the v88 lineage),
deposited Dec 11, 2026.
Author: Mike (Wink Reyes Valley).

Provenance: build folder of record on the VM —
~/workspace/rewards-inbox-v89-20261211/claude-v89-tree (the
cumulative v89 tree). The deposited source/ tree is that tree,
byte-copied per the v63/v69/v71/v77/v78/v88 package convention (no
libs/, no build/ output, no jars inside source/). Built and tested
with the tree's own build.sh / run-tests-rewardsinbox.sh harness.
Full v89 detail: CHANGELOG.md and BUILD-RECORD.md in this package;
install detail in packets/v89/ (v89 is filed for install,
PENDING-HELD on its mirror retest, not yet installed at deposit
time; v88 was never installed).

What v89 is:
- v89 = v88 Rewards Inbox per-player view choice PLUS the async
  hand-off fix: Bedrock form-callback actions in the Rewards Inbox
  (list select, shared-form action, hand-off) are re-dispatched
  onto the Bukkit main thread, fixing IllegalStateException
  failures on Bedrock list taps that open a screen, on both form
  hosts (TapDetails + shared Floodgate/Cumulus). Protected delivery
  paths are byte-identical to v86/v87 (wiring-test verified).

Jar deposited in this package (as built):
- ExcelEMFixes-v89.jar 1,542,426 B /
  02173417561df42ddd072cc6d5672a4e32b8655ceb833fe87792687b20d9af6e

All parts are Mike's own work (ExcelEMFixes is a WRV plugin built
against the EliteMobs API; no upstream source is included beyond
API usage).

Publication claim: DEPOSITED Dec 11, 2026 — branch
record/excelemfixes-v89-20261211, draft PR (number filled by the
deposit amend commit after PR creation; see the fleet evidence for
FO-DROP-1796971732606).
(duplicate check run via gh pr list search for excelemfixes-v89
before any push: no prior v89 PR existed — verified in the deposit
script output)
