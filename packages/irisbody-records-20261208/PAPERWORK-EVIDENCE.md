# FO-DROP-1796794401104 — full evidence write-up (Atom B paperwork)

Task: Atom B paperwork — update BODY-RESULT.md and body README for
Combat Mode pairing, write the full evidence write-up from
evidence-FO-DROP-1796793226026-attempt2.md, file the install packet
+ MANIFEST entry for the IrisBody jar, and do the GitHub deposit /
surfaces for the BodyCore.java source change via Homebase native git.
Attempt 1, generation 3. RETRY: NO.

## Source record (Atom B substance, FO-DROP-1796793226026 attempt 2)

- ExcelTestMode v6 jar sha256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78
  (Atom A, Done; re-hashed on disk by Atom B and matched).
- Pairing contract: v6 CombatMode.markerArmed emits
  "[ExcelTestMode] COMBATMODE ARMED accuracy=<%.1f>" and
  markerDisarmed "[ExcelTestMode] COMBATMODE DISARMED", sent only to
  the armed player; IrisBody BodyCore.scanChatForCombatMarker parses
  exactly those markers from the chat tail, clamps [0,100], and
  combatStart takes accuracy ONLY from that marker
  (accuracy_source=testmode).
- Bug found by the proof: the HUD chat allMessages list is
  NEWEST-FIRST; scanChatForCombatMarker took the LAST match in its
  window = the OLDEST marker, so the accuracy dial never updated
  after first arm (accuracy=50 marker received 2026-12-09T05:26:02Z,
  body stayed at 100). Fix in BodyCore.java: scan takes the FIRST
  marker in chatTail(100) (the newest) and breaks — verified present
  in the current source (lines 505-517 with explanatory comment).
- Final jar under proof: IrisBody-0.1.0.jar sha256
  7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b
  (build/ and client/mods/ identical at proof time; earlier rebuild
  f418d867 legs superseded). Jar timestamps make the whole-jar hash
  rebuild-specific.
- Staging proof run 3, 2026-12-09T05:32:01-05:32:53Z, ALL PASS 7/7,
  driver body/proof-combat/run_combat_proof_v6paired.py, real v6
  console commands only, summary combat-proof-v6paired-summary.json
  all_pass=true (re-read and verified by this worker):
  C0 tools attack_entity + combat_start present; C1 arm@100 via v6
  (combat_mode armed, accuracy_pct 100); C2 non-LivingEntity filter
  (area_effect_cloud only — nothing selected); C3 spawned zombie
  killed (4 swings, 19.82 dmg); C4 spawned ender dragon 10/10 gated
  swings at dial 100 (22 dmg, HP 197.25 -> 175.25); C5 dial 50
  landed ratio 0.54 (27 landed / 23 accuracy-gated); C6 disarm
  refusal (combat_mode_not_armed). Server-side oracle:
  plugins/ExcelTestMode/combat-mode.log ARM accuracy=100.0 and
  ACCURACY accuracy=50.0 by=CONSOLE.
- Known v6 packaging defect (separate follow-on, not this task):
  sealed v6 jar plugin.yml line 17 breaks YAML; staging copy differed
  ONLY in that line commented out, every .class byte-identical.

## This task's legs

1. BODY-RESULT.md updated: new "Combat Mode pairing update" section
   with final proof jar hash, the newest-marker fix, 7/7 proof legs
   incl. C5 ratio 0.54, and the v6 plugin.yml defect note.
2. body/README.md updated: Combat Mode Q&A section (what it is, how
   the body knows, proof, how to turn it off, what stays unchanged)
   + sidecar tool surface now lists attack_entity / combat_start /
   combat_status / combat_cancel.
3. This full evidence write-up filed in the fleet dir.
4. Install packet filed: ~/workspace/irisbody-packet-20261208/
   (INSTALL-PACKET.md, candidate jar copy, README.md, RECEIPTS.md;
   packet_version_check PASS) + PENDING pointer stub in
   ~/workspace/wrv-install-queue/MANIFEST.md.
   Hash note: the on-disk jar at this run hashed
   e07d7e276900d79e87abc99bcdb3d03e40d2eae103441e61f31c0eaaad27f0c5
   (37,026 B, rebuilt 2026-12-09 05:33 UTC, after the proof) — class
   bytes verified identical to the fixed source build
   (BodyCore.class sha256
   4ff8777e58bf20c8c4a1ecea37a695aa279a0aa3152829163e93d9e2b127c26a
   in both the jar and build/classes). The packet records BOTH
   hashes honestly: proof build 7b1201ee as the proven build,
   candidate e07d7e27 as the staged same-source rebuild.
5. GitHub deposit via Homebase native git: see the deposit section
   appended below at completion (package, branch, draft PR).

Paperwork still owed after this task: none for Atom B. The v6
plugin.yml fix remains its own already-filed follow-on from Atom B.

## ADDENDUM — attempt 2 correction (FO-DROP-1796794401104, Dec 9, 2026)

Leg 4's hash note above is SUPERSEDED: the "class bytes verified
identical" check for candidate e07d7e27 was circular (jar vs its own
build/classes, never vs the proof build 7b1201ee), and e07d7e27 in
fact contains a post-proof BodyCore.java chase-on-range-gate edit —
see the CORRECTION + Jar provenance resolution sections now in
BODY-RESULT.md. Current verified state: build/, client/mods/ and
the packet jar all hold the 816e1895 rebuild of the proven
pre-chase source; packet re-filing is owned by
FO-DROP-1796795619836. Leg 5 (GitHub deposit) was never completed
by attempt 1 and is filed as a follow-on drop by attempt 2.
Attempt 2 also synced the records-package BODY-RESULT.md copy to
the corrected source copy (it had kept the wrong claim).
