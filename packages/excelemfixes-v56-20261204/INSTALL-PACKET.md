# INSTALL PACKET - ExcelEMFixes v56 (sibling-seam declarations, fix #8)
## PENDING — ExcelEMFixes v56 (Dec 4, 2026)
- **Candidate:** `~/workspace/dependency-legs-20261204/candidates/ExcelEMFixes-v56.jar` — 1,039,835 B / SHA-256 `c36f73878b405ddbe6e330eb5ee9ca2a5fad9d5424dde2af5102fe8baa660807`
Lint: 2536 B / max line 178 / non-ASCII 6 (pre-stamp count)
Version-scheme: PASS (packet_version_check.py, Dec 4, 2026)
Item: fold the run-1482 staged plugin.yml into a real build.
softdepend gains ExcelBossTrial, ExcelDowned, ExcelSummons - the
three live sibling seams verified in
plugin-dependency-fixes-20261203/emfixes-seams/RECORD.md (gear-sets
grant route, Downed bedrock-abilities seams, Summons mcMMO seam).
Lane: WRV worker, Board Supervisor run 1512,
claim drop-1796369522284.json leg (3).

## Live-premise receipts (G1)
Full receipts: ../RECEIPTS.md (bridge pull Dec 4, 2026 07:41 UTC).
- Live jar plugins/ExcelEMFixes-v55.jar = 1,039,824 B /
  fcc0b9ca2c1feca48a50f5bf9414c01fa82073cb53387422d616ceb991f19b29;
  its plugin.yml softdepend lacks the three sibling names.

## Candidate
- ../candidates/ExcelEMFixes-v56.jar - 1,039,835 B, SHA-256
  c36f73878b405ddbe6e330eb5ee9ca2a5fad9d5424dde2af5102fe8baa660807;
  double-build byte-identical. Built from the v55 tree
  (../emfixes-v56/build) with ONLY: plugin.yml version v55 -> v56,
  the one-line softdepend change, VERSION constant + 2 version-pin
  tests bumped.
- Tests: pack suites 2863/2863 PASS (run-tests.log); expansions
  suites 181/181 PASS (run-tests-expansions.log). Jar readback:
  plugin.yml version v56, 10-entry softdepend verbatim.

## Live-jar gate (STOP on mismatch)
- plugins/ExcelEMFixes-v55.jar = 1,039,824 B /
  fcc0b9ca2c1feca48a50f5bf9414c01fa82073cb53387422d616ceb991f19b29

## Scope
Declaration-only. No Java behaviour change, no config/data change.
Mirror-boot proof on the latest snapshot (last used:
snapshot-12062026.1136) is OWED before install - sequenced as a
follow-on; unit/build proof above stands.
- **Gates:** marker discipline with re-checks before Shut Down and
  before Start; BACKUP FIRST + cap-at-6; emptiness list = 0 twice.
- **Same-pass surfaces:** declaration-only change; Guide/website/WhatsNew
  BOTH surfaces + tips + menus are owed in the install pass as a
  one-line dependency-declaration note, or explicitly closed as
  no-player-visible-change by the install lane.
- **Proof owed after install:** post-install verification
  (LIVE exception 1) - boot line + version readback; plus the
  pre-install mirror-boot proof named in Scope.
- **Marker on install:** packet folder INSTALLED.txt (failsafe).

