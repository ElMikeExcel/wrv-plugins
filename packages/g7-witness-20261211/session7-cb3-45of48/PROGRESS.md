# PROGRESS FO-DROP-1797027662672 attempt 1 gen=1
Task: SESSION CB3 conversion attempt with reach-geometry fix on MIRROR, IrisWitness d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891.
Already banked (predecessors, same build): CB3 2/3 clean rounds (best r11/r12 of FO-DROP-1797024473074, detail_rule PASS on 5 of 9 clean runs); MV5 converted Full (44/48). Nothing banked for THIS task yet — CB3 needs one fresh 3/3 clean round here.
Fix (per NOTE): keep pillar x=4 (STONE-clip fix proven); move tank zombie 1 block east (x=0 -> x=1) to shorten eye-to-hitbox from ~3.07 to ~2.1; faster state poll (entity_radius 4, 0.02s loop) for repeatable swing point; gate fd>0.35 + x<=3.4 unchanged.
- [x] Stage 0: session reset — mirror up (schtasks restart), jar sha verify, forwarders check, body join as MikeExcel de-opped, witness baseline
- [x] Stage 1: driver15 round(s) CB3 x3 with zombie-at-x=1 geometry
- [x] Stage 2: judge with run_probe.py, bank LEG lines, verdict if converted
- [x] Stage 3: if still <3/3 and budget allows, one adjusted retry (z-edge approach); else honest Partial + follow-on
- [x] Stage 4: cleanup (body close, mirror stop via RCON + verify), minimal evidence, follow-on drops, seal, poke
Gotchas: state() default entity_radius=20 is the slow poll; use radius 4 in crit loop. Round 13 predecessor contaminated by open Server Menu screen — close_screen guards in driver.
Outcome: r15 (prescribed levers) detail 1/3 — reach fixed (no whiffs) but walk-off crit still cycled. r16 jump-crit variant (zombie x=1, pillar x=4, gate fd>0.5): detail_rule PASS 3/3, CB3 CONVERTED Full. Cumulative 45/48.
