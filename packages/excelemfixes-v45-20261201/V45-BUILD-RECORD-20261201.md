# ExcelEMFixes v45 - BUILD RECORD (gear-sets milestone grants rework)

Wink Reyes Valley - Dec 1, 2026 - Filing lane for Board
Supervisor run 1304 addendum (item
P-GEAR-SETS-MILESTONE-GRANTS-REWORK-20261201, follow-on
drop-1796150993764). Build facts verified by the read-only
verification record V45-MILESTONE-VERIFY-20261201.md in
this folder (7,331 B); this record does not re-derive them.

## Why this build exists

Mike's ruling, Dec 1, 2026, 12:23 PM CT (voice call): gear
set pieces are earned PROGRESSIVELY through a quest line,
NOT as one lump grant at completion. Milestone spacing =
the line's total quest count divided by the number of set
pieces; completing the milestone quest grants ONE piece
through /bossrewards (example: 100 quests, 4 pieces -> a
piece at quests 25, 50, 75, 100). The v42-v44 completion
lump grant was the wrong shape. No-loss: anyone who
already received pieces had finished the line, so they are
past every milestone and keep everything.

## Candidate

- Jar: ~/workspace/gear-sets-build-20261201/
  emfixes-v45-gearsets-milestone/ExcelEMFixes-v45.jar
  898,461 B / SHA-256
  77c5b8b402a25e9e70d2bcbe44bab1324de42810a47bd5d9e172e841b28369aa
- plugin.yml: name ExcelEMFixes, version v45.
- Tests: 3,156 checks / 0 failures
  (run-tests-v45.log in this folder: main suite 2,847,
  GearSetsTest 19, GearSetGrantTest 74, bedrock 216).

## What changed vs v44

- Milestone grants are now the main grant path:
  MilestonePolicy thresholds/earnedPieces (threshold for
  slot i = ceil((i+1) * total / pieces), strictly
  increasing; Primis 31 quests / 4 pieces = 8/16/24/31;
  Kingdom 12 / 4 = 3/6/9/12), GearSetQuestListener
  forwards every quest completion to
  GearSetGrantService, which routes each owed piece via
  bosstrial grantclaim into /bossrewards (never a
  direct give).
- Completion-record backfill sweep: GearSetGrantService
  sweepPlayer reconciles earned-minus-ledgered-minus-owned
  for every grant-enabled line; triggers are the join
  sweep (config sweep-on-join) and /gearsets sweep. The
  old completion grant is RETAINED as the end-state
  catch-up inside this sweep: a player who finished a
  whole line earns all of its pieces (lineComplete earns
  every slot), so retroactive grants resolve as all
  milestones already passed.
- Per-piece exactly-once is unchanged in shape and still
  enforced: GrantLedger persisted in gear-set-grants.yml,
  a piece is ledgered only after its claim landing is
  verified in BossTrial claims storage, and
  pending-verification pieces are never re-dispatched.
- Everything else from v44 is preserved: the gear-sets
  bonus engine (8 quest-line sets active), arena
  checkpoints, fall return, and all other modules.
  v45 is built on the v44 tree (the v44 jar sits beside
  the v45 jar in the build folder, 895,973 B /
  d1c553d0...).

## Config

NO config change. The live config's gear-sets section is
code-identical to the v45 candidate src config (verified
by comment-stripped diff, Dec 1, 2026, filing lane); the
only difference is the grant-service comment text in the
shipped config, which is not a live value. The packet
carries the live config byte-identical as its config
candidate, with a STOP gate on its hash.

## Live-premise claims the packet makes

1. Live jar is plugins/ExcelEMFixes-v44.jar, 895,973 B /
   d1c553d0b696086c0ac1ea9a7ad55cce06dae7e3e0a242ed7d3add2b8a9c2d38,
   and it is the sole ExcelEMFixes jar live.
2. Live config plugins/ExcelEMFixes/config.yml is
   130,487 B /
   64a969c457dff7f44108fb9239d27221faf8763dc9fe037ed48fbd6e41d283dd,
   with the gear-sets grant block enabled.
3. plugins/ExcelEMFixes/gear-set-grants.yml is absent
   live (ledger starts empty; the sweep backfills).
All three carry same-day G1 receipts in
packet-v45/RECEIPTS.md (bridge-router pulls,
Dec 1, 2026, 18:51 UTC).

## Filing

- Packet: ~/workspace/gear-sets-build-20261201/
  packet-v45/INSTALL-PACKET.md
- MANIFEST: one PENDING pointer stub filed Dec 1, 2026.
- Records + surfaces: staged only this lane - see
  V45-FILING-20261201.md in this folder.
