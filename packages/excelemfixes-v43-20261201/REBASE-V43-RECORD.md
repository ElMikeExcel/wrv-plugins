# ARENA-CHECKPOINTS — REBASE ONTO LIVE v42: ExcelEMFixes v43 RECORD

Wink Reyes Valley · Dec 1, 2026, ~3:57–4:07 AM CT · Worker lane
for Board Supervisor run 1290 addendum · Item
P-ARENA-SKIP-ROUNDS-20261130 · Discharges D228 drop-1796118936470
(the rebase follow-on from the v38 build lane).
No install, no MANIFEST write, no panel touch, no sends.

## HEADLINE VERDICT: v43 BUILT, TESTED, BOOT-PROVEN, PACKET STAGED

The arena-checkpoints delta now sits on the LIVE v42 tree
(gear-sets + fall-return + ghast-settle preserved and
test-covered). The fileable candidate is v43 — the v38 jar
(796,681 B / a48951b0…, built on v37) must never be filed.

## v42 base identity

- Tree: ~/workspace/gear-sets-build-20261201/
  emfixes-v42-gearsets/ (copied to emfixes-v43-arenacheckpoints/
  in this folder).
- Base jar: ExcelEMFixes-v42.jar — 877,421 B / SHA-256
  fa3503b3172b92b31781cbbb18dda6d79788503e8a568ec5dba3045dce4d13b2
- Live premise re-verified fresh this run (bridge router,
  all transports up, Dec 1 ~03:57 CT): the v42 install
  window HAD landed (failsafe run 20261201-0334) — the
  live listing showed plugins/ExcelEMFixes-v42.jar,
  877,421 B, placed 3:38:22 AM CT, and the fresh pull
  packet-v43/live-pull/ExcelEMFixes-v42-LIVE.jar is
  byte-identical to the v42 candidate (fa3503b3…). Live
  config 128,166 B / 98efc1fe…, arena-checkpoints count 0,
  gear-sets count 2, fall-return count 3. So v43 is based
  on the tree of the jar that is actually live.

## Delta ported (v38 arena tree -> v42 base, purely additive)

- NEW package src/src/excelemfixes/arenacheckpoints/
  (5 files, verbatim from the v38 build): CheckpointMath,
  UnlockBook, ArenaCheckpointSettings, EmArenaBridge,
  ArenaCheckpointsModule.
- ModuleRegistry.java: + arenacheckpoints import,
  + new ArenaCheckpointsModule() after
  TimedEventGuideModule (gear-sets + fall-return entries
  untouched).
- ExcelEMFixes.java: VERSION v42 -> v43.
- plugin.yml: version v42 -> v43; + the arena-checkpoints
  description sentence (verbatim from the v38 plugin.yml)
  appended to the description. Nothing else changed.
- src/config.yml (tree/bundled): arena-checkpoints block
  appended at EOF (the v38 block verbatim, incl. the
  REASON comment). NOTE: the packet's config candidate is
  built from the LIVE config pull, not this tree default
  (live carries WRV-tuned values the tree default lacks —
  same pattern as the v42 packet).
- Tests: + ArenaCheckpointsTest.java (41 checks),
  registered in TestMain after TimedEventGuideTest;
  run-tests.sh gains the 3 pure-class compile lines
  (CheckpointMath / UnlockBook / ArenaCheckpointSettings);
  version pins v42 -> v43 in TimedEventGuideTest and
  BridgeStatusTestMain.
- build.sh: OUT=ExcelEMFixes-v43.jar.
- Verified by tree diff vs the v42 tree: only the files
  above differ (plus the two new paths). Nothing v42 was
  overwritten.

## Tests (run-tests.sh, exit 0)

Log: run-tests-v43.log in this folder.

- Main suite: 2835 passed, 0 failed — includes
  ArenaCheckpointsTest (41/41), FallReturnPolicyTest and
  MountSettleTest (the v41 fall-return behavior).
- GearSetsTest: 19 passed, 0 failed.
- GearSetGrantTest: 54 passed, 0 failed.
- Bedrock suites A/B green (71 + 24 + 71 + 24 checks).

## Mirror boot proof (VM-local Paper 26.2, REAL EliteMobs 10.9.17)

Log: proof/mirror-boot-v43.log in this folder. The EliteMobs
jar is the live-pulled 10.9.17 jar from the v38 lane's
live-pull/ (594c74bb…). SEVERE 0. Lines:

- "Fall return ready — an elite in combat that falls 6+
  blocks below its placement point…"
- "Gear Sets grant service ready — ledger holds 0
  granted pieces."
- "Gear Sets ready — 8 quest-line sets active (bonus at
  4 of 4 worn)."
- "[arena-checkpoints] enabled: checkpoint starts on,
  0 reach record(s) loaded." — the reflective currentWave
  seam probed LIVE against EliteMobs 10.9.17.
- "ExcelEMFixes v43 ready" — 31 modules incl. fall-return,
  gear-sets, arena-checkpoints; Done (79.924s).
- Clean disable on shutdown ("module disabled:
  arena-checkpoints"). Sandbox SSL warnings from
  EliteMobs' online checks are environmental, as in v38.

## Final jar (the filed candidate — stamped LAST)

- emfixes-v43-arenacheckpoints/ExcelEMFixes-v43.jar
  (copy also in packet-v43/), 895,272 B
- SHA-256 b777e89c265ebebde392a625c9e9f8a5c425860549e00992dbfd8b6c5be382b4
- Reproducibility: built twice from clean via build.sh —
  byte-identical both times (b777e89c… / 895,272 B).
  No source was changed after the final build; the hash
  above was re-verified against both copies after all
  packet staging was done.

## Packet staged

- ~/workspace/arena-skip-build-20261130/packet-v43/ —
  INSTALL-PACKET.md (Lint: 3704 B / max line 87 /
  non-ASCII 12), RECEIPTS.md (SHA-256
  107af8d51996eb8fe1b9c0ef626ec824657ece96c4768ed06cdc62baaf1a5c17),
  ExcelEMFixes-v43.jar, config-v43-candidate.yml
  (130,487 B / 64a969c457dff7f44108fb9239d27221faf8763dc9fe037ed48fbd6e41d283dd
  = live config + arena block append only),
  live-pull/ (the two G1 receipts).
- The Supervisor files the MANIFEST pointer stub.

## Follow-ons

- MANIFEST filing of packet-v43: the Supervisor's, on
  this return (per brief — not a drop).
- Post-install EM-arena self-test + surfaces + Jester
  report-back: already filed as drop-1796118936471 and
  named in the packet's proof-owed line. No new D228
  drops written this run — no other follow-on work is
  owed by this lane (GitHub records work is explicitly
  not part of this lane).
