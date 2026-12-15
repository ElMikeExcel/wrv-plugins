# Session-8 G8 canonical-kit checklist + Sequence build — deposit record (Dec 11, 2026)

Task: FO-DROP-1797032823719 (records-deposit follow-on of FO-DROP-1797031125567)
Origin evidence: session8-g8-sequence/evidence-record.md (also session8-g8-sequence/minimal-evidence.md, PROGRESS.md)

## G8 scoreboard (this session)

Chain mode (canonical-kit checklist, witness build IrisWitness-1.0.0.jar
sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891):
- MV3: GAP
- NPC2: GAP
- CB3: FAIL_OTHER (all timing/aim checks PASS 3/3; only K6a/K6b fail —
  attack_cooldown is sampled post-swing at ~0.04 and can never reach the
  plan's 0.9 threshold; witness/plan semantics, filed as its own follow-on
  by the origin session)
- proof_check decide on the chain verdicts: BUILD

Sequence tool: BUILT — Sequence.java + BodyCore/IrisBodyMod/fabric.mod.json
patches per kit body/INTEGRATION.md, compiled clean against the real 26.3
client + Fabric lifecycle module; new IrisBody jar sha256
64cff3fc2cceedb975292b720e9f7a80637761a40e47d8c1623530293ff895a6.
Acceptance 3 PASS (2-tick sneak within ±1). See
session8-g8-sequence/sequence-build/SEQUENCE-BUILD-RECORD.md.

Sequence-mode reruns (INTEGRATION acceptance 4, same 64cff3fc build):
- MV3: PASS 3/3 (round 7 — verdicts/G8-MV3-seq7.json, sha256
  6ea2452a3604d93c258deb2cc41331244614f3924e88894c6480f63d3c53205b)
- NPC2: PASS 3/3 (round 3 — verdicts/G8-NPC2-seq3.json, sha256
  b44d018df6635aa5c5320036b43430c9d81fcbf9e5aabdab5bbcbe1cb858ff07)
- CB3: not rerun in sequence mode (its only failure is the K6 witness-field
  semantics above, not a body-timing issue). Post-build decide:
  NOT_DECIDED, why "CB3: FAIL_OTHER".

## What was deposited (session8-g8-sequence/)
- run_g8.py — the session's G8 runner/harness.
- sendlog-CB3.jsonl, sendlog-MV3.jsonl, sendlog-NPC2.jsonl — body send logs.
- Witness segments: witness-fresh.log (chain segment), witness-seq3.log
  (NPC2 sequence round 3), witness-seq7.log (MV3 sequence round 7 segment,
  25 lines) + witness-r7.log (the full round-7 witness log the segment was
  cut from, 8754 lines).
- verdicts/ — all 13 G8 verdicts: G8-MV3.json, G8-NPC2.json, G8-CB3.json
  (chain) and G8-MV3-seq.json … G8-MV3-seq7.json, G8-NPC2-seq.json …
  G8-NPC2-seq3.json (sequence rounds). Byte-identical to the origin
  session's verdicts (sha256 verified this run; deciding verdicts above).
- Run logs run-MV3.log, run-NPC2.log, run-CB3.log and the sequence run logs
  run-MV3-seq*.log / run-NPC2-seq*.log.
- sequence-build/ — SEQUENCE-BUILD-RECORD.md, sequence-build.diff
  (build-backup -> patched, 514 lines), patched/ sources (BodyCore.java,
  IrisBodyMod.java, Sequence.java, fabric.mod.json), build-backup/ sources.
- evidence-record.md, minimal-evidence.md, PROGRESS.md from the origin
  session.

## Deposit-time state notes (honest)
- This is a G8 deposit: the G8 verdicts are a separate canonical-kit
  checklist series and do NOT supersede the G7 tally in
  UPDATED-VERDICTS-RECORD.md (47 Full / 1 Partial of 48).
- The origin session's built jar (64cff3fc…) is no longer on disk — the body
  jar was rebuilt by a later lane (current sha256 95b4e417…, Dec 12 00:12
  CT). The BodyCore diff as-found also carries one jump-pulse hold hunk
  beyond the Sequence changes. Both facts are recorded in
  sequence-build/SEQUENCE-BUILD-RECORD.md.
- The GitHub re-deposit of the refreshed package rides the Homebase
  native-git lane as a filed follow-on (VM lane cannot do GitHub writes,
  per the G3 precedent).
