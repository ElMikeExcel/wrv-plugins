# Second real-log judging — deposit record (Dec 11, 2026)

Task: FO-DROP-1797023102790-FO-DROP-1797017232976-2 (paperwork follow-on of FO-DROP-1797017232976)
Origin evidence: second-real-judging/evidence-record.md (the session's own record, deposited verbatim)

What was deposited, alongside the earlier dry-run, real-log, and session-2 records in this package:
- second-real-judging/verdicts/ — 48 verdict JSON files copied from
  work-FO-DROP-1796998384872/verdicts/ at deposit time.
- second-real-judging/witness-session.log — the fresh witness segment from the origin
  session (967 lines, sha256 9289ced5855e0ce06682b28f039df7b5ff3ce4da37a6ab1a27d54cec0ebb360c).
- second-real-judging/evidence-record.md — the origin session's evidence record.
- second-real-judging/judge-output.txt — the origin session's judge output.

Labelling: this is the SECOND real-log judging — the 34 remaining Partial probes were
performed inside their MARK windows on the mirror and judged with the CURRENT
runner/run_probe.py in judge mode (the runner was replaced mid-session by a sibling
lane, landed 21:02Z; final verdicts are from the new runner, judge mode,
--player MikeExcel --runs 1..9 --write), on IrisWitness-1.0.0.jar sha256
d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891.
Result per the origin evidence record: 17 of the 34 re-run probes converted to Full —
cumulative 31 Full / 17 Partial of 48. This SUPERSEDES the first real-log state
deposited in real-verdicts/ (14 Full / 34 Partial).
Converted (17): CB4 CB5 GUI1 GUI2 GUI3 GUI4 GUI5 GUI8 INV2 INV3 INV6 LF4 MV8 NPC3 TM2 US1 VIS7.
Prior Full (14): CH1 CH2 ENT1 INV1 LK1 LK2 MV3 NPC2 NPC4 ST1 TM1 TM4 VIS1 VIS2.
Still Partial (17): BK1 CB1 CB2 CB3 ENT2 LF1 LF2 LK3 MV1 MV2 MV4 MV5 MV9 NPC1 TM3 US2 US3 —
per-probe diagnoses are banked in second-real-judging/evidence-record.md (CB3 detail_rule
FAIL 0/3 crit again, corrected to Partial in its verdict file; MV4 has no JUMP emitter in
the witness vocabulary; US3 BLOCK_CHANGE is place-only; LF1 join spans exceeded the 120s
window; LF2 fall drift; gated combat primitives unusable via TestMode v5).

Relationship to session2/: the session-2 fresh-log deposit (fresh-verdicts/ + session2/,
40 Full / 8 Partial) is a separate judging of a different session's log and is NOT
overwritten by this deposit; both records stand, each labelled with its own origin
session and judging basis. This deposit's labelling claim is only against the first
real-log state (14/34) named in its task.

Deposit-time state note (honest): the source verdicts directory is a live working
directory shared by sibling lanes; a few files (CB3, LF2, MV5, MV9) carry mtimes after
the origin session's 21:03-21:20Z judging because later lanes re-judged individual
probes into the same directory. Files are deposited exactly as found at deposit time;
second-real-judging/evidence-record.md + witness-session.log are the primary proof of
the 31/48 result.
