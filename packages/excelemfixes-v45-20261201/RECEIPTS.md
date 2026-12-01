# RECEIPTS - ExcelEMFixes v45 (gear-sets milestone grants rework)

All live pulls Dec 1, 2026, 18:51 UTC (12:51 PM CT) via the
bridge router (bridge status: all 5 transports up; chisel
served the copy legs). No fallback was needed or used.

## Live-premise receipts (G1)

- Live jar claim: plugins/ExcelEMFixes-v44.jar is the sole
  live ExcelEMFixes jar, 895,973 B / SHA-256
  d1c553d0b696086c0ac1ea9a7ad55cce06dae7e3e0a242ed7d3add2b8a9c2d38
  - receipt: packet-v45/live-pull/ExcelEMFixes-v44-LIVE.jar
  (bridge copy from pc:D:/muse-servers/wrv/plugins/
  ExcelEMFixes-v44.jar, pulled 2026-12-01 18:51 UTC,
  byte-identical to the filed v44 candidate; v44 installed
  Dec 1, 2026 by failsafe run 20261201-0740).
  Positive listing receipt: bridge run Get-ChildItem of
  D:/muse-servers/wrv/plugins/ExcelEMFixes*.jar at
  2026-12-01 18:51 UTC returned exactly one jar:
  ExcelEMFixes-v44.jar, 895,973 B, mtime 12/1/2026 7:42 AM.
- Live config claim: plugins/ExcelEMFixes/config.yml is
  130,487 B / SHA-256
  64a969c457dff7f44108fb9239d27221faf8763dc9fe037ed48fbd6e41d283dd,
  grep "gear-sets" = 2 - receipt:
  packet-v45/live-pull/config-LIVE.yml (bridge copy,
  2026-12-01 18:51 UTC, hash as claimed; matches the v44
  install gate).
- Live gear-sets config state: the live config's
  modules.gear-sets grant block is enabled: true,
  sweep-on-join: true, notify-player: true,
  bossrewards-command-template
  "bosstrial grantclaim {player} emloot {file} 1"
  (live config lines 2401-2405 in the pulled receipt).
  The v45 candidate src config's gear-sets section is
  CODE-IDENTICAL to live (comment text only differs -
  verified by a comment-stripped diff of the section,
  Dec 1, 2026, this lane). No new config keys, so this
  packet changes NO config: its config candidate is
  byte-identical to live (see below).
- Absence premise: plugins/ExcelEMFixes/gear-set-grants.yml
  does not exist live. Evidence: the positive directory
  listing of D:/muse-servers/wrv/plugins/ExcelEMFixes/
  taken via bridge run at 2026-12-01 18:51 UTC (full folder
  listing, ~70 entries incl. config.yml 130,487 B) contains
  no gear-set-grants.yml entry. Consequence: the ledger
  starts empty on v45; the join sweep backfills from each
  player's quest-completion record. This matches the v44
  boot line "ledger holds 0 granted pieces".

## Candidate artifacts (in this folder)

- ExcelEMFixes-v45.jar - 898,461 B / SHA-256
  77c5b8b402a25e9e70d2bcbe44bab1324de42810a47bd5d9e172e841b28369aa
  (copy of emfixes-v45-gearsets-milestone/ExcelEMFixes-v45.jar,
  hash re-verified after copy, Dec 1, 2026).
- config-v45-candidate.yml - 130,487 B / SHA-256
  64a969c457dff7f44108fb9239d27221faf8763dc9fe037ed48fbd6e41d283dd
  (= the live config, unchanged; included so the packet
  carries the config gate explicitly, as the v44 packet did).

## Proof receipts

- Tests: emfixes-v45-gearsets-milestone/run-tests.sh -
  grand total 3,156 checks, 0 failures (main suite 2,847;
  GearSetsTest 19; GearSetGrantTest 74 incl. the named
  milestone-spacing, milestone-grant, and sweep-backfill
  cases; bedrock-abilities sections 216). Log:
  ~/workspace/gear-sets-build-20261201/run-tests-v45.log
- Verification record (read-only, Supervisor run 1304):
  ~/workspace/gear-sets-build-20261201/
  V45-MILESTONE-VERIFY-20261201.md (7,331 B) - source-level
  confirmation of MilestonePolicy thresholds/earnedPieces,
  GearSetQuestListener -> GearSetGrantService routing via
  bosstrial grantclaim, the sweepPlayer backfill sweep
  (join + /gearsets sweep), and GrantLedger exactly-once.
- Build record: ~/workspace/gear-sets-build-20261201/
  V45-BUILD-RECORD-20261201.md
- No mirror boot was run by the build lane for v45; the
  packet's boot-verify leg is owed at install (failsafe
  boot scan), and the post-install self-test is owed
  after install (see INSTALL-PACKET.md).
