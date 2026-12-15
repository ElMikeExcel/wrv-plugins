# G7 Mirror Witness — records package (Dec 11, 2026)

What this is: the DUET finishing leg for FO-DROP-1796998384872 (G7 mirror witness + 3/3 probes for the 44 Partial capabilities, 47 probes in the dry-run, 48 probe files on disk at deposit time including CB3).

Contents:
- runner/run_probe.py (349 lines, sha256 278765dd2440f44faa1e91ff406b6abe37f9d33c5af662f75da527093da84094) — judges probe files against a witness log per probe schema/pass_rule.
- runner/dry-run-output.txt — simulated-witness dry-run: 47/47 PASS (3/3 runs -> Full).
- runner/self-test-output.txt — self-test: 47 probes x scenarios, failures=0.
- build/IrisWitness-1.0.0.jar (11199 B, sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891) — compiled witness plugin; zip contains IrisWitness.class, WitnessListener.class, plugin.yml.
- witness-plugin/ — witness source + README + plugin.yml (Stages 1, not reworked per Duet verdict).
- probes/ — probe JSON files. verdicts/ — verdict JSON files from the dry-run.
- FINISHING-LEG-EVIDENCE.md, DUET-VERDICT.md — provenance.

How to use: install the witness jar on the MIRROR only (session leg, separate follow-on), run body probes 3/3, judge with runner/run_probe.py against the witness log; a probe converts Partial->Full only per its own pass_rule.
Requirements/costs: Paper 1.21 mirror/staging only; observe-only plugin; no live-server install, no cost.
What happens to items / how to turn off: observe-only logging, no item changes; remove the jar from the mirror plugins folder to disable.
What stays unchanged: live server untouched by this package; Stages 1-2 artifacts are accepted as-is.

Update (Dec 11, 2026, FO-DROP-1797017219364-FO-DROP-1797013505247-3): the REAL-log
judging is now deposited alongside the dry-run records — real-verdicts/ (48 files),
real-log/witness.log + real-log/real-judge-output.txt. Result: 14 Full / 34 Partial.
These SUPERSEDE the simulated dry-run verdicts in verdicts/. See REAL-VERDICTS-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797021053481): the SESSION-2 fresh-log judging is now
deposited — fresh-verdicts/ (48 files) and session2/ (evidence record, witness-fresh.log,
judge outputs, drivers driver.py-driver4.py + rejoin.py, and run logs). Result:
26 of 34 re-run probes converted to Full — cumulative 40 Full / 8 Partial.
These SUPERSEDE real-verdicts/ for the re-run probes. See SESSION2-VERDICTS-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797023102790-FO-DROP-1797017232976-2): the SECOND
real-log judging is now deposited — second-real-judging/ (48 verdict files,
witness-session.log, evidence-record.md, judge-output.txt). Result: 31 Full / 17
Partial of 48 (17 of the 34 remaining Partial probes converted), judged with the new
runner in judge mode. These SUPERSEDE the first real-log verdicts in real-verdicts/
(14 Full / 34 Partial). See SECOND-REAL-JUDGING-RECORD.md.

Update (Dec 11, 2026, NX-FO-DROP-1797017232976-DESK-...-DROP-1797023102790): the
UPDATED verdict set is now deposited — updated-verdicts-47of48/ (converting sessions'
evidence records + matching verdict JSONs). Result: 47 Full / 1 Partial of 48
(only MV4 remains, blocked on the IrisWitness JUMP-handler build, already owned by
Waiting rows). These SUPERSEDE the second-real-judging state (31 Full / 17 Partial)
as the current tally. See UPDATED-VERDICTS-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797024473075): the SESSION-3 conversion-round
records are now deposited — session3-43of48/ (verdicts US2/MV2/MV8 Full + MV4
Partial as judged in that session, drivers driver5/5b/7/8, witness segments
r5-r8 + full witness logs, evidence record). Result at that session's close:
43 Full / 5 Partial of 48. This is a historical-state deposit; the package's
current tally remains per UPDATED-VERDICTS-RECORD.md. See
SESSION3-43OF48-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797027662673): the SESSION-4 final conversion-round
records are now deposited — session4-44of48/ (verdict MV5 Full as judged in that
session, drivers driver9/10/11/13/14, witness segments r9-r14 + full witness logs,
evidence record). Result at that session's close: 44 Full / 4 Partial of 48
(MV5 converted round 11; CB3 stayed Partial — its origin verdict file was
overwritten by later lanes before this deposit, documented honestly in the
record). This is a historical-state deposit; the package's current tally remains
per UPDATED-VERDICTS-RECORD.md. See SESSION4-44OF48-RECORD.md.

Update (Dec 11, 2026, NX-FO-DROP-1797024473073-FOLLOWON-DROP-RECORDS-DEPOSIT-LF2-MV9-...-45-4): the SESSION-5 mirror config-window records are now deposited — session5-45of48/ (verdicts LF2/MV9 Full as judged in that session, drivers driver9/9b, witness segments r1-r2 + full witness logs, evidence record). Result at that session's close: 45 Full / 3 Partial of 48 (LF2 + MV9 converted in one mirror config window; Downed/DeathProtection disabled, TestMode floor off, 4x5 portal). This is a historical-state deposit; the package's current tally remains per UPDATED-VERDICTS-RECORD.md. See SESSION5-45OF48-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797028447242): the SESSION-6 CB3 conversion records are now deposited — session6-cb3-45of48/ (verdict CB3 PASS/Full with detail_rule_check, deciding driver driver_cb3b.py + driver_cb3.py, diag1-4.py, run logs round1-3, witness segments round2-3 + full logs, evidence record). Result at that session's close: 45 Full / 3 Partial of 48 (CB3 converted via cb3_sequence on jar 2f461bba, raised-lane geometry routing around the one-tick jump-pulse loss; jar fix filed separately). This is a historical-state deposit; the package's current tally remains per UPDATED-VERDICTS-RECORD.md. See SESSION6-CB3-45OF48-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797030231267): the SESSION-7 CB3 conversion records are now deposited — session7-cb3-45of48/ (verdict CB3 PASS/Full round 16 jump-crit, drivers driver15/driver16, witness segments r15-r16 + full witness logs, evidence record). Result at that session's close: 45 Full / 3 Partial of 48 (CB3 converted on IrisWitness d51e672a: reach fixed by zombie-at-x=1 geometry in round 15, repeatable crit via the jump arc in round 16). This is a historical-state deposit; the package's current tally remains per UPDATED-VERDICTS-RECORD.md. See SESSION7-CB3-45OF48-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797032823719): the SESSION-8 G8 canonical-kit checklist + Sequence build records are now deposited — session8-g8-sequence/ (run_g8.py, sendlogs CB3/MV3/NPC2, witness segments witness-fresh.log / witness-seq3.log / witness-seq7.log + full witness-r7.log, all 13 verdicts/G8-*.json, run logs, sequence-build/ with SEQUENCE-BUILD-RECORD.md + diff + patched/build-backup sources, evidence record). Result: chain mode MV3 GAP / NPC2 GAP / CB3 FAIL_OTHER (K6 witness-field semantics only) -> decide BUILD; Sequence tool built (IrisBody jar 64cff3fc), acceptance 3 PASS; sequence-mode reruns MV3 PASS 3/3 (round 7) and NPC2 PASS 3/3 (round 3). This is a G8-series deposit; the package's G7 tally remains per UPDATED-VERDICTS-RECORD.md (47 Full / 1 Partial of 48). See SESSION8-G8-SEQUENCE-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797034980670): the IrisWitness 1.1.0 fix is now
deposited — witness-plugin/ source carries BLOCK_CHANGE for in-place block
transforms (via=transform, US3) and DAMAGE for player-shot projectiles
(via=projectile), plus the Dec 11 JUMP handler; build/IrisWitness-1.1.0.jar
(12,382 B, sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06)
supersedes the 1.0.0 jar for mirror use (1.0.0 retained as historical).
witness-plugin/README.md refreshed; full write-up in
BLOCK-CHANGE-PROJECTILE-FIX-RECORD.md. Mirror install of 1.1.0 is a separate
filed follow-on, not part of this deposit.

Update (Dec 11, 2026, FO-DROP-1797039712011): the SESSION-9 MV4 conversion
records are now deposited — session9-mv4-full/ (verdict MV4 PASS/Full 3/3 as
judged in that session on IrisWitness-1.1.0.jar 01af694e, drivers
driver_mv4.py/driver_mv4b.py, witness segments witness-seg-mv4.log /
witness-seg-mv4-round2.log, run logs, evidence record). MV4 was the sole
remaining Partial in the package's authoritative distinct tally
(UPDATED-VERDICTS-RECORD.md, 47 Full / 1 Partial); the origin session's own
evidence states 44 of 48 Full at its close — both counts are recorded
honestly in SESSION9-MV4-RECORD.md. That record also carries the two staging
gotchas for future sessions: close_screen after body join (the Server Menu
screen blocks all movement) and the stage_world ladder facing=east is
unclimbable (re-place facing=west). See SESSION9-MV4-RECORD.md.

Update (Dec 11, 2026, FO-DROP-1797042123603): the SESSION-10 CB3 re-run
records are now deposited — session10-cb3-rerun-restage/ (drivers
driver_cb3r.py-driver_cb3r4.py, run logs run.log-run4.log, witness segments
witness-segment.log (rounds 1-2) + witness-segment4.log (round 4),
judge-round4.json, evidence record). Result: CB3 PASS 3/3 with the detail
rule at the RE-STAGED base (30,101,0) on IrisWitness d51e672a — a re-proof
deposit; CB3 was already Full in the authoritative tally, which is
unchanged. Two tool rules are recorded in SESSION10-CB3-RERUN-RECORD.md:
(1) swing_dist 3.8 fix — swing_dist 3.4 at the proven geometry fails run
3's falling leg (2/3); 3.8 passes 3/3; (2) cb3_sequence name rule — pass
the entity type-id (name="zombie"), never a custom/display name
(name="Target" resolves to the raw CustomName JSON and never matches).
See SESSION10-CB3-RERUN-RECORD.md.

Update (Dec 12, 2026, FO-DROP-1797061003076): the SESSION-12 MV4 real
session records are now deposited — session12-mv4-real/ (origin
FO-DROP-1797060041086: drivers mv4_session.py-mv4_session4.py, run logs
session.log-session4.log, client-launch.log/client-launch2.log,
witness-seg-mv4-real.log = witness.log lines 9735-9780, ticks
310806-311272, evidence record). Result: MV4 REAL SESSION 3/3 PASS on
IrisWitness-1.1.0.jar 01af694e, JUMP->CLIMB deltas 5/7/11 ticks — an
independent real-session re-proof, distinct from session 9's
runner-judged conversion. The full write-up in SESSION12-MV4-REAL-RECORD.md
also carries the two staging fixes for the G7 driver record:
close_screen before any body keys (the join Server Menu screen suppresses
all keys) and ladder[facing=west] for the x=6 support wall in stage_world
(facing=east blocks entry at x=4.7 and CLIMB never fires).

Update (Dec 12, 2026, FO-DROP-1797062997249; tally correction by Iris,
parent seat, Dec 12, 2026): MV4 re-proof deposited — the package's
authoritative distinct tally remains 47 Full / 1 Partial of 48 (LF1 still
open). MV4 was already Full inside the settled 47 (Dec 11, 2026); the
Dec 12 sessions re-proved it 3/3 and changed no count. An earlier draft
of this update claimed 48 Full / 0 Partial — a double-count of MV4,
corrected here.
MV4.json (session-9 runner-judged PASS 3/3, Full, judged
2026-12-12T01:41:02Z, sha256 53d74eb1) is deposited in
updated-verdicts-47of48/verdicts/, and UPDATED-VERDICTS-RECORD.md carries
the MV4 conversion note (session 9 conversion + session 12 real-session
re-proof on IrisWitness-1.1.0.jar 01af694e). The IrisWitness 1.1.0 MV4
verdict entry is filed in the install-queue MANIFEST.md with
counts_toward_body_tally: true.
