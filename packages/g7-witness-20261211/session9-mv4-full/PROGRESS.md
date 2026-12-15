# PROGRESS FO-DROP-1797037026074 attempt 1 gen=1
Task: MV4 conversion re-run on staging mirror, IrisWitness-1.1.0.jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06, JUMP then CLIMB 3/3, update verdicts/MV4.json
- [x] Stage 0: session reset, PC quiet check (no visible windows, mirror 0 players), mirror up, install 1.1.0 jar on mirror (old d51e backed up .bak-d51e-20261211), hash verified on mirror, restart, IrisWitness v1.1.0 enabling in console, body rejoin. Sibling jar 2dfbd5e4 = 731B stub, superseded — 01af694e is newest valid JUMP jar.
- [x] Stage 1: JUMP verified — witness.log JUMP lines tick=3658+ on build 01af694e (interactive test) and in every round-2 window.
- [x] Stage 2: MV4 driver round 2 (driver_mv4b.py) JUMP then CLIMB x3. Round 1 failed: Server Menu screen blocked movement + stage_world ladder facing=east unclimbable (collides x=4.7). Fixes: close_screen; staging ladder re-placed facing=west on same support.
- [x] Stage 3: judged run_probe.py — MV4 PASS 3/3, verdicts/MV4.json updated (score_after Full). Cumulative 44/48 Full. LEG lines in evidence-record.md.
- [x] Stage 4: cleanup (body client closed exit 143, mirror stopped + RCON verified down, live server untouched), minimal evidence, follow-on drop for records deposit, seal, poke
Gotchas: (1) body join leaves Server Menu screen open — close_screen before any movement; (2) stage_world ladder orientation facing=east with support at x=6 can never be climbed — re-place facing=west in staging.
