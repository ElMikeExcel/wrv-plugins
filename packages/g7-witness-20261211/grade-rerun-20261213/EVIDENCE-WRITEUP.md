# G7 Rerun Grade — Full Evidence Write-Up and Capability-Tally Conversion

Task: FO-DROP-1797321710982 (paperwork follow-on for FO-DROP-1796998384872, G7 Mirror witness + 3/3 probe rerun)
Date: 2026-12-15
Sources (read and verified firsthand this run):
- Grade: ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1796998384872/GRADE-ATTEMPT4.md
- Rerun bank: ~/workspace/g7-rerun-20261213/ (BANK.log, verdicts/, evidence/, witness-segment.log, JAR-CALL.md, PROBES.txt, run-driver.py)

## What the rerun proved

The Dec 13-14, 2026 parent-seat rerun ran all 45 probes x 3 runs on the mirror with the IrisBody jar accepted by the parent seat in JAR-CALL.md:
- IrisBody jar (accepted): c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2
  - Accepted under the verdict's own fallback rule: BodyCore.class contains `swap_hands` and `sequence_start`, Sequence classes present; this is the pinned stock build proven 7 of 7 in the Dec 12, 2026 G1 click-types session. The older verdict-time hash e490f658... was NOT restored and no jar was swapped.
- witness-segment.log sha256: 67a9b9b776999110172da65bf28ca8b2c18f2580e17684b8275f0c2db4d41e8f (re-verified this run)
- run-driver.py sha256: 308b5c028a4381b8eccebbd10197d92c53316e8e01bacf6f5aa5844a55f67d15 (re-verified this run)
- Runner: v2 (run_probe.py judge mode). Pass rule per verdict: all expected witness events appear, in order, between the run's MARK START and MARK END lines, in 3 of 3 runs.
- BANK.log sha256: cff29506f195820942f2e753bb614d474261fb1f6e7a48e1d62b9123ced241d2

## Verification performed for this paperwork (2026-12-15)

Programmatic check over ~/workspace/g7-rerun-20261213/verdicts/*.json:
- 45/45 verdict files present.
- Each of the 12 PASS probes below: overall_verdict = PASS, summary passes = 3 of 3 runs, score_now = Partial, score_after = Full. Result: VERIFY_OK.
- Remaining 33 verdicts: overall_verdict != PASS (stay Partial), matching BANK.log and GRADE-ATTEMPT4.md exactly.

## Capability-tally conversion — APPLIED

The following 12 capabilities convert Partial -> Full (PASS 3/3):

| Probe | Capability (verdict title) | Runs | Conversion |
|---|---|---|---|
| ST1 | Read health/hunger/saturation/XP/pos/facing/world/mode (server is judge) | 3/3 PASS | Partial -> Full |
| INV1 | Read inventory/armor/offhand (server copy is judge) | 3/3 PASS | Partial -> Full |
| ENT1 | See nearby mobs/players as a player would | 3/3 PASS | Partial -> Full |
| VIS2 | Describe scene in step with state (structured state is judge) | 3/3 PASS | Partial -> Full |
| LK1 | Look at an angle, block or point | 3/3 PASS | Partial -> Full |
| INV2 | Pick a hotbar slot | 3/3 PASS | Partial -> Full |
| INV3 | Bring a named item to hand | 3/3 PASS | Partial -> Full |
| BK1 | Break a block with the right hold time | 3/3 PASS | Partial -> Full |
| NPC2 | Advance dialog with a sneak tap | 3/3 PASS | Partial -> Full |
| MV8 | Walk a path through doors and terrain | 3/3 PASS | Partial -> Full |
| LK2 | Keep crosshair on a moving mob | 3/3 PASS | Partial -> Full |
| TM1 | Hold an input for an exact time | 3/3 PASS | Partial -> Full |

Tally effect within the 45-probe grade universe: Full +12 (these 12), Partial -12. No other capability changes state in this conversion. This conversion record is the tally application for the G7 grade; the underlying per-probe verdict JSONs already carry score_after = Full for each of the 12.

## Stay Partial (33 FAIL — no conversion)

VIS1 (0/3), CH2 (0/3), NPC4 (0/3), CH1 (0/3), MV1 (2/3), MV2 (1/3), MV3 (0/3), US1 (1/3), TM2 (1/3), GUI1 (2/3), GUI2 (2/3), GUI3 (1/3), GUI4 (1/3), GUI5 (0/3), GUI8 (0/3), CB1 (0/3), CB2 (0/3), TM3 (0/3), ENT2 (0/3), NPC1 (0/3), INV6 (0/3), MV4 (0/3), MV5 (0/3), US3 (1/3), CB5 (0/3), LK3 (0/3), US2 (0/3), CB4 (0/3), VIS7 (0/3), LF2 (0/3), TM4 (0/3), MV9 (0/3), NPC3 (0/3).
A FAIL here means the 3/3 standard was not met on this build; it is not a claim the capability is absent. Near misses MV1, GUI1, GUI2 at 2/3 are the closest to conversion on a future rerun.

## Exclusions — separate legs, NOT in the 45

- LF1 and LF4: excluded from the 45-probe grade per fleet record. They are a separate leg and are NOT converted, NOT failed, and NOT counted in the tally above. (LF2 was in the 45 and FAILed 0/3; it stays Partial and is distinct from the LF1/LF4 leg.)
- CB3: excluded, on its own crit-leg track.

## Records deposit

- Local records are complete and banked: GRADE-ATTEMPT4.md, this write-up, BANK.log, 45 verdict JSONs, per-probe evidence logs, and witness-segment.log at the paths above.
- GitHub deposit: the brief's hard limit is GitHub writes via Homebase native git only. This worker runs on the VM and has no Homebase native-git route in this run, so no GitHub deposit is claimed here. That leg is filed as a follow-on drop for a Homebase lane (see minimal evidence).

## Bottom line

GRADE stands as graded in GRADE-ATTEMPT4.md: 12 of 45 PASS 3/3 and convert Partial -> Full (ST1 INV1 ENT1 VIS2 LK1 INV2 INV3 BK1 NPC2 MV8 LK2 TM1); 33 stay Partial; LF1/LF4 are a separate leg excluded from the 45; CB3 is on its own track. Proven on IrisBody build c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2.
LEG grade-tally paperwork for FO-DROP-1797321710982 at 2026-12-15
