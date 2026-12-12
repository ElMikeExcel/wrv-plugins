# PROGRESS FO-DROP-1797024473074 attempt 1 gen=1
Task: SESSION final conversion round for CB3 + MV5 on the MIRROR, IrisWitness d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891.
Already banked (predecessor FO-DROP-1797021053479, same build): CB3 2/3 clean runs round 7 (detail_rule PASS on both passing runs; run 3 crit swing clicked pillar STONE); MV5 2/3 in two clean rounds (r6, r7; SWIM fired pre-window each failure). Nothing banked for THIS task yet — both probes need a fresh 3/3 clean round here.
Fixes carried in (per task NOTE):
- CB3: keep round-7 sprint leg + 3-block-pillar crit leg; move pillar 1 block farther from zombie (x=3 -> x=4, tp 4.5,104,0.5); swing gated on fall_distance>0.2 AND player pos.x <= 3.0 (west of the pillar, zombie within reach) so the falling swing ray cannot clip pillar stone.
- MV5: natural lake west of platform (shore -22.5,63,17.5); prep drop lands on verified dry ground (poll state until on_ground at shore), hold position 2s before MARK START so SWIM transitions inside the window; in-window step north into lake -> SWIM, swim east -> MOVE_DISTANCE (round-7 action unchanged).
- [x] Stage 0: mirror up (schtasks restart), jar sha verify on mirror, forwarders up, body rejoin as MikeExcel, witness baseline
- [x] Stage 1: driver9 round (CB3 + MV5 x3 each), fresh witness segment
- [x] Stage 2: judge with run_probe.py, bank LEG lines, verdicts for converted probes
- [x] Stage 3: if a probe still <3/3 and time/budget allows, one adjusted retry round; else honest Partial + follow-on drop
- [x] Stage 4: cleanup (body close, mirror stop via RCON + verify), minimal evidence, follow-on drops for paperwork/still-Partial, seal, poke
Gotchas: move duration_ms race — use hold+sleep+stop only. Witness lastLoggedPos anchor not moved by teleports — anchor-sync walks in prep. Round 8 of predecessor was contaminated (body client SIGKILL/rejoin) and does not count.
