# G7 GRADE — FO-DROP-1796998384872 attempt 4 (gen 7), 2026-12-15

Task: G7 Mirror witness + 3/3 probe rerun for the 44 Partial capabilities
Inspect-first finding: the rerun substance was already banked by the Dec 13-14, 2026 parent-seat rerun in ~/workspace/g7-rerun-20261213/ (BANK.log + 45 verdict JSONs + witness-segment.log). Verified this run: 45/45 verdict files present and parse, tally matches BANK.log exactly. No cold rerun repeated (bank-each-leg: legs verify on the same build).

Build hashes under test (Dec 13 rerun):
- IrisBody jar accepted: c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2 (JAR-CALL.md, parent-seat call)
- witness-segment.log sha256: 67a9b9b776999110172da65bf28ca8b2c18f2580e17684b8275f0c2db4d41e8f
- run-driver.py sha256: 308b5c028a4381b8eccebbd10197d92c53316e8e01bacf6f5aa5844a55f67d15
- Runner: v2 (run_probe.py judge mode)

GRADE: 12 of 45 probes PASS 3/3 (convert Partial -> Full); 33 FAIL (stay Partial).
PASS (3/3): ST1 INV1 ENT1 VIS2 LK1 INV2 INV3 BK1 NPC2 MV8 LK2 TM1
FAIL: VIS1(0/3) CH2(0/3) NPC4(0/3) CH1(0/3) MV1(2/3) MV2(1/3) MV3(0/3) US1(1/3) TM2(1/3) GUI1(2/3) GUI2(2/3) GUI3(1/3) GUI4(1/3) GUI5(0/3) GUI8(0/3) CB1(0/3) CB2(0/3) TM3(0/3) ENT2(0/3) NPC1(0/3) INV6(0/3) MV4(0/3) MV5(0/3) US3(1/3) CB5(0/3) LK3(0/3) US2(0/3) CB4(0/3) VIS7(0/3) LF2(0/3) TM4(0/3) MV9(0/3) NPC3(0/3)
LF1/LF4 excluded from the 45 per fleet record (separate leg); CB3 excluded (own crit-leg track).
Evidence: ~/workspace/g7-rerun-20261213/BANK.log, verdicts/, witness-segment.log, evidence/*.log per probe.
LEG grade-tally proven on build c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2 at 2026-12-15T08:03:00Z
