# ExcelEMFixes v41 — fall-return module: BUILD + INSTALL RECORD

Built Nov 30, 2026 (evening, CT) by the fall-return lane; installed live
Nov 30, 2026, 20:12 CT by wrv-install-failsafe run 20261130-2004.
Mike's decision, Nov 30, 2026, 6:50 PM CT: "Do both: switch now, module
as the general guard." This package is the MODULE; the Blood Temple
sanctum switch flip was a separate lane. Design: DESIGN.md (this
package). Full build/rig record: the lane record in
~/workspace/bloodtemple-fallreturn-20261130/RECORD.md.

## What shipped

One new module, `fall-return` (package excelemfixes.fallreturn):
- FallReturnPolicy.java — the pure decision state machine
  (below-window, drift restart, player-near hold, void fast-path,
  cooldown, per-fight cap, fight reset). No Bukkit, no EliteMobs.
- EmFallReturnBridge.java — all EliteMobs imports: the poll over
  EntityTracker, anchor recording on EliteMobSpawnEvent, the return
  teleport, the returns log.
- FallReturnModule.java — FixModule glue + config snapshot.

Anchor rule: a custom boss's anchor is
CustomBossEntity.getPersistentLocation() — the placed point, stable
across phases. Other elites use their spawn location. An in-combat
elite that falls at least 6 blocks below its anchor, stays stranded
3 s without navigating, and has no player within 6 blocks is
teleported back — health, damagers, target and phase untouched.
Flying kinds, non-combat elites and owner-excluded boss files are
never moved; returns are capped at 5 per fight.

## Lineage

v39 (live) -> v40 (summon-mount settle fix, built + rig-verified,
never installed) -> v41 (fall-return). The v41 jar is a SUPERSET of
v40: installing v41 delivered both. Do NOT install v40 after v41.

## Candidate / installed

- ExcelEMFixes-v41.jar — 834,389 B / SHA-256
  96aa657b6e65941facf3f22c0e5955ff58b4e3bfb7b3563fa2fcc7776954b4ee
  (built twice, byte-identical).
- Installed live jar verified by the failsafe post-swap hash readback:
  834,389 B / 96aa657b… = candidate. INSTALLED.txt (this package) is
  the install marker.
- Config: pure append of the 103-line modules.fall-return block to
  live config.yml (placed config 120,958 B /
  e53b5ef3570319bcdcc640699180dba4bcc8be3e4cee9eb0fab17680dcd8d902).
- Boot: Done (42.206s); "Fall return ready" + "module enabled: Fall
  Return (fall-return)"; fall-return in the 29-module list; SEVERE 0.

## Tests

- ./run-tests.sh: run 1 = 2,797 passed / 1 failed (the documented
  pre-existing SkillNudgeMath tie-break flake); run 2 = 2,798 passed /
  0 failed. All 51 new FallReturnPolicyTest checks pass.
- Mirror rig (Paper 26.3 + EM 10.9.17): legs L1 (return on a 7-block
  drop, health unchanged, fight continues), L2 (in-arena move not
  returned), L3 (non-combat elite not returned), L4 (player-near hold,
  then return on leave) all PASS; an uncontrolled free-fall during
  staging was also caught mid-fall and returned.
