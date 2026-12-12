# Evidence record FO-DROP-1797024473074 (final conversion round: CB3 + MV5)
Build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (re-verified on the mirror this session via PC Get-FileHash: D51E672A... matches)
Method: mirror restarted via schtasks WRV-G7-Mirror-1797013295532; body joined as MikeExcel de-opped; fresh witness.log segments only (baselines 6002 / 6099 / 6259 / 6341 / 6381 / 6406 lines; segments witness-seg-r9/r10/r11/r12/r14.log in this work dir), judged with runner/run_probe.py; verdict files written in work-FO-DROP-1796998384872/verdicts/ from the deciding segment (round 11 for both probes).
Carried in: CB3 2/3 clean runs (round 7 predecessor, detail_rule PASS on both passing runs); MV5 2/3 in two clean rounds. Cumulative before this session: 43 of 48 probes Full.

LEG converted-Full proven on build d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 at 2026-12-11T22:24:00Z — MV5 3/3 PASS (round 11, witness-seg-r11.log; SWIM then MOVE_DISTANCE in every window). Verdict written (MV5.json score_after=Full).
Cumulative score after this session: 44 of 48 probes Full (43 prior + MV5).

MV5 route that converted (rounds 9-11): round 9's y90 shore drop splashdown fired SWIM pre-window 3/3. Round 10: teleport straight to a standing spot in the shallows (water is 1-deep over a y62 bed west of the platform — verified by execute-if-block scans: y63 = water at z12-21, y62 = bed), stability-polled settle + 2s hold: runs 1-2 PASS, run 3 lost SWIM 16 ticks pre-window (zombie hit during prep at the shore). Round 11 (driver11): + zombie clear around the lake in prep, double-place settle: 3/3 PASS.

CB3 — NOT converted (honest Partial). Five rounds run (drivers driver9/10/11/13/14 in this work dir):
- Prescribed fix applied: pillar moved 1 block farther from the zombie (x=3 -> x=4, still 3 high, tp 4.5,104,0.5); no STONE click in any round after the move (round-7 run-3 failure mode eliminated).
- Round 9 (swing gate fd>0.2 + x<=3.0): standard 3/3, detail_rule 1/3 (crit=true only run 1, fd 2.11; fd 1.15/1.59 crit=false).
- Round 10 (gate fd>1.7 + x<=3.3): standard 3/3, detail_rule 0/3.
- Round 11 (gate fd>0.35 + x<=3.4, swing at fd 0.46 / y103.5 / x3.18): standard 3/3, detail_rule 2/3 (DAMAGE#2 8.86 crit=true runs 1-2; run 3 crit=false). Best clean round; verdict written from this segment.
- Round 12 (same geometry, CB3 only): runs 2-3 detail PASS; run 1 crit swing whiffed entirely (no DAMAGE#2, no INTERACT).
- Round 13 (gate x<=2.9): CONTAMINATED — body client had been SIGKILLed (exit -9, same incident shape as predecessor round 8) and on rejoin a "Server Menu" ContainerScreen was open, blocking the action; discarded, not counted.
- Round 14 (driver11 geometry + close_screen guards, CB3 only): run 3 detail PASS, run 2 crit=false, run 1 crit swing whiffed (gate never fired).
Diagnosis for the next attempt: the crit swing sits at the edge of the 3.0-block entity reach (eye-to-zombie-hitbox ~3.07 at the fd>0.35/x<=3.4 swing point) — outcomes cycle whiff / non-crit / crit on tick-level variance the state()-poll loop (~0.3-0.5s per call) cannot tighten. Detail-passing crit runs banked this session: r11 runs 1-2, r12 runs 2-3, r14 run 3 (5 of 9 clean runs with the final geometry). Next-round levers (filed as follow-on): swing from a closer arc (pillar x=4 but zombie 1 block east at x=1, or player approach along the pillar's z-edge to shorten eye distance), or a faster state poll (smaller entity_radius) so the swing fires at a repeatable point; keep the pillar at x=4 (STONE-clip fix proven).

Incidents: body client SIGKILLed once mid-session (exit -9, after round 12); relaunched detached (start_new_session) and rejoined cleanly; round 13 discarded for the open Server Menu screen, close_screen guards added in driver14.
Cleanup: body client closed, mirror stopped via RCON (verified RCON dead, as found at session start); mirror config/jars never modified; live server (25510) never touched.
