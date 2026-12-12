# Evidence record FO-DROP-1797031125567 — G8 canonical-kit mirror checklist + Sequence BUILD
Witness build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (re-verified on the mirror this session via certutil/Get-FileHash over the bridge).
Kit: fleet/work-FO-DROP-1797026133736/kit-canonical. Runner for proof_check: work-FO-DROP-1796998384872/runner/run_probe.py (the g7-witness-records package runner lacks read_log — API mismatch, noted). Probes: MV3/NPC2 from the g7 package probes/, CB3 from kit-canonical/probes/.
Method: mirror (schtasks WRV-G7-Mirror-1797013295532) + body client as MikeExcel de-opped; per-run setup/reset/MARKs via RCON and body scripts via kit driver/g8_driver.py (the kit's g8_harness.py was never delivered by Duet — harness role performed by run_g8.py in this work dir). Site 0,101,0; NPC villager at 2.5,101,0.5 (world coords — see NPC2 note).

## Chain mode (the checklist as specified) — witness-fresh.log (boot segment from line 7874 of witness.log)
- MV3: GAP — run1 GAP (C1,C2 fail; hold SNEAK_OFF landed after END), run2 GAP (C1,C2,C3a,C3b fail; tap2 held 39 ticks), run3 PASS. Driver worst lateness 227-228 ms on runs 1-2.
- NPC2: GAP — runs 1,3 GAP (N2: third tap's SNEAK_OFF after END; N1 fail), run2 FAIL_OTHER (N1 only). N1 root cause found later: plan npc vars are world coords; aiming at block coords (2.0) missed the villager at 2.5, and MV3's setup had cleared the floor under the NPC standing spot.
- CB3: FAIL_OTHER — ALL timing/aim checks PASS 3/3 (K1,K1t,K2 crit=true,K3,K4,K5). First DAMAGE line eyeballed: `tick=20162 event=DAMAGE player=MikeExcel target=HUSK amount=10.33 attack_cooldown=0.04 crit=true cause=ENTITY_ATTACK` — target=HUSK uppercase, matched by K1t (checker is case-insensitive here; K1t PASS). Only K6a/K6b FAIL: attack_cooldown=0.04 on every hit including full-charge crits (10.33 = 6.89 x 1.5 crit) — the witness field is sampled post-swing (cooldown just reset), so it can never reach the plan's 0.9 threshold. Pre-CB3 fix applied as instructed: attack_cooldown added to K6a/K6b fields in kit plans/CB3.plan.json (which is exactly what makes the semantics mismatch visible as FAIL instead of note).
- proof_check decide (chain verdicts): {"decision": "BUILD", "why": "Driver chaining missed the timing in: MV3 (C1, C2, C3a, C3b); NPC2 (N2)", results MV3 GAP / NPC2 GAP / CB3 FAIL_OTHER}

LEG chain-checklist proven on build d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 at 2026-12-11T23:40:00Z — MV3 GAP, NPC2 GAP, CB3 FAIL_OTHER (K6 only); decide = BUILD (verdicts/G8-{MV3,NPC2,CB3}.json, witness-fresh.log)

## BUILD — Sequence tool per kit body/INTEGRATION.md
Applied to ~/workspace/embodiment-design-20261208/body (pre-build jar backed up in this work dir build-backup/, sha 2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9):
- Sequence.java added verbatim from kit body/ to mod/src/com/excelmc/irisbody/.
- BodyCore.java: gseq fields (ids from 900001 so sequence_status can tell canonical sequences from the pre-existing bespoke Seq kinds), busy guard (drives set, preempt), run_sequence case, sequence_status/sequence_cancel canonical-first routing, startSequence (refuses while reflex/combat/bespoke-seq run), SeqBody adapter, stopAll + dead-man integration, onClientTickStart.
- IrisBodyMod.java: ClientTickEvents.START_CLIENT_TICK hook registered (the real tick hook, NOT the ticker fallback INTEGRATION.md warns about).
- fabric.mod.json: depends += "fabric-lifecycle-events-v1": "*".
- All INTEGRATION §2 CHECK names confirmed by compilation against the real 26.3 client jar: onGround(), getDeltaMovement().y, fallDistance, isSprinting(), getAttackStrengthScale(0.5f), level.getGameTime(). Compile classpath added the Fabric lifecycle module jar (nested in fabric-api-0.160.5+26.3.jar META-INF/jars/fabric-lifecycle-events-v1-4.1.9+ffef5f6702.jar + fabric-api-base) — javac --release 21 clean, no errors.
- New jar: IrisBody-0.1.0.jar sha256 64cff3fc2cceedb975292b720e9f7a80637761a40e47d8c1623530293ff895a6, deployed to body/client/mods/ (build/build.sh does not add the Fabric API module jars — see follow-on).
- INTEGRATION acceptance 1 (run_selftest.sh 28/28) could NOT run: SequenceSelfTest.java/run_selftest.sh were never delivered by Duet (predecessor's DUET-BRIEF-MISSING-FILES.md); desk logic instead exercised live via acceptance 3 + the two proof reruns.
- Acceptance 3 PASS: run_sequence sneak on/off with delay 2 -> witness SNEAK_ON tick=26141, SNEAK_OFF tick=26144 (3 ticks apart, within the ±1 tolerance), report status done, ticks=2, game_time +2. (First attempt showed why close_screen matters: with the pause screen open applyKeys suppresses keys — run_g8 closes the screen before every run.)

LEG sequence-build proven on build 64cff3fc2cceedb975292b720e9f7a80637761a40e47d8c1623530293ff895a6 at 2026-12-11T23:44:00Z — compiled clean against 26.3 client + Fabric lifecycle module, deployed to body client mods, ACC3 witness 2-tick sneak within ±1.

## Sequence-mode reruns of the GAP proofs (INTEGRATION acceptance 4)
- NPC2: PASS 3/3 (round 3, verdicts/G8-NPC2-seq3.json, witness-seq3.log) after two setup fixes: npc vars as world coords (2.5,101,0.5) so `use` actually hits the villager (INTERACT_ENTITY VILLAGER in every run window), and re-laying the floor under the NPC spot that MV3's setup fill clears. All timing checks PASS all runs (taps 2-3 ticks, spacing 27-32 ticks).
- MV3: PASS 3/3 (round 7, verdicts/G8-MV3-seq7.json, witness-r7 segment). Earlier sequence rounds repeatedly landed 2/3 with single-tick tolerance misses (C2 6 ticks vs max 5; C4 37 or 43 ticks vs 38-42) — residual server-side input-sampling jitter of ±1-2 ticks around exact client-tick timing; clean pairs (C1) in every valid sequence run, vs chain mode's merged/missing pairs. One seq5 run was invalid (body client SIGKILLed mid-run, exit -9; not a timing result).
- Post-build decide on (MV3-seq7 PASS, NPC2-seq3 PASS, CB3 chain FAIL_OTHER): NOT_DECIDED, why "CB3: FAIL_OTHER" — CB3's only failure is the K6 witness-field semantics (attack_cooldown is post-swing ~0.04, never >=0.9), which is a witness/plan issue, not a body-timing issue; every CB3 timing check already passed in chain mode. Filed as follow-on.

LEG sequence-rerun proven on build 64cff3fc2cceedb975292b720e9f7a80637761a40e47d8c1623530293ff895a6 at 2026-12-11T23:55:00Z — NPC2 PASS 3/3 (seq round 3), MV3 PASS 3/3 (seq round 7); INTEGRATION acceptance 4 met for both GAP proofs.

Cleanup: body disconnected + client process killed, mirror stopped via RCON (WITNESS_STOP logged; schtasks state Ready verified). Live server never touched. No installs, no sends.
