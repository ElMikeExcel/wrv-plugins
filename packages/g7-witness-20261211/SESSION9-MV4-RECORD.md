# Session-9 MV4 conversion — deposit record (Dec 11, 2026)

Task: FO-DROP-1797039712011 (records-deposit follow-on of FO-DROP-1797037026074)
Origin evidence: session9-mv4-full/evidence-record.md (also session9-mv4-full/minimal-evidence.md, PROGRESS.md)

What was deposited:
- session9-mv4-full/verdicts/ — MV4.json (PASS, 3/3, score_after=Full, judged
  2026-12-12T01:41:02Z with runner/run_probe.py judge mode, runner_version 1.1.0,
  against witness-seg-mv4-round2.log: JUMP then CLIMB in every window;
  sha256 53d74eb163f9f0d59daa3e203d993e322a8ba724a277e11a8851196640a45597,
  byte-identical to the shared verdicts dir copy in
  work-FO-DROP-1796998384872/verdicts/, verified by cmp this run).
- session9-mv4-full/ — this session's drivers (driver_mv4.py — round 1,
  sha256 a28da5ba5ee9d4f992956f1f90d1d4c636682f1249a8417e7fc5066f23a6c04c;
  driver_mv4b.py — round 2, the deciding driver, sha256
  2976be1c66910f81566caca7f9aac538d3aebbe4f482b0ea69b342cfb45b1c69),
  witness segments (witness-seg-mv4-round2.log — the judged segment, sha256
  9f75d150b18dd4ff7a71c5ae84dc7068c14e8c1ae53d191e0a417f202ef7b2a1;
  witness-seg-mv4.log — round 1), run logs (run-mv4.log, run-mv4-round2.log),
  evidence-record.md, minimal-evidence.md, PROGRESS.md. All origin files
  byte-identical to work-FO-DROP-1797037026074/ via cmp this run.

Labelling: MV4 conversion re-run on the staging MIRROR,
IrisWitness-1.1.0.jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06
(old IrisWitness-1.0.0.jar d51e672a backed up on the mirror as
IrisWitness-1.0.0.jar.bak-d51e-20261211), body rejoined as MikeExcel de-opped.
MV4 converted to Full — JUMP emission proven for the first time on the mirror
(witness.log tick=3658+), then MV4 3/3 PASS in round 2.

## Two staging gotchas for future sessions (from the origin session)
1. close_screen after body join: the body join leaves the Server Menu screen
   open, and that screen blocks ALL body movement (round 1 produced 0 usable
   windows; state position never changed). Close the screen after
   take_control and before every run.
2. stage_world ladder facing=east is unclimbable: with the ladder facing=east
   against its support at x=6, the player collides at x=4.7 and can never
   enter the ladder block. Re-place the ladder in staging facing=west on the
   same support — verified climb ~1.4 blocks/0.5s.

## Tally note (honest)
- The origin session's own evidence states a cumulative 44 of 48 probes Full
  at its close. The package's authoritative distinct-probe tally in
  UPDATED-VERDICTS-RECORD.md (updated-verdicts-47of48/) stood at 47 Full /
  1 Partial, with MV4 as the sole remaining Partial; on that distinct tally,
  this MV4 PASS/Full conversion is the final outstanding G7 probe. The two
  counts use different baselines (the origin count is recorded verbatim in
  session9-mv4-full/evidence-record.md); this deposit does not rewrite either
  earlier record.
- The shared source verdicts directory (work-FO-DROP-1796998384872/verdicts/)
  remains a live, mixed-generation directory; only MV4.json was copied here,
  after verifying it still carried this session's judged state
  (PASS / Full, judged 2026-12-12T01:41:02Z).
- The GitHub re-deposit of the refreshed package rides the Homebase
  native-git lane as a separate follow-on, per package precedent (the VM
  lane cannot do GitHub writes).
