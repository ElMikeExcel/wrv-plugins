# Record: IrisBody records package — Combat Mode pairing with ExcelTestMode v6

Deposit date: Dec 9, 2026
Repo: ElMikeExcel/wrv-plugins
Branch: record/irisbody-records-20261208 (draft PR, never merged by the deposit lane)
Package: packages/irisbody-records-20261208/

## What this package is

The complete records package for the IrisBody client body mod
(~/workspace/irisbody-records-20261208/package, as authored):

- BODY-RESULT.md — the corrected body result record, including the
  Combat Mode pairing update, the CORRECTION section, and the Jar
  provenance resolution section.
- README.md — the body README with the Combat Mode Q&A (what it is,
  how the body knows, the proof, how to turn it off, what stays
  unchanged) and the sidecar tool surface (attack_entity /
  combat_start / combat_status / combat_cancel).
- PAPERWORK-EVIDENCE.md and ATOM-B-EVIDENCE.md — the full Atom B
  evidence write-ups for the Combat Mode pairing work.
- source/ — the full IrisBody source tree as packaged, including
  BodyCore.java with the newest-marker fix (below), ControlServer.java,
  IrisBodyMod.java, Json.java, build.sh, and fabric.mod.json.
- packet/ — the IrisBody install packet as filed
  (INSTALL-PACKET.md + RECEIPTS.md).
- IrisBody-0.1.0.jar — the jar exactly as packaged in the records
  package (see jar provenance, below).

## The change being recorded: BodyCore.java newest-marker fix

Pairing contract: ExcelTestMode v6 CombatMode.markerArmed emits
"[ExcelTestMode] COMBATMODE ARMED accuracy=<%.1f>" and markerDisarmed
emits "[ExcelTestMode] COMBATMODE DISARMED", sent only to the armed
player. IrisBody BodyCore.scanChatForCombatMarker parses exactly those
markers from the chat tail, clamps accuracy to [0,100], and combatStart
takes accuracy ONLY from that marker (accuracy_source=testmode) — the
body never arms itself and caller-supplied accuracy is ignored.

Bug found by the staging proof: the HUD chat allMessages list is
NEWEST-FIRST; scanChatForCombatMarker took the LAST match in its
window, i.e. the OLDEST marker, so the accuracy dial never updated
after the first arm (accuracy=50 marker received 2026-12-09T05:26:02Z,
body stayed at 100). Fix: the scan takes the FIRST marker in
chatTail(100) — the newest — and breaks (BodyCore.java lines 505-517,
with explanatory comment).

Proof: staging proof run 3, 2026-12-09T05:32:01-05:32:53Z, ALL PASS
7/7 (driver body/proof-combat/run_combat_proof_v6paired.py, real v6
console commands only): C0 tools present; C1 arm@100 via v6; C2
non-LivingEntity filter; C3 spawned zombie killed; C4 spawned ender
dragon 10/10 gated swings at dial 100; C5 dial 50 landed ratio 0.54
(27 landed / 23 accuracy-gated); C6 disarm refusal. Server-side
oracle: plugins/ExcelTestMode/combat-mode.log ARM accuracy=100.0 and
ACCURACY accuracy=50.0 by=CONSOLE.

## Jar provenance (stated plainly, as the record states it)

- The only PROOF-PASSED build is IrisBody-0.1.0.jar sha256
  7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b
  (the 7/7 proof above).
- The jar file inside this records package hashes
  e07d7e276900d79e87abc99bcdb3d03e40d2eae103441e61f31c0eaaad27f0c5
  (37,026 B) — the post-proof rebuild that BODY-RESULT.md's
  CORRECTION + Jar provenance resolution sections identify as the
  quarantined, unproven chase-on-range-gate build. It is deposited
  unchanged, exactly as packaged, because this is a records package
  and the corrected BODY-RESULT.md deposited alongside it documents
  that status in full.
- 816e1895af310f0ebb9f2ffe1062efbb75905d26a632d54da1eef6751f53cd82
  is the rebuild of the proven (pre-chase) source and is the build
  held by build/, client/mods/, and the install packet.

## Related deposit

The IrisBody combat source package (packages/irisbody-combat-20261208/,
commit 4d12f044725577b6c1f166e36ce17762467782f0) was deposited
separately on branch record/exceltestmode-v6-20261208 and rides draft
PR #374 ("Record: ExcelTestMode v6 (Combat Mode)"). This records
package is deposited on its own branch and draft PR so the corrected
BODY-RESULT record, the paperwork evidence, and the packet receipts
are on file independently.

## Approval

Mike approved this deposit on Dec 9, 2026 at 1:06 AM CT
(~/workspace/irisbody-records-20261208/MIKE-APPROVAL-DEPOSIT.md).

## Addendum — G3 inventory tools refresh (Dec 11, 2026)

Task FO-DROP-1796999489708 (paperwork follow-on of FO-DROP-1796998384868).
This deposit staging was refreshed to match the refreshed records package:
- `source/src/com/excelmc/irisbody/BodyCore.java` sha256 b9cac8ec91e784c095b3a07369ee9607d504722f6896b49e2b4b960a9e4d0508 — G3 additions: swap_slots/drop_item dispatch, invToMenuSlot, requireNoContainer, lore[] in itemJson, invSection labels, armor map in get_state.
- `source/sidecar/iris_body_mcp.py` sha256 e50f52ec613e1258f3f4dcc5900694f22ebb8b91e1942c01c80b058863f6bf6e — NEW in this package: t_swap_slots/t_drop_item handlers + TOOLS entries.
- `IrisBody-0.1.0.jar` sha256 583d20427f1e241a3ba5ed99e577ff41787b6457132a9dd591409912da8bbf1b — current live build, supersedes the quarantined e07d7e27 jar noted in the original deposit record above (that provenance note is retained for history).
- `README.md` — updated: swap_slots/drop_item in Act + tool surface, lore/section/armor in See. Identical to the live body README.
- `REFRESH-20261211-G3.md` added, copied from the records package.
GitHub re-deposit of this refreshed staging is a separate follow-on (Homebase native-git lane).
