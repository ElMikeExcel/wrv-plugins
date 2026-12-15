# Session-12 MV4 real session — full evidence write-up + deposit record (Dec 12, 2026)

Task: FO-DROP-1797061003076 (paperwork follow-on of FO-DROP-1797060041086, filed as drop-1797061003076)
Origin evidence: session12-mv4-real/evidence-record.md (also session12-mv4-real/minimal-evidence.md, PROGRESS.md)

## What the origin session proved

FO-DROP-1797060041086 ran MV4 as a real body session (not the runner-judged
route used by session 9) against IrisWitness 1.1.0 on the staging mirror:

- Build under test: IrisWitness-1.1.0.jar, sha256
  01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06
  (12,382 B; mirror plugins hash verified on the PC this run; RCON read-back
  "IrisWitness version 1.1.0"). Mirror only — the live server was untouched.
- Rig: mirror C:\Users\MikeExcel\wrv-testserver\server (Paper 26.3-273,
  already running at run start, 0 players), ExcelTestMode v6, IrisBody client
  on the VM via the tailscale forwarders, body joined as MikeExcel.
- Result: MV4 REAL SESSION 3 of 3 PASS — witness.log lines 9735-9780,
  ticks 310806-311272. In every run JUMP precedes CLIMB in order, with
  JUMP->CLIMB deltas of 5, 7, and 11 ticks (runs 1/2/3 respectively) — far
  inside the 60-second limit, which was not a factor. Extra JUMP and
  MOVE_DISTANCE events appear in every window and do not stop MV4 under the
  standard in-order rule.
- Per-run witness detail (from the deposited segment):
  - Run 1: MARK START tick 310806; JUMP 310832 and 310837; CLIMB (block=LADDER) 310837; MARK END 310938.
  - Run 2: MARK START tick 310980; JUMP 310997 and 311004; CLIMB (block=LADDER) 311004; MARK END 311120.
  - Run 3: MARK START tick 311157; JUMP 311168 and 311179; CLIMB (block=LADDER) 311179; the deposited segment ends at line 9780 (tick 311272) before run 3's MARK END line.
- Driver-side confirmation (session4.log): all 3 runs reached the ladder
  target (x=5.5, z=5.5, distance 0.0125) and climbed — run 1 to y~109.0,
  run 3 to y~109.2 (run 2's post-climb position y~101.7 reflects the fall
  recorded in the witness segment as DAMAGE_TAKEN cause=FALL amount=0.00).
  Note: session4.log's final line reads "MV4 SESSION3 COMPLETE" — that is the
  v4 driver's own print label (mv4_session4.py), recorded verbatim.
- MV4 now counts toward the body tally: it was the last witness-blocked
  Partial, because IrisWitness 1.0.0 (d51e672a) had no JUMP emitter; the
  1.1.0 @EventHandler onJump(PlayerJumpEvent) handler is what this session
  exercised. The climb event name is CLIMB — WitnessListener logs "CLIMB"
  when the feet block is LADDER/VINE/SCAFFOLDING; "LADDER" is the block
  value, not the event name.
- Duet desk guesses resolved by the origin session: Duet's
  build_and_check.sh path/package guesses do not match the real project
  (real: com.excelmc.iriswitness, Paper API 1.21.4, JDK 25 javac
  --release 21); equivalent checks re-run on the real jar all PASS
  (plugin.yml version 1.1.0; JUMP/CLIMB strings in WitnessListener.class).

## The two staging fixes (G7 driver record)

1. close_screen before any body keys: the v1 run produced zero movement
   because the join "Server Menu" ContainerScreen was open — BodyCore
   suppresses ALL keys while a screen is open (the NPC1 lesson). The v4
   driver calls close_screen after take_control, again after stage_world,
   and before every run. Any future G7/body driver must do the same.
2. ladder[facing=west] for the x=6 support wall in stage_world: the
   stage_world ladder placed as ladder[facing=east] on the support at x=6
   presents its panel to the west and blocks entry at x=4.7 (feet block
   x=4), so CLIMB never fires (v2/v3: JUMP fired, CLIMB never did). The v4
   driver re-places the ladder column (y 101-107 at x=5, z=5) as
   ladder[facing=west] — the player enters the ladder block (x=5.51) and
   CLIMB fires in all 3 runs. G7 staging must use facing=west for this wall.

## What was deposited (this task, FO-DROP-1797061003076)

session12-mv4-real/ — byte-identical copies (cmp-verified this run, 14/14)
of the origin work dir files: PROGRESS.md, evidence-record.md,
minimal-evidence.md, diag.py, mv4_session.py, mv4_session2.py,
mv4_session3.py, mv4_session4.py (v4 is the deciding driver),
session.log-session4.log, client-launch.log, client-launch2.log; plus
witness-seg-mv4-real.log — witness.log lines 9735-9780 extracted verbatim
(46 lines, ticks 310806-311272). The full origin witness.log (600,538 B)
stays in the origin work dir; its sha256 is
bc0bf6524b97539632e212aef0882ea53f216996f572320a551bf53a1da8690e.

Deposited file hashes (sha256):
- PROGRESS.md 9eecc43184bbc8c83fec0eec85a8a0c66e90c07c11d07b0e5844bc4f15369f19
- client-launch.log bacaf061c110250192ee9566a92b663333a082163f572eefe9248b0648163044
- client-launch2.log 25324d12f4eac7c7617abbf5a058c0cbb0b2a64d2f61a1f1b15504708fcd92f5
- diag.py 79cc7eecb55997992c0728c1319756d0c103dbc091471a7b9f8e16e9c8a2c8d8
- evidence-record.md 04f0aa0057cbbf32900fededce8bea32e59e8515a44c2bbc7af3c0d3876f5805
- minimal-evidence.md f68f12297cbc569645f020b77eb6f504c29e0dc3e0cfe1ec96ddda6c27edb1fe
- mv4_session.py 6afe22e810f33ad02e42615d2b443803e10881012a1814cdb9836e85200e5226
- mv4_session2.py 1ad71e5eef34c670291d06eb5eac6c909d56c3930b2a8aa98d479533bebd8ac5
- mv4_session3.py ac9a4eced5ea9bf8679ea3e65be3198c8db2cb7a71a3a4c38f560eb227813fd2
- mv4_session4.py 5b8ce434224e2f5a06c59a83bb68ebe45162cee2d0609ea0a3ee058e3c3b85b1
- session.log 0220f32c85fa853b3bf3dcdb17489ea3fb011893f3297ada160d4ffcd9c3dba6
- session2.log da4c39df9b97ab131d60901e11412c97b64c4e6f471ae9ec31b2424eeb466375
- session3.log 64632d9dc0251bbb374d380d03821907369f73d167f6e61eb7a2b118b5ffb180
- session4.log 0794198ce998d8d81c500f3b33b7e4944d735192d89496815e09a92408b17f73
- witness-seg-mv4-real.log b322e207b9cf28183c516470063285dfcfec773a713bbf6b86a1e484d313c961

This session is distinct from session 9's MV4 conversion
(SESSION9-MV4-RECORD.md, runner-judged, witness tick 3658+): session 12 is
an independent real-session re-proof of MV4 on the same 1.1.0 build, with
its own drivers and witness segment. Neither record rewrites the other.

The GitHub re-deposit of the refreshed package rides the Homebase
native-git lane as a separate follow-on, per package precedent (the VM
lane cannot do GitHub writes).
