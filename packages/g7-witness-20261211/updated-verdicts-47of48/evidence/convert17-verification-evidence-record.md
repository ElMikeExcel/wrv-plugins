# Evidence record NX-FO-DROP-1797017232976-SESSION-SESSION-CONVERT-THE-17-STILL-PARTIAL-PROBES-ON-THE-MIRROR-DROP-1797023102788
Build: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (all cited sessions)

## Latest-dated verification (2026-12-11, this run)
Original 17 from FO-DROP-1797017232976 snapshot: BK1 CB1 CB2 CB3 ENT2 LF1 LF2 LK3 MV1 MV2 MV4 MV5 MV9 NPC1 TM3 US2 US3
Converted Full (16):
- BK1 CB1 CB2 ENT2 LF1 LK3 MV1 NPC1 TM3 US3 — FO-DROP-1797017219361-FO-DROP-1797013505247-1 (Done, 2026-12-11T20:58Z)
- MV2 US2 (also MV8) — FO-DROP-1797021053479 (Done, 2026-12-11T21:19-21:26Z); cumulative then 43/48
- LF2 3/3 + MV9 3/3 — FO-DROP-1797024473073 (Done, evidence 2026-12-11T21:58Z/22:01Z, mirror config window, jars restored, mirror stopped)
- MV5 3/3 round 11 — FO-DROP-1797024473074 (Done, evidence 2026-12-11T22:24Z)
- CB3 3/3 detail_rule PASS (DAMAGE#2 crit=true x3, round 3 cb3_sequence, raised-lane geometry) — FO-DROP-1797024807030-CB3PROOF (Done, evidence 2026-12-11T22:45-22:49Z)
Remaining Partial (1): MV4 only.
Note on cumulative counts in cited records (44/45/48) — they were written by parallel lanes from stale baselines; the distinct-probe tally above is the authoritative count for this task's 17: 16 converted, 1 remaining.

## MV4 — already owned, not runnable on current build
MV4 pass_rule requires a JUMP witness event; IrisWitness d51e672a has no JUMP handler, so MV4 cannot pass on this build (proven 0/9 in origin evidence).
Existing owners verified in fleet-ledger.json this run (all Waiting):
- FO-DROP-1797021053480 — BUILD: IrisWitness JUMP event handler (MV4 gap)
- NX-FO-DROP-1797021053479-BUILD-MV4-CONVERSION-AFTER-IRISWITNESS-JUMP-HANDLER-BUILD-EXISTING-TASK-FO-DROP-17970210 — MV4 conversion after that build
Also active: FO-DROP-1797025274144 (Doing) — consolidated IrisWitness re-run session currently on the mirror (canary LEG banked 2026-12-11T23:12Z); this lane did not open a competing session.

## Action taken
No mirror session run by this lane: 16/17 already Full, MV4 is build-blocked and owned, and a consolidated session is already Doing. No new follow-on drops filed — every owed next step already exists as a named Waiting row. Mirror and live server untouched by this lane.
