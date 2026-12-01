# REBASE + FILE RECORD — arena-checkpoints (P-ARENA-SKIP-ROUNDS-20261130)

Lane: follow-on relay Exit A worker (rebase-file), Dec 1, 2026, ~4:10–4:20 AM CT.
Discharges the REBASE + FILE step owed from BUILD-RECORD.md. No install, no
panel action, no server restart, no sends.

## State found on arrival (verified, not assumed)

The rebase itself had already been executed by the prior lane (Board
Supervisor run 1290 addendum) and recorded in REBASE-V43-RECORD.md in this
folder; the MANIFEST pointer entry had also already been filed. This lane
independently re-verified every load-bearing claim before closing the item,
rebuilt the jar, re-ran the full test suite, re-checked live state fresh,
and completed the two gaps the prior record left: the README Q&A is now
inside the packet folder, and the GitHub records push is fired as a
follow-on drop (below) instead of being left silent.

## Live source used

- Live ExcelEMFixes: **v42**, tree
  ~/workspace/gear-sets-build-20261201/emfixes-v42-gearsets/ (copied to
  emfixes-v43-arenacheckpoints/ in this folder).
- Live jar identity: ExcelEMFixes-v42.jar — 877,421 B / SHA-256
  fa3503b3172b92b31781cbbb18dda6d79788503e8a568ec5dba3045dce4d13b2.
- Fresh re-verification THIS lane (Dec 1, 2026, ~4:14 AM CT, bridge router,
  read-only listing): live plugins folder still holds exactly
  ExcelEMFixes-v42.jar, 877,421 B, placed 12/1/2026 3:38:22 AM — the
  packet's live-file gate still matches; v43 is NOT yet installed and the
  MANIFEST entry correctly reads PENDING. Live-pull receipts in
  packet-v43/live-pull/ re-hashed this lane and match the record
  (live jar fa3503b3…, live config 128,166 B / 98efc1fe…).

## Files transplanted (v38 donor → v42 base, purely additive)

Per REBASE-V43-RECORD.md tree diff, re-confirmed by this lane's rebuild:
new package src/src/excelemfixes/arenacheckpoints/ (CheckpointMath,
UnlockBook, ArenaCheckpointSettings, EmArenaBridge, ArenaCheckpointsModule);
one ModuleRegistry registration (+ import); config.yml
modules.arena-checkpoints section with REASON comment; plugin.yml
description sentence + version v42 → v43; ExcelEMFixes VERSION v42 → v43;
ArenaCheckpointsTest (41 checks) registered in TestMain; version pins
v42 → v43 in TimedEventGuideTest / BridgeStatusTestMain; run-tests.sh pure-
class compile lines; build.sh OUT=ExcelEMFixes-v43.jar. The v38 jar
(a48951b0…, built on v37) was NOT filed and must never be installed.

## New version / jar

- **ExcelEMFixes v43** — packet-v43/ExcelEMFixes-v43.jar
- Size: **895,272 B** — SHA-256:
  **b777e89c265ebebde392a625c9e9f8a5c425860549e00992dbfd8b6c5be382b4**
- This lane rebuilt from clean via build.sh: exit 0, byte-identical
  (b777e89c…) — third independent clean build producing the same hash.

## Test suite (re-run by this lane)

- First run: 2834 passed, 1 failed — the failure was exactly the
  pre-existing flake documented in BUILD-RECORD.md:
  `SkillNudgeMathTest: Jester-shaped: armor named first on the tie`
  (hash-order dependent, untouched by this module).
- Clean re-run (log run-tests-v43-rebasefile-rerun.log): **exit 0 —
  main suite 2835 passed, 0 failed** (incl. ArenaCheckpointsTest 41/41),
  GearSetsTest 19/19, GearSetGrantTest 54/54, Bedrock suites green
  (71 + 24 + 71 + 26 + 24 checks, 0 failures).

## Mirror / boot proof

Run by the prior lane, log proof/mirror-boot-v43.log: VM-local Paper 26.2
+ REAL live-pulled EliteMobs 10.9.17 jar; SEVERE 0; "[arena-checkpoints]
enabled: checkpoint starts on, 0 reach record(s) loaded." (reflective
currentWave seam probed live); "ExcelEMFixes v43 ready" (31 modules);
clean disable. Not re-run by this lane (no source changed since).

## MANIFEST entry filed

Already present in ~/workspace/wrv-install-queue/MANIFEST.md under
"## PENDING entries", verified verbatim by this lane (not duplicated):

> ## PENDING — ExcelEMFixes v43 (arena-checkpoints module on live v42) (Dec 1, 2026)

with Packet / Candidate (b777e89c…) / Live-file gate / Scope / Proof-owed
bullets pointing at packet-v43/. Packet folder now also contains
README-ARENA-CHECKPOINTS.md (copied in by this lane as the packet's
same-pass README surface; INSTALL-PACKET.md already referenced it).

## Follow-ons still owed

1. Install of the v43 packet by the failsafe/hand window (NOT this lane).
2. Post-install in-arena self-test + same-pass surfaces + Jester
   report-back — already filed as D228 drop-1796118936471 (in sent/);
   NOT duplicated.
3. GitHub records push (rebased v43 module sources + REBASE-V43-RECORD.md
   + this record → ElMikeExcel/wrv-plugins draft record PR via the
   Homebase native-git lane, per the v40/v42 precedent): no v43 PR or
   branch exists (checked via bridge `gh` this lane; PC quiet mode
   inactive). Fired by this lane as a new D228 follow-on drop —
   see drop file written at finish.
