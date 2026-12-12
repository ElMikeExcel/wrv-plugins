# PROGRESS FO-DROP-1797021053479 attempt 1 gen=1
Task: conversion round for 8 remaining Partial probes (CB3 LF2 MV2 MV4 MV5 MV8 MV9 US2), mirror, IrisWitness d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891.
Banked already (predecessor FO-DROP-1797017219361): 40/48 Full. These 8 Partial with diagnosed blockers. Nothing banked for THIS task yet.
Diagnoses carried in:
- MV2/MV5/MV8: witness lastLoggedPos anchor NOT moved by teleports (source-verified WitnessListener.onMove) -> stale anchor fires MOVE_DISTANCE BEFORE SPRINT_ON/SWIM/INTERACT_BLOCK, breaking order. Fix: pre-window anchor-sync walk ending <2 blocks from action start.
- MV9: mirror server.properties allow-nether=false (found in /tmp/g7-server.properties) + predecessor portal frame was 3x4 obsidian (interior 1x2, cannot light; vanilla min interior 2x3). Fix: mirror-only allow-nether=true + proper 4x5 frame, in a separate config window.
- LF2: ExcelDowned + ExcelDeathProtection intercept death. Fix: mirror-only jar-disable for the LF2 window, lethal fall = real PlayerDeathEvent; restore after.
- US2: eat never completed or consume blocked; add in-window diagnostics (hunger + held item + bread count before/after).
- CB3: sprint leg 1/6; longer run-up, attack while sprint keys still held, NoAI target, repeat swing.
- MV4: JUMP has NO handler in witness build d51e672a (source-verified); conversion requires the new build carried by FO-DROP-1797021053480 (Waiting). Run CLIMB leg for the record; MV4 stays Partial on this build honestly.
- [ ] Stage 0: mirror up (restart via schtasks if down), jar sha verify, body rejoin, witness baseline copy
- [ ] Stage 1: driver5 round A (standard config): MV2 MV5 MV8 US2 CB3 MV4 x3 each, fresh segment
- [ ] Stage 2: judge round A, bank LEG lines
- [ ] Stage 3: mirror config window (allow-nether=true, Downed/DeathProtection jars disabled), run LF2 + MV9 x3, judge, bank
- [ ] Stage 4: restore mirror config/jars, cleanup (body close, mirror stop), minimal evidence, follow-on drops for still-Partial, seal, poke
- [x] Stage 1: Round A (driver5/5b/7): US2 Full 3/3 (r5), MV2 Full 3/3 (r6), MV8 Full 3/3 (r6); CB3 2/3 + detail_rule PASS on passing runs (r7); MV5 2/3 in two clean rounds (r6/r7); MV4 0/3 (JUMP gap, build row FO-DROP-1797021053480 carries it)
- [ ] Stage 3 (LF2/MV9 config window): NOT RUN — session time out after body-client kill/rejoin incident; route fully diagnosed (allow-nether=false confirmed; Downed/DeathProtection jar-disable) and filed as follow-on drop-1797024473073
- [x] Stage 4: cleanup (body closed, mirror stopped+verified, config untouched), evidence + minimal evidence written, 3 follow-on drops filed (config-window session, CB3/MV5 final round, records deposit), sealing
