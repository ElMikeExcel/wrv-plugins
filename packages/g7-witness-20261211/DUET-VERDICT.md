# DUET-ROUTE VERDICT — FO-DROP-1796998384872 (G7 Mirror witness + 3/3 probe rerun for the 44 Partial capabilities) via FO-DROP-1797001798996
Date: 2026-12-11 (America/Chicago). Route: Duet escalation per task note + Mike Dec 11 priority rule. NO fourth fleet-worker generation was started for the origin task; this run inspected only.

## VERDICT: PARTIAL FINISH — Stages 1-2 are DONE and must NOT be reworked; Stages 3-4 are NOT done and go to DUET as a scoped finishing leg (not a re-run of the whole task).

## Why (independent verification this run, 2026-12-11 ~10:31 CT)
1. Origin PROGRESS.md is STALE: every stage box is unchecked, but the disk state in work-FO-DROP-1796998384872/ is ahead of it — the 3 cutoffs hit during/after banking, not before substance. Trust the disk, not the checkboxes.
2. Stage 1 (witness plugin) EXISTS and is substantive: witness-plugin/src/main/java/com/excelmc/iriswitness/IrisWitness.java (149 lines) + WitnessListener.java (258 lines, ~25 event handlers logging JOIN/MOVE_DISTANCE/SWIM/CLIMB/SNEAK/SPRINT/INTERACT/INVENTORY_CLICK/PICKUP/DROP/etc. via plugin.log), plugin.yml (IrisWitness 1.0.0, api 1.21, observe-only), README.md (31 lines). NOT yet compiled to a jar and NOT yet installed anywhere — that belongs to the Stage 4 session leg, not this desk verdict.
3. Stage 2 (probe files) EXISTS and validates: 47 probe JSON files in probes/ (MV1 MV2 MV3 MV4 MV5 MV8 MV9, LK1-3, CB1 CB2 CB4 CB5, US1-3, BK1, INV1 INV2 INV3 INV6, GUI1-5 GUI8, NPC1-4, CH1 CH2, LF1 LF2 LF4, VIS1 VIS2 VIS7, ST1, ENT1 ENT2, TM1-4) — all 47 parse as valid JSON, zero bad files; schema per file: id/title/task/score_now/target/runs_required=3/time_limit_s/player_path_only/no_op/mirror_only/setup/body_steps/expected_witness/pass_rule/verdict_file. Coverage meets/exceeds the 44-Partial brief (47 files).
4. Stage 3 (runner) is MISSING: runner/ directory is EMPTY — no run_probe.py, no simulated-witness dry-run of the matching/verdict logic. This is real unfinished substance, not a close-out cutoff.
5. Stage 4 NOT filed: no session follow-on (mirror install of witness jar + body 3/3 runs) was filed by the origin attempts.
6. Honest-conversion caveat from the origin inspect-first note stands: only the 16 no-build lines (MV1 MV2 MV9 LK1 US3 INV2 INV6 GUI1 GUI8 NPC1 NPC2 NPC4 CH1 TM2 VIS1 ENT1) plus staging-proven lines can convert to Full on the first mirror pass; the rest convert as their sibling gap builds (G1/G2/G4/G5, escalated/fenced) land, using these same probe files as acceptance.

## Recommendation to parent seat / Duet
- Do NOT re-run or rework Stages 1-2; the witness source and 47 probes are the accepted artifacts.
- DUET finishing leg (filed as a follow-on drop from this run): (a) write runner/run_probe.py per the probe schema + a simulated-witness dry-run proving the matching/verdict logic on desk; (b) compile the witness jar (Paper 1.21) or hand the compile to the session leg with the source as-is; (c) file the session follow-on: mirror install of the witness jar + body session running the probes 3/3, converting Partials per each probe's pass_rule; (d) paperwork (records deposit) after.
- Close THIS escalation row (FO-DROP-1797001798996) Done on this verdict; the origin row's remaining substance lives in the Duet finishing leg, not in any new fleet generation.
