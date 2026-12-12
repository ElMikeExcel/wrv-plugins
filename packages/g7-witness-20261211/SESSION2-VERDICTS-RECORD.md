# Session-2 probe verdicts — deposit record (Dec 11, 2026)

Task: FO-DROP-1797021053481 (paperwork follow-on of FO-DROP-1797017219361-FO-DROP-1797013505247-1)
Origin evidence: session2/evidence-record.md (also session2/minimal-evidence.md)

What was deposited, alongside the earlier dry-run and real-log records in this package:
- fresh-verdicts/ — 48 verdict JSON files copied exactly as found from
  work-FO-DROP-1796998384872/verdicts/ at deposit time.
- session2/ — this session's records: evidence-record.md, minimal-evidence.md,
  witness-fresh.log (1903 lines, sha256 a76c1fc3a68d5a922cee0f92bd83c17ed9945e00955ff6b0359bcf419ff98d91),
  judge-output-final2.txt (281 lines, sha256 c9a56508fc6cd6d82a891593965589939194a75bb52e83f7d360bd0ab99d4ffd),
  judge-output.txt + judge-output-final.txt (earlier judge rounds),
  driver.py, driver2.py, driver3.py, driver4.py, rejoin.py, waitjoin.py, ts_forward.py,
  and the run logs (run-*.log, client-launch*.log, client-rejoin-*.log, fwd-*.log, xvfb.log).

Labelling: these are the FRESH-log (session-2) judging results and they SUPERSEDE
the real-log verdicts in real-verdicts/ for the 34 re-run probes. Per the origin
evidence record, judged with runner/run_probe.py against the fresh witness.log
segment only, on IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891:
26 of 34 remaining Partial probes converted to Full — cumulative 40 Full / 8 Partial of 48.
Converted (26): BK1 CB1 CB2 CB4 CB5 ENT2 GUI1 GUI2 GUI3 GUI4 GUI5 GUI8 INV2 INV3
INV6 LF1 LF4 LK3 MV1 NPC1 NPC3 TM2 TM3 US1 US3 VIS7.
Prior Full (14, restored from this package and verified by the origin session):
CH1 CH2 ENT1 INV1 LK1 LK2 MV3 NPC2 NPC4 ST1 TM1 TM4 VIS1 VIS2.
Still Partial (8): CB3 (sprint-knockback leg unreliable; crit=true produced),
LF2 (Downed/DeathProtection stack blocks DEATH event), MV2 MV5 MV8
(MOVE_DISTANCE threshold vs window), MV4 (IrisWitness has no JUMP handler — build gap),
MV9 (no EM teleporter staged; portal did not transport), US2 (CONSUME never fired).

Deposit-time state note (honest): the source verdicts directory is a live working
directory with mixed verdict formats (older Full files and newer runner-format
files); files are deposited exactly as found at deposit time. judge-output-final2.txt
+ session2/evidence-record.md are the primary proof of the 40/48 result.
