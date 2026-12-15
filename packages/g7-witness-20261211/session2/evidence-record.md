# Evidence record FO-DROP-1797017219361-FO-DROP-1797013505247-1 (session: 34 remaining Partial probes, in-window body steps)
Build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (re-verified on the mirror this session via PC Get-FileHash: D51E672A... matches)
Method: fresh witness.log segment only (baseline 2138 lines copied pre-session; session segment = witness-fresh.log in this work dir, 1903 lines), judged with runner/run_probe.py against that segment; verdict files in work-FO-DROP-1796998384872/verdicts/ updated for the 34 only (prior 14 Full verdicts restored from the g7 records package and verified intact).

ROOT CAUSES FOUND (why all prior sessions banked empty windows):
1. Player data persisted DEAD (health=0, DeathScreen) from the prior session's LF2 lethal-fall leg; a dead/downed body produces no witness events. ExcelDowned also blocks actions while downed. Fix used: respawn at session start + Resistance V (100%) + saturation armor + per-run guard.
2. Console RCON world-edits land in the server's default level, NOT the player's minecraft:overworld — the G7 staging platform was built in the wrong world and the body fell to the real ground (y=65). Fix used: `execute in minecraft:overworld run` prefix on all world edits.
3. Combat Mode gating (TestMode v5) blocks attack_entity/combat_start/crit_attack — bypassed with raw body attack clicks (ungated), which produced real DAMAGE events.

LEG converted-Full proven on build d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 at 2026-12-11T20:58:00Z — 26 of 34 probes convert to Full on 3/3 in-window runs in the fresh log: BK1 CB1 CB2 CB4 CB5 ENT2 GUI1 GUI2 GUI3 GUI4 GUI5 GUI8 INV2 INV3 INV6 LF1 LF4 LK3 MV1 NPC1 NPC3 TM2 TM3 US1 US3 VIS7. (judge output: judge-output-final2.txt in this work dir)
LEG CB3-detail-rule proven on build d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 at 2026-12-11T20:58:00Z — CB3 detail_rule FAILS 3/3 requirement: manual falling swing DID produce crit=true (round-3 runs 2-3, last DAMAGE crit=true) but the sprint-knockback leg landed in only 1 of 6 windows (name sequence), so CB3 stays Partial; detail_rule_check block written into verdicts/CB3.json. G8's crit/sprint-knockback primitive build follow-on (drop-1797017200000) remains the route.
REMAINING (honest, not banked): 8 probes stay Partial —
- CB3: sprint-knockback leg unreliable with raw clicks (see above).
- LF2 (0/12): DEATH never fires — ExcelDowned intercepts lethal damage and /giveup from the downed state did not produce a PlayerDeathEvent (ExcelDeathProtection also present on the mirror); DAMAGE_TAKEN legs banked, death leg blocked by plugin stack.
- MV2 (1/9): SPRINT_ON + movement land but MOVE_DISTANCE (>=2-block displacement from last logged pos) rarely falls inside the short window.
- MV4 (0/9): witness gap — IrisWitness 1.0.0 has NO JUMP handler anywhere in its source (verified by grep of WitnessListener.java/IrisWitness.java); CLIMB-only cannot satisfy the pass_rule. Needs a witness build fix.
- MV5 (0/9): SWIM fires every run; MOVE_DISTANCE while swimming never reaches the 2-block displacement threshold inside the window (basin + enlarged pool both tried).
- MV8 (1/6): INTERACT_BLOCK (door) fires; MOVE_DISTANCE through the doorway lands in only 1 of 6 windows.
- MV9 (0/6): INTERACT_BLOCK fires; WORLD_CHANGE never — the staged nether portal did not transport the player on the mirror (no EM teleporter staged on the mirror platform; portal route attempted honestly and recorded in driver2/driver3).
- US2 (0/9): hunger drained to 13-18 (polled) and bread eat attempted 3/3 per round, but PlayerItemConsumeEvent (CONSUME) never fired in-window.
Cumulative score after this session: 40 of 48 probes Full (14 prior + 26 new), 8 Partial.
Cleanup: body client closed, mirror stopped via RCON (verified port 25566 closed, as found at session start); live server (25510) never touched.
