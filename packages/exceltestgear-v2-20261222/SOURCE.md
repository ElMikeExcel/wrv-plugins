# exceltestgear-v2-20261222 — SOURCE record

ExcelTestGear v2 (build 2; 0.1.0 was build 1), built Dec 22, 2026.
Author: Mike (Wink Reyes Valley).

Provenance: the ExcelTestGear 0.1.0 source of record (Dec 7, 2026
build, handed over as refs with BRIEF-TESTBOW-001), plus the Test Bow,
the arrows on give, the bow shot lock, and the v2 version stamp. Same
package convention as the other packages (no libs/, no build/ output,
no jars inside source/). Built with the tree's own build.sh.

What v2 is:
- v2 = 0.1.0 PLUS `[TEST] Test Bow` (Power 255, Flame 10,
  Infinity 1, tagged and locked like the rest of the kit) and 64 plain
  untagged arrows from `/testgear give`.
- Tester-only proof tooling. Never player content.

Layout:
- ExcelTestGear-v2.jar: the built plugin.
- source/build.sh: deterministic manual-javac build.
- source/plugin.yml, source/src/plugin.yml: plugin descriptor (identical copies).
- source/src/config.yml: bundled default config (tester lock list).
- source/src/src/com/winkreyes/exceltestgear/: ExcelTestGear,
  GearFactory, GearGuard.
- source/README.md: plain-language README Q&A.
- source/BRIEF.md: the build brief.
