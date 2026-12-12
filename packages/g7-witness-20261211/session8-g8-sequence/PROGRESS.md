# PROGRESS FO-DROP-1797031125567 (G8 canonical-kit mirror checklist MV3/NPC2/CB3) gen=1 attempt1
- [x] Inspect-first: gen=1 heartbeat ok. RETRY: NO. Already-banked: NONE for this task (canonical-kit proof_check verdicts never run; predecessor FO-DROP-1797026133736 assembled kit-canonical + CB3 witness confirmation only). Prior ad-hoc G8/G7 sessions used different drivers/judging (sneak_tap tool, detail_rule) — do NOT verify against canonical plans, so all 3 probes run fresh here.
- [x] Pre-CB3 fix applied: attack_cooldown added to K6a/K6b fields in kit-canonical/plans/CB3.plan.json (verified in file).
- [x] Rig state at start: mirror UP (schtasks WRV-G7-Mirror-1797013295532 Running; RCON 25511 answers, 0 players), IrisWitness jar sha256 on mirror = d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (certutil via bridge), witness.log fresh segment (WITNESS_START tick=0, 7874 lines total), forwarders 25566/25511 + Xvfb :99 up on VM, body client NOT running.
- [x] SLOT WATCH (other lane heartbeat stale >10 min, witness unchanged, mirror idle — proceeded as session-slot owner): parallel Doing task NX-FO-DROP-1797019912737-SESSION-G7-DRIVER-V2... (resource_class desk, Duet seat) heartbeat step=mirror-boot at 23:21:13Z — poll before body join; if it joins/marks, stand down.
- [x] Stage 1: Session reset — launch body client (launch_mirror.py, 127.0.0.1:25566), join as MikeExcel, deop, witness baseline line count
- [x] Stage 2: MV3 x3 via g8_driver chain (site 0,101,0) + RCON setup/reset/marks; proof_check check
- [x] Stage 3: NPC2 x3 via g8_driver chain (npc villager at 2,101,0) + proof_check check
- [x] Stage 4: CB3 x3 via g8_driver chain (site 0,101,0, husk per plan reset) + eyeball first DAMAGE target= + proof_check check
- [x] Stage 5: proof_check decide; any GAP -> BUILD Sequence per body/INTEGRATION.md (file build follow-on / build in this lane per decision rule); all PASS -> NO BUILD
- [x] Stage 6: Cleanup (body close, mirror RCON stop), minimal evidence, follow-on drops for paperwork, seal, poke
Build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891
Kit: fleet/work-FO-DROP-1797026133736/kit-canonical (driver g8_driver.py chain mode; harness file missing from kit — RCON setup/reset/marks done by run_g8.py in this work dir, equivalent role)
Runner for proof_check: ~/workspace/g7-witness-records-20261211/package/runner/run_probe.py (--runner)
Probes: MV3/NPC2 from g7-witness-records package probes/; CB3 from kit-canonical/probes/CB3.json

OUTCOME: chain MV3 GAP / NPC2 GAP / CB3 FAIL_OTHER(K6 only) -> decide BUILD -> Sequence tool built (jar 64cff3fc), ACC3 PASS, sequence reruns NPC2 PASS 3/3 + MV3 PASS 3/3. Cleanup done. Follow-on drops x3 filed (records deposit, CB3 K6 semantics, build.sh classpath + MV3 tolerance note).
