# excelemfixes-v91-20261222 — SOURCE record (OBSERVABILITY BUILD)

ExcelEMFixes v91, built Dec 22, 2026 (BRIEF-THORNSWATCH-001).
Observability build carrying the three watch modules
(class-loot-credit-watch, dragon-vanish-debug, thorns-hit-watch),
all OFF by default. Provenance: the v90-debug package
(packages/excelemfixes-v90-debug-20261222) copied, plus the
thorns-hit-watch module and the v91 version stamp (see
BUILD-RECORD.md). The records below still describe the v90-debug and
v90 bases. The jar in THIS package is the v91 build:
- ExcelEMFixes-v91.jar 1,600,673 B /
  ec64f8e4c37ae21740a515b20c06503574d3bf3c7d6806b66df446f7e2308fbb

Publication claim: NONE. Uncommitted and not installed.

---- v90-debug source record (unchanged below) ----

# excelemfixes-v90-debug-20261222 — SOURCE record (DEBUG VARIANT)

DEBUG VARIANT, mirror-only (BRIEF-DRAGONDEBUG-001). Provenance: the
v90 package (packages/excelemfixes-v90-20261222) copied, plus the
dragon-vanish-debug module (see BUILD-RECORD.md). The v90 record
below still describes the v90 base. The jar in THIS package is the
debug build:
- ExcelEMFixes-v90.jar (DEBUG) 1,581,153 B /
  c87e8220acafb438b53136f88e20ed57505c7fbdd1ad2536b570545e59fbc731

Publication claim: NONE. Never committed, never installed live.

---- v90 source record (unchanged below) ----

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
