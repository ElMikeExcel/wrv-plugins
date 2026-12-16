# FO-DROP-1796793226026 — evidence record, attempt 2 (session worker fb2f5474, generation 3)

Task: COMBAT MODE ATOM B (2 of 2) — rebuild IrisBody jar against ExcelTestMode v6, verify v6-paired jar state, run STAGING proof per ~/workspace/embodiment-design-20261208/combat-mode/DESIGN.md (spawned mobs + spawned ender dragon; hit rate vs accuracy dial at 100 and at 50), then seal.

INSPECT-FIRST: prior attempt 1 banked NO legs, no build hash; released only because Atom A was still Doing. Verified this attempt: Atom A FO-DROP-1796793226025 ledger state = Done, note records ExcelTestMode v6 jar sha256 ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78 (file on disk at ~/workspace/combat-mode-20261208/testmode-v6/ExcelTestMode-v6.jar re-hashed and matches exactly). No banked legs to skip — all legs run this attempt.

Pairing contract verified in source: ExcelTestMode v6 CombatMode.markerArmed emits "[ExcelTestMode] COMBATMODE ARMED accuracy=<%.1f>" and markerDisarmed "[ExcelTestMode] COMBATMODE DISARMED", sent only to the armed player via combatEvent; IrisBody BodyCore.scanChatForCombatMarker parses exactly "COMBATMODE ARMED"/"accuracy=" / "COMBATMODE DISARMED" from the chat tail, clamps [0,100], and combatStart takes accuracy ONLY from that marker (accuracy_source=testmode). The rebuilt BodyCore.class contains those marker strings.

Rebuild: bash body/build/build.sh under timed_call (300s cap) — clean compile, build jar copied to client/mods by the build script; build jar and client/mods jar identical.
IrisBody jar under test sha256: f418d867e63bcb44c59e2c3fc65a960c0e70a73af2a62e68f4153b7d0c42fd41 (IrisBody-0.1.0.jar; jar entry timestamps make the hash rebuild-specific — content verified via class strings + jar listing: BodyCore$Combat.class present).

LEG rebuild-irisbody-against-v6 proven on build f418d867e63bcb44c59e2c3fc65a960c0e70a73af2a62e68f4153b7d0c42fd41 at 2026-12-09T05:21:00Z

FINDING (v6 packaging defect): the sealed ExcelTestMode-v6.jar ba0606e9... does NOT load on Paper 26.3 — plugin.yml line 17 is a trailing un-commented paragraph (" Combat Mode (v6, Dec 8, 2026, Mike's design) — ...") that breaks YAML parsing: staging server log 2026-12-09T05:22:13Z "ERROR Error loading plugin: Invalid plugin.yml ... expected <block end>, but found '<block mapping start>' in 'reader', line 17". Atom A verified jar contents/tests but never loaded the jar on a server. Staging remedy used here ONLY: a staging copy of the jar with that single plugin.yml line commented out (staging jar sha256 1cf33e0d4bfdf029eda13fa2c62ba856c10c285761f4b01dff0acf8a187b8710); recursive diff vs the sealed jar shows ONLY plugin.yml differs — every .class byte-identical, so the proof exercises the exact v6 code. The sealed source/jar were NOT modified; a follow-on drop is filed for the v6 plugin.yml fix + rebuild + reseal.

LEG v6-pairing-verified proven on build f418d867e63bcb44c59e2c3fc65a960c0e70a73af2a62e68f4153b7d0c42fd41 at 2026-12-09T05:24:02Z
  (staging server log: "[ExcelTestMode] Enabling ExcelTestMode vv6" + "Combat Mode available for listed players (default OFF, session-scoped, dial default 100.0%) via /testmode <player> combat on|off|accuracy <0-100>" — real v6 plugin live on staging port 25711 alongside the rebuilt IrisBody client jar)

## Build supersession note
The first rebuild this attempt (f418d867...) proved C0/C1/C2/C4 in run 1, but C5 exposed a real IrisBody bug: the HUD chat allMessages list is NEWEST-FIRST (verified live via get_state chat_tail: index 0 = newest marker), and scanChatForCombatMarker took the LAST match in its window = the OLDEST marker, so the accuracy dial never updated after the first arm (accuracy=50 marker received in chat at 05:26:02Z, body stayed at 100). Fixed in BodyCore.java: scan takes the FIRST marker in chatTail(100) (the newest) and breaks. Rebuilt — final jar under test sha256 7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b (build/ and client/mods/ identical). Earlier f418 legs are superseded; all legs below are banked on 7b1201ee. Run 2 on 7b1201ee also passed C5 (ratio 0.49) before the C3 staging fix (NoAI zombie).

## Final staging proof — run 3, 2026-12-09T05:32:01–05:32:53Z, ALL PASS (7 of 7 legs)
Driver: body/proof-combat/run_combat_proof_v6paired.py (real ExcelTestMode v6 console commands only — /testmode BodyProof on, combat on, combat accuracy 50, combat off; NO simulated say markers). Summary: body/proof-combat/combat-proof-v6paired-summary.json, all_pass=true. Server-side oracle: plugins/ExcelTestMode/combat-mode.log records ARM accuracy=100.0 and ACCURACY accuracy=50.0 by=CONSOLE.
- C0 tools: attack_entity + combat_start present in sidecar tools/list.
- C1 arm at 100 via real v6: body combat_mode={armed:true, accuracy_pct:100}.
- C2 negative filter: only an area_effect_cloud nearby — attack_entity (named and unnamed) selects nothing.
- C3 spawned zombie (NoAI, in reach): killed — swings=4, damage_dealt=19.82, gated_range=0.
- C4 spawned ender dragon (NoAI): attack_entity lands at bbox range; combat_start 10/10 gated swings at accuracy 100, damage 22, dragon HP 197.25 -> 175.25.
- C5 accuracy dial 50 via real v6 command: swings=27, gated_accuracy=23, landed ratio 0.54 (~50% as designed), accuracy_pct=50, accuracy_source=testmode.
- C6 disarm via real v6: attack_entity refused with combat_mode_not_armed.

LEG rebuild-irisbody-against-v6 proven on build 7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b at 2026-12-09T05:32:53Z
LEG v6-pairing-verified proven on build 7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b at 2026-12-09T05:32:53Z
LEG staging-proof-mobs-and-dragon-dial100-and-dial50 proven on build 7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b at 2026-12-09T05:32:53Z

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
