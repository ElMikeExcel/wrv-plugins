# Full evidence write-up — MV4 conversion session (IrisWitness 1.1.0)

Task: NX-FO-DROP-1797060041086-DESK-FULL-EVIDENCE-WRITE-UP-GITHUB-RECORDS-DEPOSIT-FOR-MV4-CONVERSION-SESSION
Parent session task: FO-DROP-1797060041086 (sealed done, gen 1, 2026-12-12T07:36:56Z)
Follow-on drop: drop-1797061003076 (created 2026-12-12T07:36:43Z)
Date of session: 2026-12-12 (America/Chicago early morning; logs in UTC)

## Verdict

MV4 REAL SESSION: 3 of 3 PASS on IrisWitness-1.1.0, jar sha256
01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 (12,382 B).
MV4 was the last witness-blocked Partial: IrisWitness 1.0.0 (d51e672a) had no
JUMP emitter, so the JUMP -> CLIMB sequence could never be observed. With the
1.1.0 JUMP handler proven in a real mirror session, MV4 counts toward the body
tally as Full (the tally/verdict-set update itself is the sibling follow-on
drop-1797061003073, not this task).

## Build under test

- IrisWitness-1.1.0.jar, sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06.
- Built by FO-DROP-1797028168654 attempt 5 against the real project:
  com.excelmc.iriswitness, Paper API 1.21.4, JDK 25 javac --release 21.
- Equivalent checks re-run on the real jar in the parent session: plugin.yml
  version 1.1.0 PASS; @EventHandler onJump(PlayerJumpEvent) present in source;
  PlayerJumpEvent / JUMP / CLIMB strings present in WitnessListener.class PASS.
- Mirror install verified: jar present in the mirror plugins folder with the
  matching hash (PC read-back) and RCON reported "IrisWitness version 1.1.0".
  Installed 2026-12-12T03:32:27Z via failsafe packet
  2026-12-11-iriswitness-1.1.0 (mirror/staging only; the live server was
  untouched).

## Rig

Mirror C:\Users\MikeExcel\wrv-testserver\server (Paper 26.3-273, already
running at session start, 0 players), ExcelTestMode v6, IrisBody client on the
VM via tailscale forwarders. Driver: mv4_session4.py (the v4 driver in this
deposit), built on the G7 driver (heal_tp, look, stage_world, mark, rc).

## Duet guesses resolved at desk (from the parent session)

- Climb event name is CLIMB: WitnessListener logs "CLIMB" when the feet block
  is LADDER / VINE / SCAFFOLDING. The event name is NOT "LADDER" — LADDER is
  the block value carried on the CLIMB line.
- Duet's build_and_check.sh layout guesses do not match the real project
  (script expects com/minecraftwrv/iriswitness + lib/paper-api-1.21.1; real:
  com.excelmc.iriswitness + Paper API 1.21.4). Desk proof was 11/11 regardless;
  the session used the already-built real jar.
- The 60-second window limit was not a factor: real JUMP -> CLIMB deltas were
  5, 7, and 11 ticks (under 1 second each).
- Loose order: extra JUMP / MOVE_DISTANCE events appear in every real window
  and do not stop MV4 under the standard in-order judging rule.

## Session rounds (what failed before it passed)

- v1 (mv4_session.py / session.log): zero movement. On join, a "Server Menu"
  ContainerScreen was open; BodyCore suppresses ALL keys while a screen is
  open (the NPC1 lesson). Fix: close_screen before driving.
- v2/v3 (mv4_session2.py, mv4_session3.py / session2.log, session3.log):
  JUMP fired — the new 1.1.0 handler was proven — but CLIMB never fired. The
  G7 stage_world ladder[facing=east] on the support block at x=6 presents its
  panel to the west and blocks entry at x=4.7; the player's feet block stayed
  x=4, so the feet-block CLIMB check never triggered.
- v4 (mv4_session4.py / session4.log): PASS 3/3. Two staging fixes, both now
  part of the G7 driver record:
  1. close_screen first (and again after staging) — the join Server Menu
     suppresses every body key until closed.
  2. ladder[facing=west] on the x=6 support wall (setblock 5 <y> 5
     minecraft:ladder[facing=west] for y=101..107) — the player can enter the
     ladder block at x=5.5, the feet block becomes LADDER, and CLIMB fires.
  Driver flow per run: heal_tp(3,101,5) BEFORE the mark, look at the wall,
  polled forward+jump (JUMP lands in-window), move_to into the ladder column
  (5.5, 5.5), polled forward+jump to climb.

## Primary evidence (witness segment)

witness.log lines 9735-9781 (deposited here as witness-seg-mv4.log; full
witness.log sha256 bc0bf6524b97539632e212aef0882ea53f216996f572320a551bf53a1da8690e):

- Run 1: MARK START tick 310806; JUMP 310832, JUMP 310837, CLIMB (block=LADDER)
  310837 — JUMP -> CLIMB delta 5 ticks; MARK END 310938. Player climbed to
  y ~109 (session4.log run 1 after-climb pos (8.04, 109.00, 5.5)).
- Run 2: MARK START tick 310980; JUMP 310997, JUMP 311004, CLIMB 311004 —
  delta 7 ticks; MARK END 311120.
- Run 3: MARK START tick 311157; JUMP 311168, JUMP 311179, CLIMB 311179 —
  delta 11 ticks; MARK END 311272.

All three runs entered the ladder column at x=5.51 (session4.log) and climbed.
Judged with the standard in-order rule: JUMP precedes CLIMB inside every
marked window — 3 of 3 PASS.

## Legs banked by the parent session (evidence-record.md)

- build-jar-verified, mirror-install-verified, MV4-run1, MV4-run2, MV4-run3 —
  all on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06.

## Deposit

- Canonical: embodiment-design-20261208/body/proof-mv4-conversion/ — this
  write-up, the parent session PROGRESS.md, minimal-evidence.md,
  evidence-record.md, drivers mv4_session.py through mv4_session4.py,
  diag.py, session.log through session4.log, client-launch.log,
  client-launch2.log, and witness-seg-mv4.log (47 lines, ticks 310806-311272).
  The full 600,538-byte witness.log is NOT copied; its sha256 is recorded
  above and the segment carries every judged line.
- Records deposit: irisbody-records-deposit-20261209/irisbody-records-20261208/
  proof-mv4-conversion/ (16 files) — byte-identical copy, plus
  REFRESH-20261212-MV4CONVERSION.md at the package root; FILE-LIST.txt and
  SHA256SUMS regenerated and verified.
- GitHub: filed as a follow-on drop for the Homebase native-git lane (the
  only authorized GitHub write route), carrying this package refresh.

No installs, no live-server writes, no sends in Mike's name, no AI
attribution in any deposited file.
