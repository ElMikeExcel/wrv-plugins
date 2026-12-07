# excelemfixes-v74-20261207 — SOURCE record

ExcelEMFixes v74 (quest-class-rewards), deposited Dec 7,
2026. Author: Mike (Wink Reyes Valley). Live jar at install
was v74 (failsafe run 20261207-0007, Dec 7, 2026).

Provenance: build folder of record on the VM —
~/workspace/jester-mage-build-20261206/build (the cumulative
tree in which the quest-class-rewards module was written
and the v72 -> v73 -> v74 builds were produced). The v74
jar deposited here is byte-identical to that folder's
ExcelEMFixes-v74.jar and to the install packet copy in
~/workspace/jester-mage-install-20261206/packet-v74/.

Source-tree note (honest): no pristine v74-only source tree
survives. Development continued cumulatively in the same
tree after v74 shipped (v75 skill-book parity, then v76
reward choice), so a v74-only source/ copy cannot be
reconstructed without misrepresenting later code as v74.
The cumulative source lineage — including the
quest-class-rewards module as it stood at the head of the
chain — is deposited in the v72-v77 chain package
(packages/excelemfixes-v77-20261207, PR #369), whose jar
set includes this exact v74 jar. This v74 package deposits
what the chain package lacked for v74 specifically: the
detailed CHANGELOG.md, the BUILD-RECORD.md, and the full
v74 install packet (packets/v74/, including the INSTALLED
marker and the two same-pass surface files).

Jar deposited in this package (as built and installed):
- ExcelEMFixes-v74.jar 1,385,296 B /
  5e423cba4fdb876468369bad5b395b778f07aa3d7e0ae8dd9343bad4a9507abb

All parts are Mike's own work (ExcelEMFixes is a WRV
plugin built against the EliteMobs API; no upstream
source is included beyond API usage).

Publication claim: PENDING (filled by amend after the
draft PR is opened; duplicate check run via pr-exists.sh
for excelemfixes-v74 before any push)
