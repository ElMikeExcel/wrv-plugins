# INSTALL PACKET - ExcelBossTrial v12 (minor declaration sweep, fix #9)
## PENDING — ExcelBossTrial v12 (Dec 4, 2026)
- **Candidate:** `~/workspace/dependency-legs-20261204/candidates/ExcelBossTrial-v12.jar` — 511,984 B / SHA-256 `0d4d6ff73d99f97476d4c60a6ffa00af9c2ab05aa362b828325f10e4ca4d605a`
Lint: 2779 B / max line 178 / non-ASCII 6 (pre-stamp count)
Version-scheme: PASS (packet_version_check.py, Dec 4, 2026)
Item: ship the run-1482 staged sweep as the next BossTrial build.
plugin.yml softdepend gains floodgate, mcMMO, Vault (all fail-soft
reflective seams, locations in
plugin-dependency-fixes-20261203/bosstrial-sweep/RECORD.md) plus the
3 PluginYmlParseTest pins staged there. Version v12 per the D247
conversions record (installed 0.5.11 -> next v12).
Lane: WRV worker, Board Supervisor run 1512,
claim drop-1796369522284.json leg (3).

## Live-premise receipts (G1)
Full receipts: ../RECEIPTS.md (bridge pull Dec 4, 2026 07:41 UTC).
- Live jar plugins/ExcelBossTrial-0.5.11.jar = 511,925 B /
  44da4b9cd122c90429b9810c9391fd66e875838b0e5dcfbce327440bda403f96;
  its plugin.yml softdepend lacks floodgate/mcMMO/Vault.

## Candidate
- ../candidates/ExcelBossTrial-v12.jar - 511,984 B, SHA-256
  0d4d6ff73d99f97476d4c60a6ffa00af9c2ab05aa362b828325f10e4ca4d605a.
  Built from the staged sweep tree (../bosstrial-v12/build-tree)
  with ONLY the version stamp added on top: plugin.yml version
  v12 + a v12 description sentence, BuildInfo/excel-build.txt
  fresh build ID EXC-BOSSTRIAL-v12-WRV-20261204-01-dep12,
  PluginYmlParseTest version pin.
- Tests: compile clean (110 src / 107 test files); house suite
  107/107 harnesses PASS (test-run.log; ExcelMarkerReview passes
  with the adventure-text-logger-slf4j jar added - the sweep
  lane's documented environment fix); PluginYmlParseTest 71/71
  (68 + the 3 sweep pins); BuildInfoStampTest 8/8.

## Live-jar gate (STOP on mismatch)
- plugins/ExcelBossTrial-0.5.11.jar = 511,925 B /
  44da4b9cd122c90429b9810c9391fd66e875838b0e5dcfbce327440bda403f96

## Scope
Declaration-only. No behaviour, config, or data change.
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

