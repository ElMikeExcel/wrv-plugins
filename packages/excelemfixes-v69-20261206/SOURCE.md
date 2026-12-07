# excelemfixes-v69-20261206 â€” SOURCE record

ExcelEMFixes v66â€“v69 (rebased cumulative chain), deposited
Dec 6, 2026. Author: Mike (Wink Reyes Valley). Commission:
the Dec 4, 2026 GAP programme chain (GAP-2/GAP-3/GAP-5 +
drops-index/tracker regeneration), installed live Dec 4,
2026 in window wrv-install-failsafe-20261204-1528.

Provenance: build folders of record on the VM â€”
~/workspace/board-r1541-wave/build-emfixes-v66-rebased,
-v67-rebased, -v68-rebased, -v69-rebased (cumulative
re-base onto the live v65 lineage; full detail in
REBASE-V66-V69-RECORD.md in this package). The deposited
source/ tree is the cumulative v69 tree, byte-copied
except README.md, which gains the v67â€“v69 Q&A sections
(fold-in of README-QA-V66-V69.md, also deposited as-is).
Built with the tree's own build.sh / run-tests.sh harness.

What each version is:
- v66 = GAP-2 data-driven farmable unwired-slot grant
  registry (bundled farmable-grants.yml; 7 grant defs +
  18 fully-wired sets, 25 of 25 farmable sets covered)
  + GAP-5 Catacombs fold (4 Catacombs sets registered).
- v67 = drops-index + tracker-catalog runtime
  regeneration (EmDiscoveryScan; at every enable/reload).
- v68 = GAP-3 expansions reconcile (Reconciler;
  discovered-packs register; known-unregistered config;
  /excelexpansions reconcile â€” admin/console only).
- v69 = tracker dungeons runtime derivation (dungeons
  derived from live content_packages at tracker load).

Jars deposited in this package (as installed; the jar is
also hash-referenced below â€” only the final cumulative
v69 jar ran live after the chain boot):
- ExcelEMFixes-v66.jar 1,329,135 B /
  6648230ceb74da694299070580afd100fdd760b691f5b2d1a9900285356866e6
- ExcelEMFixes-v67.jar 1,349,652 B /
  ca3f60032eb10883896bb6d2d9fe2ee512222254c89dc3b13a3e4ccd49430105
- ExcelEMFixes-v68.jar 1,362,010 B /
  78c25ccda8a7571f1fd79aa9c002f830125232bdc45e59d53828e85d716bcec3
- ExcelEMFixes-v69.jar 1,369,040 B /
  fca028819cd55d1d601e8e71d21e62b00d82bf9e60229fa2ffcc9c7eadfacb7c

All parts are Mike's own work (ExcelEMFixes is a WRV
plugin built against the EliteMobs API; no upstream
source is included beyond API usage).

Publication claim: wrv-plugins PR #367 (duplicate check
run 2026-12-07T02:20Z via pr-exists.sh for
excelemfixes-v66/-v67/-v68/-v69, result NO MATCH x4)
