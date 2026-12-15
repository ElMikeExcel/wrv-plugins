# Session-3 probe verdicts — deposit record (Dec 11, 2026)

Task: FO-DROP-1797024473075 (records-deposit follow-on of FO-DROP-1797021053479)
Origin evidence: session3-43of48/evidence-record.md (also session3-43of48/minimal-evidence.md)

What was deposited:
- session3-43of48/verdicts/ — the surviving verdict JSONs judged in the origin
  session from its own witness segments: US2.json (Full, 3/3, round 5,
  witness-seg-r5.log, judged 2026-12-11T21:15:44Z), MV2.json (Full, 3/3, round 6,
  witness-seg-r6.log, judged 21:20:51Z), MV8.json (Full, 3/3, round 6,
  witness-seg-r6.log, judged 21:20:51Z), MV4.json (Partial, 0/3, round 5 segment,
  judged 21:15:44Z — JUMP has no handler in IrisWitness 1.0.0).
- session3-43of48/ — this session's drivers (driver5.py, driver5b.py, driver7.py,
  driver8.py), witness segments (witness-seg-r5/r6/r7/r8.log), full witness logs
  (witness-full-r5/r6/r7/r8.log + witness-full-r8base.log), witness baseline line
  counts (witness-baseline*.txt), run logs (run-round5-8.log), client launch logs,
  evidence-record.md, minimal-evidence.md, PROGRESS.md.

Labelling: conversion round for the 8 remaining Partial probes on the MIRROR,
IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891,
judged with runner/run_probe.py against fresh witness segments only.
3 of 8 converted to Full (US2, MV2, MV8) — cumulative 43 Full / 5 Partial of 48,
superseding the session2/ state (40 Full / 8 Partial) for those probes.
Still Partial at origin-session close (5): CB3 (2/3 clean round 7, detail_rule PASS
on both passing runs), MV5 (2/3 in two clean rounds; SWIM lands pre-window),
MV4 (JUMP handler gap — build owned by FO-DROP-1797021053480), LF2 + MV9
(mirror config window never opened this session; routes diagnosed in
evidence-record.md).

Deposit-time state note (honest): the shared source verdicts directory
(work-FO-DROP-1796998384872/verdicts/) is a live, mixed-generation directory.
The origin session's CB3 and MV5 verdict files were overwritten by later lanes
(CB3 Full judged 22:32Z, MV5 Full judged 22:20Z) before this deposit ran, so they
are NOT included here — re-creating them would fabricate evidence. Their origin
state (Partial, 2/3) is documented in session3-43of48/evidence-record.md, and
their current Full verdicts stand in later deposits. Likewise this is a
historical-state deposit: the package's current tally remains per
UPDATED-VERDICTS-RECORD.md (updated-verdicts-47of48/), which is not superseded
by this record.
