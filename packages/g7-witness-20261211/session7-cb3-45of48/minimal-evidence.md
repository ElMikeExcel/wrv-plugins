# Minimal evidence FO-DROP-1797027662672
Task: SESSION CB3 conversion attempt with reach-geometry fix on the MIRROR with IrisWitness d51e672a — CB3 stood at 2/3 clean rounds.
Build: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (re-verified on mirror this session via certutil -hashfile).
Applied: mirror restarted (schtasks WRV-G7-Mirror-1797013295532), body joined as MikeExcel de-opped; 2 driver rounds (driver15/driver16 in this work dir), CB3 x3 each, fresh witness segments judged with run_probe.py + detail_rule session-leg verification.
Result: CB3 CONVERTED to Full — round 16 (jump-crit variant: tank zombie 1 block east at x=1 per the prescribed lever, pillar x=4 kept, jump on leaving pillar, gate fd>0.5 + x<=3.4, fast poll entity_radius 4): standard rule PASS 3/3 AND detail_rule PASS 3/3 (DAMAGE#2 8.86 crit=true all runs; DAMAGE#1 after SPRINT_ON, no intervening SPRINT_OFF). Round 15 (prescribed levers alone, walk-off) reached detail 1/3 — reach fixed (zero whiffs) but walk-off crit still cycled; the jump arc is the repeatable crit. Cumulative 45 of 48 probes Full.
Legs banked: LEG converted-Full in evidence-record.md (this dir) on build d51e672a at 2026-12-11T23:02:49Z.
Verdict: CB3.json score_after=Full written in this dir's verdicts/ and in work-FO-DROP-1796998384872/verdicts/.
Paperwork still owed: records deposit of this session's drivers/segments/evidence into the g7-witness records package (filed as follow-on drop).
Cleanup: body closed, mirror stopped via RCON + verified dead, mirror config/jars never modified, live server (25510) never touched.
