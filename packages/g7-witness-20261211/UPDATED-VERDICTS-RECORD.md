# Updated verdict set — deposit record (Dec 11, 2026)

Task: NX-FO-DROP-1797017232976-DESK-DESK-DEPOSIT-UPDATED-VERDICT-SET-INTO-G7-WITNESS-RECORDS-PACKAGE-DROP-1797023102790
(successor of FO-DROP-1797017232976 for goal FO-DROP-1797013505247; the drop-1797023102790
deposit itself was landed earlier the same day at 31 Full / 17 Partial — see
SECOND-REAL-JUDGING-RECORD.md. This deposit is the UPDATED set since that state.)

## Result: 47 Full / 1 Partial of 48 (settled Dec 11, 2026, reconciliation; MV4 re-proven Dec 12, 2026 — no tally change, see MV4 note below)

Distinct-probe tally, built from the converting sessions' own evidence records
(deposited under updated-verdicts-47of48/evidence/). Cumulative counts written inside
some parallel lanes' records (44/45) used stale baselines; the distinct tally below is
authoritative and is cross-checked by the convert-17 verification record
(16 of the 31-set's remaining 17 converted; MV4 only left).

Chain (all on IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891, mirror only):
- 14 Full — first real-log judging (real-verdicts/).
- +17 = 31 Full — second real-log judging (second-real-judging/).
- +9 more of that same 17 in the session-2 fresh-log session FO-DROP-1797017219361
  (BK1 CB1 CB2 ENT2 LF1 LK3 MV1 NPC1 TM3 US3 were in its 26 conversions, of which
  these 10 belong to the 31-set's remaining list; see its evidence record for the full 26).
- +MV2 +MV8 +US2 — FO-DROP-1797021053479 (rounds 5-8, 21:19-21:26Z).
- +LF2 +MV9 — FO-DROP-1797024473073 (mirror config window, 21:58-22:01Z; verdict JSONs deposited).
- +MV5 — FO-DROP-1797024473074 (round 11, 22:24Z).
- +CB3 — FO-DROP-1797024807030-CB3PROOF (round 3, detail_rule PASS 3/3, 22:45-22:49Z).

Full (47): BK1 CB1 CB2 CB3 CB4 CB5 CH1 CH2 ENT1 ENT2 GUI1 GUI2 GUI3 GUI4 GUI5 GUI8
INV1 INV2 INV3 INV6 LF2 LF4 LK1 LK2 LK3 MV1 MV2 MV3 MV4 MV5 MV8 MV9 NPC1 NPC2 NPC3
NPC4 ST1 TM1 TM2 TM3 TM4 US1 US2 US3 VIS1 VIS2 VIS7.
Still Partial (1): LF1 (join + accept resource pack — 1 clean pass of 3 banked; needs 2 more clean runs).

## MV4 re-proof note (Dec 12, 2026, FO-DROP-1797062997249; tally correction by Iris, parent seat, Dec 12, 2026)

MV4 was already Full inside the settled 47 (passed 3/3 on Dec 11, 2026, 8:51 PM CT
on IrisWitness 1.1.0, in the post-reconciliation conversion round). The Dec 12
sessions below are RE-PROOFS under Duet's stricter route; they do NOT change the
tally. An earlier draft of this note claimed MV4 "converted" on Dec 12 closing
the tally at 48 Full / 0 Partial — that double-counted MV4 and was wrong; the
settled tally stands at 47 Full / 1 Partial (LF1 open), per
~/workspace/proactivity/tally-reconciliation-20261211.md (final squaring).
- IrisWitness 1.1.0 (jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e06)
  added the @EventHandler onJump(PlayerJumpEvent) JUMP emitter that 1.0.0 lacked.
- Session 9 (FO-DROP-1797037026074): MV4 runner-judged PASS 3/3, score_after=Full,
  judged 2026-12-12T01:41:02Z, runner 1.1.0 — verdict deposited this run at
  updated-verdicts-47of48/verdicts/MV4.json (sha256
  53d74eb163f9f0d59daa3e203d993e322a8ba724a277e11a8851196640a45597, byte-identical
  to session9-mv4-full/verdicts/MV4.json). See SESSION9-MV4-RECORD.md.
- Session 12 (FO-DROP-1797060041086): independent real-session re-proof, MV4
  3/3 PASS, witness.log lines 9735-9780, JUMP->CLIMB deltas 5/7/11 ticks.
  See SESSION12-MV4-REAL-RECORD.md.
- The MANIFEST verdict entry is filed in ~/workspace/wrv-install-queue/MANIFEST.md
  ("FILED — IrisWitness 1.1.0 MV4 verdict entry", counts_toward_body_tally: true).
- The directory name updated-verdicts-47of48/ is kept as the historical deposit
  name; its verdicts/ set now carries the MV4.json conversion above.

## What was deposited
- updated-verdicts-47of48/evidence/ — the five converting sessions' evidence records
  plus the convert-17 verification record (primary proof of the 47/1 tally).
- updated-verdicts-47of48/verdicts/ — verdict JSONs whose score/judged_at match their
  converting session: LF2 + MV9 (from the config-window session's own verdicts dir),
  CB3, MV2, MV5, MV8, US2 (from the shared verdicts dir, Full at their session times).

Honest note: the shared working verdicts directory (work-FO-DROP-1796998384872/verdicts/)
is a MIXED-generation dir (e.g. BK1 still shows Partial from the 21:03Z judging even
though the session-2 session converted it Full) — it was NOT copied wholesale as the
updated set, because that would regress deposited verdicts. Per-session evidence
records are the primary proof; earlier deposits (real-verdicts/, session2/,
second-real-judging/) stand as the labelled history of each judging state.
