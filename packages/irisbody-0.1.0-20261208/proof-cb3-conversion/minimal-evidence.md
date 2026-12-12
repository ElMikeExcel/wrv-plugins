# Minimal evidence FO-DROP-1797024807030-CB3PROOF
Task: SESSION mirror re-proof: install IrisBody jar 2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9 on the staging mirror, re-run CB3 3/3 using the new cb3_sequence primitive, judge the CB3 detail_rule (second DAMAGE crit=true) from the witness log.
Build: IrisBody-0.1.0.jar sha256 2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9 (verified in body client mods; joined mirror as MikeExcel).
Result: CB3 CONVERTED TO FULL. cb3_sequence done swings=2 in 3/3 runs (round 3, driver_cb3b.py); run_probe.py standard rule PASS 3/3 on witness-seg-round3.log; detail_rule manually verified PASS 3/3 (DAMAGE#1 sprinting at impact crit=false; DAMAGE#2 crit=true, amount 10.33, all runs) and verdicts/CB3.json corrected with detail_rule_check (overall PASS, score_after=Full). Cumulative 45/48 Full.
Legs banked (evidence-record.md): mirror-install, cb3-sequence-runs, CB3-detail-rule, converted-Full.
Diagnosis: this jar's sequence jump is a one-tickWork kJump pulse that is lost on the low-FPS client (crit_attack proves it independently; player never leaves ground). Round 3 routed around it with raised-lane geometry so the leg1->leg2 transition fires mid-fall. Jar fix filed as follow-on.
Paperwork still owed: records deposit of this session (verdict + drivers + segments) and the full write-up — filed as follow-on drops.
Cleanup: body closed, mirror stopped + verified, lane removed, live server untouched.
