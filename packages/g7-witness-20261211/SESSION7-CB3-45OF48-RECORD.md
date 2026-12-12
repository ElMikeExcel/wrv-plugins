# Session-7 CB3 conversion (round 16, jump-crit) — deposit record (Dec 11, 2026)

Task: FO-DROP-1797030231267 (records-deposit follow-on of FO-DROP-1797027662672)
Origin evidence: session7-cb3-45of48/evidence-record.md (also session7-cb3-45of48/minimal-evidence.md)

What was deposited:
- session7-cb3-45of48/verdicts/CB3.json — PASS / score_after=Full, round 16
  (jump-crit variant), judged 2026-12-11T23:02:40Z, runner 1.1.0; standard rule
  PASS 3/3 and detail_rule PASS 3/3 (per-run detail_rule=PASS in the verdict;
  DAMAGE#2 8.86 crit=true in all runs, DAMAGE#1 after SPRINT_ON with no
  intervening SPRINT_OFF); sha256
  e0a616218fdd9195c76b7a2c45e93a5e3d2d2a30dcf1ee0f70ab3964245eaa9d.
  Byte-identical to the origin session's verdict (sha256 verified this run).
  NOTE: it differs from the CB3.json standing in updated-verdicts-47of48/ —
  that copy came from a different CB3 proof session (the IrisBody-jar
  cb3_sequence session, deposited as session6); this deposit does NOT
  overwrite it.
- session7-cb3-45of48/ — drivers driver15.py + driver16.py, witness segments
  witness-seg-r15.log + witness-seg-r16.log (round 16 is the deciding
  segment), full witness logs witness-full-r15.log + witness-full-r16.log,
  run logs run-round15.log + run-round16.log, witness baseline line counts,
  evidence-record.md, minimal-evidence.md, PROGRESS.md.

Full evidence write-up: CB3 converted to Full on IrisWitness-1.0.0.jar
sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891
(re-verified on the mirror in the origin session). Round 15 (driver15,
prescribed levers: tank zombie 1 block east at x=1, pillar x=4 kept, faster
poll entity_radius 4, gate fd>0.35 + x<=3.4) fixed the reach — zero whiffs —
but the walk-off crit still cycled (detail_rule 1/3). Round 16 (driver16,
jump-crit variant: same geometry + jump on leaving the pillar, gate fd>0.5 +
x<=3.4) is the repeatable crit: DAMAGE#2 8.86 crit=true in all 3 runs.
Cumulative score at this session's close: 45 of 48 probes Full (CB3
converted).

Deposit-time state note (honest): this is a historical-state deposit,
following the session3/4/5/6 precedent. The package's current tally remains
per UPDATED-VERDICTS-RECORD.md (updated-verdicts-47of48/, 47 Full / 1
Partial), which this record does not supersede. The GitHub re-deposit of the
refreshed package rides the Homebase native-git lane as a filed follow-on
(VM lane cannot do GitHub writes, per the G3 precedent).

Addendum (completion pass, task NX-FO-DROP-1797027662672-DESK-DESK-RECORDS-DEPOSIT-FOR-CB3-CONVERSION-FO-DROP-1797027662672-VERDICT-DRIVERS-SEGME): client-launch.log from the origin session added to session7-cb3-45of48/ (sha256 40e51012b191e8d29d6b19d1f2b7d68958804dc363b6c55682a4dbacc4911102), SHA256SUMS + FILE-LIST refreshed, and a stray SHA256SUMS.tmp entry removed from SHA256SUMS so sha256sum -c runs clean. Origin witness-current.log / witness-current2.log were NOT deposited: they are baseline/intermediate duplicates (witness-current2.log is byte-identical to the deposited witness-full-r15.log; witness-current.log is the 7787-line pre-round baseline whose line count is already in witness-baseline-lines.txt). GitHub re-deposit of the refreshed package filed as a follow-on drop by the completion pass.
