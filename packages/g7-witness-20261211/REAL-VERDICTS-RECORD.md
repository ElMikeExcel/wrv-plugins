# REAL probe verdicts — deposit record (Dec 11, 2026)

Task: FO-DROP-1797017219364-FO-DROP-1797013505247-3 (follow-on of FO-DROP-1797013505247)
Origin evidence: work-FO-DROP-1797013505247/evidence-record.md (copy: real-log/origin-evidence-record.md)

What was deposited, alongside the earlier dry-run records in this package:
- real-verdicts/ — 48 verdict JSON files copied from work-FO-DROP-1796998384872/verdicts/
- real-log/witness.log — the REAL mirror witness log (2137 lines, 2 sessions; sha256 b5c0bd36abdffcbe80b2c2dc676cfcdcda7b4b5d47c86734548b1ae9052af586)
- real-log/real-judge-output.txt — run_probe.py --all output against that real log (339 lines; sha256 22ca2d2c7d1eb50d8704ab17108f0eb456c7ebd55960b5006127c3cd5b390b01)
- real-log/origin-evidence-record.md — the origin task's evidence record

Labelling: these are the REAL-log judging results and they SUPERSEDE the simulated
dry-run verdicts in verdicts/ (48 files, all "Full" against a simulated log).
Real-log result per the origin evidence record: 14 Full / 34 Partial of 48.
Full (14): CH1 CH2 ENT1 INV1 LK1 LK2 MV3 NPC2 NPC4 ST1 TM1 TM4 VIS1 VIS2.
Partial (34): BK1 CB1 CB2 CB3 CB4 CB5 ENT2 GUI1 GUI2 GUI3 GUI4 GUI5 GUI8 INV2 INV3
INV6 LF1 LF2 LF4 LK3 MV1 MV2 MV4 MV5 MV8 MV9 NPC1 NPC3 TM2 TM3 US1 US2 US3 VIS7.
Note on CB3: real-judge-output.txt shows CB3 PASS 3/3 under the standard rule, but it
FAILS its detail_rule (second DAMAGE crit=false in every run), so its verdict was
corrected to Partial — that correction is why the count is 14 Full, not 15.

Deposit-time state note (honest): the source verdicts directory is a live working
directory. The 14 Full files in real-verdicts/ are byte-identical to the origin
judging. Files for a number of Partial probes were re-judged in place by later
rerun tasks after the origin judging (mtimes 2026-12-11T21:03-21:22Z, newer runner
format with overall_verdict/score_after fields) and are deposited exactly as found
at deposit time; real-judge-output.txt + the origin evidence record above remain
the primary proof of the original 14 Full / 34 Partial real-log result.
