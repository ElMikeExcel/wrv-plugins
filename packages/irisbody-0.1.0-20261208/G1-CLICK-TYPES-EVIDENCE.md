# Full evidence write-up — G1 GUI click types staging proof (FO-DROP-1797004426284)

Paperwork task: NX-FO-DROP-1797004426284-DESK-DESK-PAPERWORK-FOR-G1-CLICK-TYPES-PROOF-FULL-EVIDENCE-WRITE-UP-IRISBODY-README-TOOL
Origin goal: FO-DROP-1797000236851 (kind desk) — G1 GUI click types, from P-DENFRY-CAPABILITY-AUDIT-20261208
Source proof task: FO-DROP-1797004426284 (Dec 11, 2026, staging Paper 26.3, 127.0.0.1:25711, offline BodyProof, creative)
Verdict: ALL 11 LEGS PASS on the rebuilt jar.

## Build under test
- Canonical tree: ~/workspace/embodiment-design-20261208/body
- BodyCore.java sha256 85194e0bb1619cbebc3b1c567e5baac1f0c8329daf75d579a3ea3019c623a77b at build time
- Rebuilt jar IrisBody-0.1.0.jar sha256 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d (build/build.sh; client/mods copy identical at proof time). This superseded stale jar 583d2042… which predated the click code.
- javap/strings on built BodyCore.class confirm QUICK_CRAFT drag sequence and throw_stack / pickup_all / quick_move dispatch strings. A later sibling rebuild (FO-DROP-1797004426283) re-confirmed all clickSlot paths in source 85194e0b…; the live build jar has since moved past 63b08c0b… — the PROOF verdict applies to 63b08c0b… only.
- Sidecar iris_body_mcp.py sha256 27adfa120d8fafa249f38c2fabc56068e2723a0bdfe42cea5ded99a0088b70e0 — click_slot tool forwards click_type/button/slots/drag_mode; schema documents all click types.

## Method
Live chest menu (63 slots) at 100,65,99 on the staging server; player staged at 100,65,101 (2 blocks south — 1-block staging was marginal for look_at/use, see gotchas); chest + hotbar/offhand staged via server console; every click driven ONLY through the MCP sidecar click_slot tool; every leg verified by reading container / carried stack / inventory back via get_state. Checklist was self-derived (one action per click_type) because no Duet verdict file exists in the workspace — only the pending brief ~/workspace/duet-conference-20261211-g1-click-types/BRIEF-TO-SEND.md. That limitation is stated, not hidden; a separate follow-on (FO-DROP-1797004426284's paperwork leg 2) folds in Duet's verdict when the parent seat's send returns.

## Leg-by-leg results (final run, 2026-12-11T16:36:26–16:38:12Z, proof-log.txt)
1. open_container PASS — use on chest, slot_count=63.
2. pickup PASS — slot 0 cobblestone 64 → carried; placed into slot 11 (64), carried empty.
3. right PASS — slot 1 cobblestone 64 split: carried 32, slot left 32.
4. shift PASS — slot 2 dirt 32 quick-moved out; player inventory dirt=32.
5. swap_number PASS — slot 3 stone 16 swapped with hotbar button 0: slot 3 = diamond 5 (staged hotbar content), hotbar0 = stone 16.
6. swap_offhand PASS — slot 4 sand 16 swapped with button 40: slot 4 = torch 7, offhand = sand 16.
7. clone PASS — slot 5 gravel 10, carried became full gravel 64 (creative CLONE), slot unchanged.
8. throw PASS — slot 6 oak_log 8 → 7 (one item thrown).
9. throw_stack PASS — slot 9 glass 12 → empty (whole stack thrown).
10. drag PASS — QUICK_CRAFT even over slots 30–32 from carried cobblestone 64: 21/21/21, carried 1 remaining.
11. double PASS (after correction, finish_double2.py 16:38:12Z) — carried cobblestone 10 → 50, both source stacks (slots 7 and 8, 20+20) emptied.

## The PICKUP_ALL finding (the proof's main lesson)
First two double attempts FAILED (16:36:50 and 16:37:58 in proof-log.txt): double-clicking an occupied matching slot gathered nothing. Root cause read from Minecraft 26.3 AbstractContainerMenu.clicked bytecode: PICKUP_ALL gathering runs only when the clicked slot is empty or not mayPickup — a real double-click picks the stack up on click 1, so the gather click must target the just-emptied slot while holding the stack. Corrected emulation (pickup, then double-click the emptied slot) passed immediately: carried 10 → 50. This precondition is now documented in the live README's G1 section and in the sidecar tool description.

## Gotchas from the source run (carried forward, not re-litigated)
- Staging console: the original tail-fifo console silently stopped forwarding; server restarted under work-FO-DROP-1797004426284/staging_supervisor.py (fifo→stdin relay, reopens on EOF); note at harness/staging/SERVER-CONSOLE-NOTE.txt. Staging only.
- Session-slot collision with the MV67 lane (FO-DROP-1797001600050) sharing the body client early in the run; this run waited it out, relaunched, and completed uncontended.
- Chest-open aim: staging 2 blocks back with an aim-state check (target=chest, face south) opened first try.

## Source records (sha256, verified this paperwork run)
- work-FO-DROP-1797004426284/evidence-record.md — 2178129546cfaac213045595ede8f46076ac30a4e9f6fd5742d207eae419f410 (one banked PASS line per leg, all on jar 63b08c0b…)
- work-FO-DROP-1797004426284/proof-log.txt — 1779ae0a106d7b6c67d22eb22f409d9931e9108c8bcb33e458435e8524ec8219
- work-FO-DROP-1797004426284/proof-summary.json — 543d0b2bc0eae4c7607814480f3eed01fa3652b58fbfa9998f4b9ce6059aa3da (NOTE: summary predates the corrected double leg — it shows double:false, 10/11; the PASS is in evidence-record.md + proof-log.txt tail via finish_double2.py. Do not cite the summary alone.)
- work-FO-DROP-1797004426284/run_g1_proof.py — 45cd842f8197bf9551a2262985ac8c830bf217f5d82962880d0c47cf043df7fe
- work-FO-DROP-1797004426284/finish_double2.py — 470e1839660c173d91df70472dc7fb3e032be4e7545bee7c5f639fd1630d7816
- work-FO-DROP-1797004426284/minimal-evidence-FO-DROP-1797004426284.md — cdd31743240fc83ccdd659d4c987099e04d5d14d657e4fd463368dc9ddef1ec3

## Scope / safety
Staging server only; live server untouched; no installs; client disconnected and closed at source-run end. Caller guidance: read container slots from get_state's container field before clicking; for double, follow the empty-slot precondition above; drag takes a slots array + drag_mode (even|one|clone).
