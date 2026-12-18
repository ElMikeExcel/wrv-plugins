# INSTALL PACKET — ExcelEMFixes v41 (fall-return)

All hashes this packet cites live in RECORD.md and DESIGN.md
(same folder: ~/workspace/bloodtemple-fallreturn-20261130/).

## What this is

One new module, `fall-return`: the general guard against a
boss falling out of its arena and softlocking its fight. An
EliteMobs elite in combat that falls at least 6 blocks below
the point EliteMobs placed it (a custom boss's persistent
location, stable across phases, or an elite's spawn location),
stays stranded there without navigating, and has no player
close enough to be fighting it where it stands is teleported
back to that placement point — health, damagers, target and
phase state untouched. Flying kinds, non-combat elites and
owner-excluded boss files are never moved; returns are capped
per fight. Mike's decision, Nov 30, 2026, 6:50 PM CT: "Do both:
switch now, module as the general guard." (The sanctum switch
flip is a SEPARATE lane's packet — do not look for it here,
and this packet never touches the sanctum descriptor.)
Research + design + build/proof record: DESIGN.md, RECORD.md
in this folder.

## Live-premise receipts (RECORD.md, same folder)

- Live jar plugins/ExcelEMFixes-v39.jar pulled fresh
  Nov 30, 2026 ~6:51 PM CT: 814,577 B / SHA-256
  6d16f021095b3dcac333572e2c419da5eade0d2c59f6335752550a7ae323512b
  (byte-identical to the v39 candidate).
- Live config plugins/ExcelEMFixes/config.yml pulled the
  same pass: 116,060 B / SHA-256
  b00b20f97b8bc2a13504b277d047d9b7885982add9253704408196abd17f8c27;
  grep -c "fall-return" on the pulled bytes = 0 (no such key
  live yet — the insertion premise). The file's only
  top-level section is modules:, ending at EOF.

## Candidate

- ~/workspace/bloodtemple-fallreturn-20261130/build/emfixes-v41/ExcelEMFixes-v41.jar
  — 834,389 B / SHA-256
  96aa657b6e65941facf3f22c0e5955ff58b4e3bfb7b3563fa2fcc7776954b4ee
  (built twice, byte-identical).
- Tests: 2,798 passed / 0 failed via ./run-tests.sh (a first
  run showed 2,797/1 — the one failure is the documented
  pre-existing SkillNudgeMath tie-break flake, which flipped
  to pass on the re-run; RECORD.md). All 51 new
  FallReturnPolicyTest checks pass.
- Rig: mirror rig (Paper 26.3 + EM 10.9.17), boot clean with
  "Fall return ready" and fall-return in the module list;
  proof legs L1 (return on a 7-block drop, health unchanged,
  fight continues), L2 (in-arena move not returned), L3
  (non-combat elite not returned), L4 (player-near hold, then
  return on leave) all PASS — RECORD.md carries the log lines
  verbatim.

## VERSION ORDERING (read before installing)

Live is v39. v40 (ghast settle fix, mount module) is BUILT
and rig-verified by its own lane but may not be filed or
installed yet when this entry runs. This v41 jar is built on
the v40 tree and is a SUPERSET: it contains the v40 settle
changes unchanged plus the fall-return module.
- If v40 has already installed: install this as the next
  version, normally.
- If v40 has NOT installed: installing v41 delivers both —
  do NOT install v40 afterwards (it would downgrade the
  pack and drop this module). Note the supersession in the
  run record so the v40 lane's filing can be closed against
  it.

## Live-jar gate (STOP on mismatch)

At install time, from a fresh pull, the live ExcelEMFixes
jar must be EITHER v39 (814,577 B /
6d16f021095b3dcac333572e2c419da5eade0d2c59f6335752550a7ae323512b)
OR v40 (817,139 B /
3b781a8e529aa7fd0b5d47544d1c3a7d6fa7c333a13567eb356b0c806a019ced),
whichever is actually live — never install from this
packet's receipts alone. Any other live jar = STOP.

## Scope

- REPLACE the live ExcelEMFixes jar with the candidate as
  plugins/ExcelEMFixes-v41.jar (outgoing jar kept as the
  rollback, per standing convention).
- CONFIG: pure insertion into live
  plugins/ExcelEMFixes/config.yml — back up first, then
  append the block from
  ~/workspace/bloodtemple-fallreturn-20261130/fall-return-config-block.yml
  (103 lines, SHA-256
  002a74fc798efd78ce751ae74025785e3661371e6415bb1c02c2ba5bc5d2160c)
  at the END of the file (the live config's modules: section
  runs to EOF; the block is a modules.fall-return child).
  NO other config line changes; the live config's WRV values
  are never overwritten (no config file is copied over).
- NOT touched: EliteMobs files and data (including the
  Blood Temple sanctum descriptor — the switch flip is the
  sibling lane's), every other plugin, all player data. In
  normal play the module may create
  plugins/ExcelEMFixes/fall-return-returns.log (one line per
  return) — that is its own observability file.

## Proof owed after install

- In-window: boot log shows "Fall return ready" and
  fall-return in the module list; zero SEVERE from
  ExcelEMFixes.
- Post-install self-test in an EM world (D228 drop filed by
  the build lane): stage a boss, drop it out of its arena,
  watch it return with health intact; screenshots to the
  Minecraft chat. Sequenced with the switch-flip lane's own
  Blood Temple proof where practical.
- Surfaces (D228 drop filed): website + GitHub release +
  What's New (website AND in-game ExcelWhatsNew) + README
  already updated in the build tree.

## Marker

~/workspace/bloodtemple-fallreturn-20261130/INSTALLED.txt
