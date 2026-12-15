# Session-6 CB3 conversion — deposit record (Dec 11, 2026)

Task: FO-DROP-1797028447242 (records-deposit follow-on of FO-DROP-1797024807030-CB3PROOF)
Origin evidence: session6-cb3-45of48/evidence-record.md (also session6-cb3-45of48/minimal-evidence.md)

What was deposited:
- session6-cb3-45of48/verdicts/CB3.json — PASS / Full with detail_rule_check
  (overall PASS, score_after=Full, judged 2026-12-11T22:32:52Z, runner 1.1.0;
  sha256 bb6a00692cc5d98a48cf2ef0add39c0cd4a0303a9af897671fb7ded7a56670e2).
  Byte-identical to the copy already standing in updated-verdicts-47of48/verdicts/
  (verified by sha256 this run) — its evidence log points at the origin session's
  witness-seg-round3.log, and its detail_rule_check block records the session-leg
  manual verification: DAMAGE#1 sprinting at impact (crit=false) and DAMAGE#2
  crit=true in all 3 runs.
- session6-cb3-45of48/ — the deciding driver driver_cb3b.py (round 3, raised-lane
  geometry), the round-1/2 driver driver_cb3.py, the diagnosis scripts
  diag1.py–diag4.py, run logs run-round1/2/3.log, witness segments
  witness-seg-round2.log + witness-seg-round3.log (round 3 is the deciding
  segment), full witness logs witness-full-round2/3.log, witness baseline line
  counts, jar-verify.txt, client-launch.log, evidence-record.md,
  minimal-evidence.md, PROGRESS.md.

Full evidence write-up: CB3 converted to Full on IrisBody jar
2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9 (cb3_sequence
primitive). Round 3: cb3_sequence returned done swings=2 in 3/3 runs — sprint
swing (sprinting=true, charge=1.0) then crit swing (falling=true, vy=-0.374,
fall_distance=0.757, charge=1.0, on_ground=false). run_probe.py standard rule
PASS 3/3 on witness-seg-round3.log; detail_rule manually verified PASS 3/3
(DAMAGE#2 crit=true, amount 10.33, runs at ticks 9375-9451 / 9542-9616 /
9708-9787). Cumulative score at this session's close: 45 of 48 Full.

Diagnosis banked in the origin evidence (build defect in that jar, NOT a CB3
failure): the sequence jump is a one-tickWork kJump pulse lost on the low-FPS
client (proven by diag3/diag4 — crit_attack deadline-fails, player never leaves
the ground in 5s of sampling, while a held jump works). Round 1 also failed on
name matching after a server health-bar plugin renamed the damaged zombie
(fixed by matching type "zombie"). Round 3 routed around the pulse loss with
raised-lane geometry so the leg1→leg2 transition fires mid-fall. The jar fix
(hold kJump until leftGround or >=150ms) is a separate already-filed follow-on.

Deposit-time state note (honest): this is a historical-state deposit, following
the session3/4/5 precedent. The CB3 verdict itself was already deposited in
updated-verdicts-47of48/ by the later UPDATED verdict-set deposit (byte-identical,
verified this run) — it was NOT re-deposited there. This deposit adds the
historical session folder, this record, and the README paragraph for the CB3
45/48 state. The package's current tally remains per UPDATED-VERDICTS-RECORD.md
(updated-verdicts-47of48/, 47 Full / 1 Partial), which this record does not
supersede. The GitHub re-deposit of the refreshed package rides the Homebase
native-git lane as a filed follow-on (VM lane cannot do GitHub writes, per the
G3 precedent).
