# exceltestgear-v3-20261222 — SOURCE record

ExcelTestGear v3 (build 3; v2 was build 2, 0.1.0 was build 1), built
Dec 22, 2026.
Author: Mike (Wink Reyes Valley).

Provenance: the v2 package source of record
(packages/exceltestgear-v2-20261222/source/, which rebuilds
byte-identical to the shipped ExcelTestGear-v2.jar), with Thorns
removed from the test armor and the v3 version stamp. Same package
convention as the other packages (no libs/, no build/ output, no jars
inside source/). Built with the tree's own build.sh.

What v3 is:
- v3 = v2 MINUS Thorns 10 on the four test armor pieces. Everything
  else is the same as v2: sword, bow, 64 plain arrows on give, lock,
  guard, damage cut, commands.
- Tester-only proof tooling. Never player content.

Layout:
- ExcelTestGear-v3.jar: the built plugin.
- source/build.sh: deterministic manual-javac build.
- source/plugin.yml, source/src/plugin.yml: plugin descriptor (identical copies).
- source/src/config.yml: bundled default config (tester lock list).
- source/src/src/com/winkreyes/exceltestgear/: ExcelTestGear,
  GearFactory, GearGuard.
- source/README.md: plain-language README Q&A.
- source/BRIEF.md: the build brief.
