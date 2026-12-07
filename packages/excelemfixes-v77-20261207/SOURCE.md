# excelemfixes-v77-20261207 â€” SOURCE record

ExcelEMFixes v72â€“v77 (cumulative chain on the v71 lineage),
deposited Dec 7, 2026. Author: Mike (Wink Reyes Valley).
Live jar is v77.

Provenance: build folder of record on the VM â€”
~/workspace/sharedloot-votefix-20261207/build (the cumulative
v77 tree). The deposited source/ tree is that tree,
byte-copied per the v63/v69/v71 package convention
(no libs/, no build/ output, no deploy/ folder).
Built and tested with the tree's own build.sh /
run-tests.sh harness. Full v77 fix detail: the fleet
evidence record for P-SHAREDLOOT-VOTE-TABLE-FIX-20261207;
install detail in packets/v77/.

What the head version is:
- v77 = SharedDungeonLoot vote-table poll fix. The
  module's MONITOR +1-tick intercept looked up EliteMobs'
  SharedLootTable once and stood down "no-vote-table"
  even when EM opened a shared-loot vote seconds later
  (party proof: 10/10 kills, 0 delivered). The intercept
  now polls over a bounded window (first lookup at +1
  tick, then every 10 ticks, 21 attempts, last at tick
  201), so a vote table that appears late is found and
  the shared-loot delivery proceeds.
- v72â€“v76 = the intermediate cumulative builds in the
  same tree on the way to v77 (including the v74/v75
  quest class-rewards fix); their jars are deposited
  below as built.

Jars deposited in this package (as built; only the
final cumulative v77 jar runs live):
- ExcelEMFixes-v72.jar 1,385,164 B /
  f0753c5d23767af9db8480daf1467173f8aa10e02d3d2d0b68608f9c1c2c326a
- ExcelEMFixes-v73.jar 1,385,187 B /
  dcce1fa94717e50e505b46facede25e64ef640feb493f5f72106689ec40b951a
- ExcelEMFixes-v74.jar 1,385,296 B /
  5e423cba4fdb876468369bad5b395b778f07aa3d7e0ae8dd9343bad4a9507abb
- ExcelEMFixes-v75.jar 1,391,492 B /
  7401a9ae527eaa469a52e37096961034194ae5c952e9cfa8d5e5884bca5c1e87
- ExcelEMFixes-v76.jar 1,413,901 B /
  8a5d2be15d669c23649b4c5f8160e142c2affbef1ab9cbfe6484b7544c005fde
- ExcelEMFixes-v77.jar 1,414,556 B /
  655723f03ebca7897d6d103dc7e6409051a1b795e35c6a0c50e3306590a86e40

All parts are Mike's own work (ExcelEMFixes is a WRV
plugin built against the EliteMobs API; no upstream
source is included beyond API usage).

Publication claim: wrv-plugins PR #369 (duplicate check run via pr-exists.sh for excelemfixes-v72 through excelemfixes-v77, result NO MATCH x6)
