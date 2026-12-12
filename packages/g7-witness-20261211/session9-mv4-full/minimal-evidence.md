# Minimal evidence — FO-DROP-1797037026074
Task: SESSION MV4 conversion re-run on staging mirror with IrisWitness-1.1.0.jar.
Build: IrisWitness-1.1.0.jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 (newest valid JUMP-bearing jar; sibling 2dfbd5e4 is a 731B plugin.yml-only stub, superseded per its own row's evidence).
Applied: mirror (C:\Users\mikeexcel\wrv-testserver\server) stopped via RCON, old IrisWitness-1.0.0.jar d51e672a backed up to IrisWitness-1.0.0.jar.bak-d51e-20261211, 1.1.0.jar placed + Get-FileHash verified on mirror, mirror restarted via schtasks (console: IrisWitness v1.1.0 enabling), body rejoined as MikeExcel de-opped.
Legs banked (evidence-record.md in this work dir):
LEG JUMP-emission proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T01:47:00Z
LEG MV4-Full proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T01:49:00Z — MV4 3/3 PASS, JUMP then CLIMB in every window (witness-seg-mv4-round2.log, run_probe.py judge), verdicts/MV4.json in work-FO-DROP-1796998384872 updated to PASS / score_after Full. Cumulative 44 of 48 probes Full.
Root causes fixed en route: (1) Server Menu screen open at join blocks all body movement — close_screen after take_control and before every run; (2) stage_world ladder facing=east against support x=6 is unclimbable (player collides at x=4.7, never enters ladder block) — staging re-placed it facing=west on the same support, verified climb ~1.4 blocks/0.5s.
Cleanup: body client closed, mirror stopped + verified down via RCON, live server (25510) never touched, no sends/purchases.
Paperwork owed: records deposit of updated MV4 verdict + this session's drivers/segments/evidence (filed as follow-on drop).
