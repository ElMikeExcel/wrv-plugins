# Full evidence write-up — CB3 crit / sprint-knockback primitives (Dec 11, 2026)

Task chain: FO-DROP-1797013505247 (mirror witness session, CB3 detail_rule FAIL)
→ FO-DROP-1797017219363-FO-DROP-1797013505247-2 (DESK/BUILD primitives, Done)
→ FO-DROP-1797024807030-CB3PROOF (SESSION mirror re-proof, Done)
→ this paperwork task NX-FO-DROP-1797017219363-FO-DROP-1797013505247-2-DESK-PAPERWORK-README-TOOL-LIST-REFRESH-FULL-EVIDENCE-WRITE-UP-R.

## Problem
CB3 ("Crit (falling) hit and sprint-knockback hit sequence") scored Partial:
in all 3 DAMAGE-bearing mirror runs the second DAMAGE line had crit=false —
the body had no tick-timed primitive that could guarantee a falling,
full-charge swing, nor a combined sprint-knockback → crit sequence.

## Fix (build of record)
Canonical source: embodiment-design-20261208/body/mod/src (BodyCore.java) +
sidecar/iris_body_mcp.py.
- runCrit gates: crit mode vy<0 AND fallDistance>=minFall (default 0.15)
  AND attack charge>=minCharge (default 0.9) AND target bbox<=swingDist
  (default 3.4); sprint mode isSprinting() AND charge>=minCharge AND
  bbox<=swingDist. Gates read the parameterized Seq fields, not constants.
- runCb3 implemented for the cb3_sequence kind (scaffolding existed without
  the method; tree did not compile before): leg0 sprint-knockback, leg1
  charge recovery + re-approach (sprint off), leg2 falling crit; per-swing
  telemetry in q.swings via doCb3Swing; landed-before-window fails honestly.
- Sidecar: new cb3_sequence tool; crit_attack passes min_fall/min_charge/
  swing_dist; stale "Requires Combat Mode" wording corrected (ungated).
- Jar: IrisBody-0.1.0.jar sha256
  2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9
  (build/ and client/mods/ copies byte-identical). javap-verified: runCb3
  present with getAttackStrengthScale/isSprinting/fallDistance gate reads;
  runCrit reads Seq.minFall/minCharge/swingDist.

## Proof (mirror session, FO-DROP-1797024807030-CB3PROOF)
Jar installed on the staging mirror only; body joined as MikeExcel.
cb3_sequence done swings=2 in 3/3 runs (round 3, driver_cb3b.py, deposited
here). run_probe.py standard rule PASS 3/3 on witness-seg-round3.log
(deposited here). detail_rule manually verified PASS 3/3: DAMAGE#1
sprinting at impact crit=false; DAMAGE#2 crit=true amount=10.33, all runs
(witness ticks run1 9378/9403/9435, run2 9549/9569/9603, run3 9715/9739/9771).
CB3 converted to Full; cumulative 45/48 Full at that point.
Diagnosis banked: the sequence's one-tick jump pulse can be lost on the
low-FPS client; round 3 used raised-lane geometry for leg1→leg2. A jar
jump-pulse fix was filed as a separate follow-on by the proof task.
CB3-verdict.json deposited here is the live verdicts/CB3.json as of this
deposit (overall PASS, score_after Full, detail_rule PASS 3/3; it has since
been re-judged by a later round-16 leg, also PASS — the round-3 primary
evidence is witness-seg-round3.log + CB3PROOF-minimal-evidence.md).

## Surfaces / records
- README (body/README.md): CB3 section + sidecar tool list already carried
  crit_attack/cb3_sequence from the build task; this paperwork refreshed
  the stale "re-proof is a separate follow-on" line to the PASS result
  above and points at this write-up.
- Records deposit (this dir, embodiment-design-20261208/body/proof-cb3/):
  this write-up, CB3-verdict.json, BUILD-minimal-evidence.md,
  CB3PROOF-minimal-evidence.md, evidence-record.md, driver_cb3b.py,
  witness-seg-round3.log.
- GitHub deposit: NOT completed from this VM lane — IrisBody tree is not a
  git repo on the VM and GitHub writes are Homebase-native-git only; filed
  as a follow-on drop for the Homebase git lane (see task minimal evidence).
- Live server untouched throughout; all proof on staging/mirror.
