# INSTALL PACKET - ExcelProtect v18 (Jobs declaration, fix #10)
## PENDING — ExcelProtect v18 (Dec 4, 2026)
- **Candidate:** `~/workspace/dependency-legs-20261204/candidates/ExcelProtect-v18.jar` — 310,801 B / SHA-256 `cde5b4e28f496116f07caf6f2cc79c05695f5d9f09e3f99a7441adabd7899bb1`
Lint: 2653 B / max line 176 / non-ASCII 6 (pre-stamp count)
Version-scheme: PASS (packet_version_check.py, Dec 4, 2026)
Item: declare ExcelProtect's undeclared Jobs seam. Verified in the
0.1.17 source (protect-logstore-build-20261130/protect-0.1.17):
Adapters.java hookJobs (lines 139-155) hooks JobsPaymentEvent by
reflection via getPlugin("Jobs") - a fail-soft economy payment
feed, NOT telemetry-only. Disposition: DECLARE (softdepend gains
Jobs), do not drop the seam. Version v18 per D247 fleet-wide
(count on from 0.1.17's last moving number 17; no separate
conversion record existed - Supervisor to confirm).
Lane: WRV worker, Board Supervisor run 1512,
claim drop-1796369522284.json leg (3).

## Live-premise receipts (G1)
Full receipts: ../RECEIPTS.md (bridge pull Dec 4, 2026 07:41 UTC).
- Live jar plugins/ExcelProtect-0.1.17.jar = 310,803 B /
  d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65;
  its plugin.yml softdepend lacks Jobs.

## Candidate
- ../candidates/ExcelProtect-v18.jar - 310,801 B, SHA-256
  cde5b4e28f496116f07caf6f2cc79c05695f5d9f09e3f99a7441adabd7899bb1.
  Double-build byte-identical; fingerprint gate PASS
  (EXC-PROTECT-v18-WRV-20261204-01-dep18). Built from the 0.1.17
  tree (../protect-v18/build-tree) with ONLY: plugin.yml version
  + softdepend Jobs, READY/status version strings, one test pin.
- Tests: JUnit ProtectTest 144/144 successful, 0 failed
  (build.log / build2.log).

## Live-jar gate (STOP on mismatch)
- plugins/ExcelProtect-0.1.17.jar = 310,803 B /
  d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65

## Scope
Declaration-only. No behaviour, config, or data change; the Jobs
hook was already live and fail-soft. Mirror-boot proof on the
latest snapshot (last used: snapshot-12062026.1136) is OWED
before install - sequenced as a follow-on.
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

