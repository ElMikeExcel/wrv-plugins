# Minimal evidence FO-DROP-1797031125567
Task: SESSION (mirror) — run the G8 mirror checklist with the canonical kit (MV3, NPC2, CB3 x3 each, proof_check check + decide); decision rule any GAP -> BUILD Sequence tool per body/INTEGRATION.md, all PASS 3/3 -> NO BUILD.
Applied:
- Chain checklist run on the mirror (IrisWitness build d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891, re-verified on mirror): MV3 GAP, NPC2 GAP, CB3 FAIL_OTHER (only K6a/K6b — witness attack_cooldown=0.04 post-swing semantics; all CB3 timing checks PASS 3/3, K2 crit verifiable, first DAMAGE target=HUSK eyeballed). proof_check decide = BUILD.
- Pre-CB3 fix applied: attack_cooldown added to K6a/K6b fields in kit-canonical/plans/CB3.plan.json.
- BUILD executed per INTEGRATION.md: Sequence.java + BodyCore/IrisBodyMod/fabric.mod.json patches in ~/workspace/embodiment-design-20261208/body, compiled clean (javac --release 21 vs real 26.3 jars + Fabric lifecycle module), new IrisBody jar sha256 64cff3fc2cceedb975292b720e9f7a80637761a40e47d8c1623530293ff895a6 deployed to body/client/mods (pre-build jar backed up in this work dir build-backup/).
- Acceptance: §3 sneak sequence witness ON->OFF 3 ticks for a 2-tick plan (within ±1) PASS; §4 reruns in sequence mode: NPC2 PASS 3/3, MV3 PASS 3/3. Post-build decide NOT_DECIDED solely on CB3 FAIL_OTHER (witness field semantics, not timing).
Legs banked: 3 LEG lines in evidence-record.md (this dir) — chain-checklist on d51e672a, sequence-build + sequence-rerun on 64cff3fc.
Cleanup: body disconnected/killed, mirror RCON-stopped and verified (schtasks Ready).
Paperwork still owed (filed as follow-on drops): full records deposit (drivers/verdicts/witness segments + build record into canonical G7/G8 records), CB3 K6 witness-semantics fix decision (witness plugin field or plan threshold), build.sh classpath fix for the Fabric lifecycle module jars, MV3 tolerance note for the G8 plan (C2/C4 ±1-2 tick server jitter).
