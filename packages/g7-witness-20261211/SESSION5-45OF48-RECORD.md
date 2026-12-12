# Session-5 probe verdicts — deposit record (Dec 11, 2026)

Task: NX-FO-DROP-1797024473073-FOLLOWON-DROP-RECORDS-DEPOSIT-LF2-MV9-VERDICTS-INTO-CANONICAL-G7-RECORDS-SCOREBOARD-45-4
(records-deposit follow-on of FO-DROP-1797024473073)
Origin evidence: session5-45of48/evidence-record.md (also session5-45of48/minimal-evidence.md)

What was deposited:
- session5-45of48/verdicts/ — LF2.json (Full, 3/3 PASS, round 1, witness-seg-r1.log,
  judged 2026-12-11T21:59:03Z, score_after=Full; sha256
  aaafd0fd4170a2373b0662cd37bae5c9346003c8bcd86959f8a4dc4e1baca8c0) and MV9.json
  (Full, 3/3 PASS, retry round, witness-seg-r2.log, judged 2026-12-11T22:00:40Z,
  score_after=Full; sha256 55f547d2a68df98caa0ce6b3ba5cb7385656e1bc7b3e7f8fffff5a4e9858b14c).
  Both byte-identical to the origin session's verdicts and to the copies already
  standing in updated-verdicts-47of48/verdicts/ (verified by cmp this run).
- session5-45of48/ — this session's drivers (driver9.py, driver9b.py), witness
  segments (witness-seg-r1/r2.log), full witness logs (witness-full-r1/r2.log),
  witness baseline line counts (witness-baseline-lines.txt,
  witness-baseline2-lines.txt), run logs (run-round1/2.log), client launch logs
  (client-launch.log, client-launch2.log, client-launch3.log), forwarding logs
  (fwd-game.log, fwd-rcon.log), xvfb.log, evidence-record.md, minimal-evidence.md,
  PROGRESS.md.

Labelling: ONE mirror config window for LF2 + MV9 on the MIRROR only,
IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891,
judged with runner/run_probe.py against fresh witness segments only.
Window: ExcelDowned-1.0.7.jar + ExcelDeathProtection-0.2.2.jar renamed .disabled,
ExcelTestMode for MikeExcel toggled OFF for the window (new co-blocker found:
2.0 HP floor), allow-nether already true as found (predecessor's false reading
corrected in the origin evidence); all restored at close, mirror stopped+verified.
LF2 converted (real deaths: DAMAGE_TAKEN then DEATH, 3/3) and MV9 converted
(proper 4x5 portal: INTERACT_BLOCK then WORLD_CHANGE to minecraft:the_nether, 3/3)
— cumulative 45 Full / 3 Partial of 48 at this session's close, superseding the
session3-43of48/ state (43 Full) for LF2 + MV9. Still Partial at origin-session
close (3): CB3, MV5, MV4 (carried by already-filed rows at that time).

Deposit-time state note (honest): LF2 + MV9 verdict JSONs and the origin
evidence record were already deposited in updated-verdicts-47of48/ by the later
UPDATED verdict-set deposit (byte-identical, cmp verified this run) — they were
NOT re-deposited there. This deposit adds the historical session folder, this
record, and the README paragraph for the 45/48 state, following the
session3-43of48 / session4-44of48 precedent. This is a historical-state deposit:
the package's current tally remains per UPDATED-VERDICTS-RECORD.md
(updated-verdicts-47of48/, 47 Full / 1 Partial), which is not superseded by
this record.
