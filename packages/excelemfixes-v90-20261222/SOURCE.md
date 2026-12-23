# excelemfixes-v90-20261222 — SOURCE record

ExcelEMFixes v90 (single-version increment on the v89 lineage),
built Dec 22, 2026.
Author: Mike (Wink Reyes Valley).

Provenance: the v89 package source tree
(packages/excelemfixes-v89-20261211/source) copied, plus the
class-loot-credit-watch module and the files listed in
BUILD-RECORD.md. Same package convention as v63-v89 (no libs/, no
build/ output, no jars inside source/). Built and tested with the
tree's own build.sh / run-tests.sh harness.

What v90 is:
- v90 = v89 PLUS module class-loot-credit-watch (default OFF):
  observability for EliteMobs' silent class-loot contribution gate.
  One log line per damager on each instanced class-loot boss death;
  optional player warning. No loot, damage, lockout or event is
  changed.

Jar in this package (as built):
- ExcelEMFixes-v90.jar 1,564,068 B /
  f0b65606fa79bcc5e75034d4996f61c4f6fdcef46c4825a63a74158530887370

All parts are Mike's own work (ExcelEMFixes is a WRV plugin built
against the EliteMobs API; no upstream source is included beyond
API usage).

Publication claim: NONE. Working-tree only, uncommitted, awaiting
review.
