# Minimal evidence — FO-DROP-1797039025236
Task: CB3 re-run x3 session at the RE-STAGED base (30,101,0, platform x=18..42), judged on DAMAGE x2 with the detail rule (sprint-knockback + crit=true).
Build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (mirror only; live untouched). Body jar e490f65835213c285a2c8f2721baeff8e4ff5a7b7424a32e5964eb8060869c19.
Result: PASS 3/3 at the re-staged base (round 4, witness-segment4.log): run_probe.py standard rule PASS 3/3 (judge-round4.json); detail rule PASS 3/3 — every run DAMAGE#1 crit=false while sprinting (SPRINT_ON before, SPRINT_OFF after), DAMAGE#2 crit=true amount 10.33.
Name-match test (task-directed): cb3_sequence name="Target" fails exactly as diagnosed (target_name = raw CustomName JSON {"text":"Target"}, "no matching LivingEntity within max_dist"); type-id name="zombie" works (done swings=2). Judged runs used "zombie".
move_to re-check: RECOVERED in a fresh session — move_to (34.5,0.5) done, final distance 0.078 (re-stage session's degradation does not reproduce).
Isolation: ZERO WORLD_CHANGE in every CB3 window this session (segments for rounds 1-2 and round 4, grep count 0).
Rounds note: rounds 1-2 (swing_dist 3.4) went 2/3 each (run 3 leg2 landed before the falling-swing window); a raised-lane/min_charge variant was worse and discarded; round 4 with swing_dist 3.8 at the proven geometry went 3/3.
Legs banked: name-match, move-to-recovered, cb3-rerun-rounds, cb3-detail-rule, cb3-isolation (evidence-record.md).
Cleanup: body disconnected/closed, staged mobs killed, lane removed, mirror stopped via RCON and verified down (as found at session start).
Paperwork still owed: full evidence write-up + records deposit of this session (filed as follow-on drop).
