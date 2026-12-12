# Session-4 probe verdicts — deposit record (Dec 11, 2026)

Task: FO-DROP-1797027662673 (records-deposit follow-on of FO-DROP-1797024473074)
Origin evidence: session4-44of48/evidence-record.md (also session4-44of48/minimal-evidence.md)

What was deposited:
- session4-44of48/verdicts/ — MV5.json (Full, 3/3, round 11, witness-seg-r11.log,
  judged 2026-12-11T22:20:21Z, score_after=Full; sha256
  a7a1eb7b4855c5ceeaf070642e7a261edb9b14794de6b07655e6d5e757d8ecb8, byte-identical
  to the shared verdicts dir copy and to updated-verdicts-47of48/verdicts/MV5.json).
- session4-44of48/ — this session's drivers (driver9.py, driver10.py, driver11.py,
  driver13.py, driver14.py), witness segments (witness-seg-r9/r10/r11/r12/r13/r14.log),
  full witness logs (witness-full-r9..r14.log), witness baseline line counts
  (witness-baseline*.txt), run logs (run-round9-14.log), client launch logs,
  forwarding logs + ts_forward.py, evidence-record.md, minimal-evidence.md, PROGRESS.md.

Labelling: final conversion round for CB3 + MV5 on the MIRROR,
IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891,
judged with runner/run_probe.py against fresh witness segments only.
MV5 converted to Full (round 11, 3/3 PASS, SWIM then MOVE_DISTANCE in every window) —
cumulative 44 Full / 4 Partial of 48 at this session's close, superseding the
session3-43of48/ state (43 Full) for MV5.
CB3 — NOT converted in this session (honest Partial): five rounds run (9/10/11/13/14);
pillar moved x=3 -> x=4 eliminated the STONE-clip failure; best clean round 11 had
standard 3/3 but detail_rule 2/3, so CB3 stayed Partial. Diagnosis (reach-edge crit
swing, ~3.07-block eye distance, tick-level variance) is in
session4-44of48/evidence-record.md.

Deposit-time state note (honest): the shared source verdicts directory
(work-FO-DROP-1796998384872/verdicts/) is a live, mixed-generation directory.
This session's CB3 Partial verdict file (written from the round-11 segment) was
overwritten by later lanes before this deposit ran — first at 2026-12-11T22:32:52Z
(Full, task FO-DROP-1797007025614; copy in second-real-judging/verdicts/ and
updated-verdicts-47of48/verdicts/) and again at 23:02:40Z (Full, round 16,
task FO-DROP-1797027662672, the current shared-dir file) — so it is NOT included
here; re-creating it would fabricate evidence. Its origin state (Partial,
standard 3/3, detail_rule 2/3 in round 11) is documented in
session4-44of48/evidence-record.md, and its current Full verdicts stand in the
later deposits named above. MV5.json was verified still at its origin state
before copying. This is a historical-state deposit: the package's current tally
remains per UPDATED-VERDICTS-RECORD.md (updated-verdicts-47of48/, 47 Full /
1 Partial), which is not superseded by this record.
