# SESSION-10 CB3 re-run x3 at the re-staged base — full evidence write-up

Deposit by FO-DROP-1797042123603 (paperwork follow-on from FO-DROP-1797039025236).
Session work dir (origin): ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797039025236/
Deposited files: session10-cb3-rerun-restage/ — drivers driver_cb3r.py, driver_cb3r2.py, driver_cb3r3.py, driver_cb3r4.py; run logs run.log, run2.log, run3.log, run4.log; witness segments witness-segment.log (rounds 1–2) and witness-segment4.log (round 4, the deciding round); judge-round4.json; plus the origin session's evidence-record.md, minimal-evidence.md, PROGRESS.md and client-launch.log for provenance.

## What was tested
CB3 (crit / falling hit + sprint-knockback hit sequence) re-run x3 at the RE-STAGED base (30,101,0, platform x=18..42), judged on DAMAGE x2 with the detail rule: DAMAGE#1 must be a sprint-knockback hit (crit=false while sprinting — SPRINT_ON before it, SPRINT_OFF only after it) and DAMAGE#2 must be a crit (crit=true).

Build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (mirror only; live server untouched). Body jar: IrisBody-0.1.0.jar sha256 e490f65835213c285a2c8f2721baeff8e4ff5a7b7424a32e5964eb8060869c19.

Session reset: the mirror was DOWN at session start (no 25511/25566 on Homebase, only live 25510); started via schtasks WRV-G7-Mirror-1797013295532; body client launched fresh; canary health=20.

## Result: PASS 3/3 at the re-staged base (round 4)
- run_probe.py on witness-segment4.log (baseline 9566): standard_rule_result PASS, per-run verdicts PASS/PASS/PASS (judge-round4.json, sha256 86facabfbbe2eff58ec2f5e6f9288b2cfefd2891006fc2085610734eab47733c).
- Detail rule PASS 3/3: every run DAMAGE#1 amount 6.89 crit=false with SPRINT_ON before it and SPRINT_OFF only after it (sprinting at impact = sprint-knockback); DAMAGE#2 amount 10.33 crit=true (tick pairs 8631/8665, 8794/8825, 8960/8994).
- Isolation: ZERO WORLD_CHANGE in every CB3 window this session — witness-segment.log (rounds 1–2) and witness-segment4.log (round 4) both grep count 0. Isolation from the MV9 wormhole holds at the re-staged base.

## Rounds history (why round 4 was needed)
- Rounds 1–2 (proven geometry, lane y=103, swing_dist 3.4): runs 1–2 PASS each round; run 3's second leg landed before the falling-swing window opened (only 1 DAMAGE) both rounds — 2/3 each.
- Round 3 variant (lane y=104, min_charge 0.85): WORSE (deadline failures) — discarded.
- Round 4 (proven geometry, swing_dist raised to 3.8): cb3_sequence done swings=2 in 3/3 runs (run4.log) — the deciding round.

## Tool notes (rules for future CB3 / cb3_sequence sessions)
1. **swing_dist 3.8 fix:** at the proven raised-lane geometry, swing_dist 3.4 is too short — the third run's falling (crit) leg lands before the falling-swing window opens, so the run records only 1 DAMAGE and fails 2/3. Raising swing_dist to 3.8 at the same geometry makes the sequence land both legs in all 3 runs (PASS 3/3, round 4). Use swing_dist 3.8 for CB3 at this geometry; do not compensate with a higher lane or min_charge (the y=104 / min_charge 0.85 variant was worse and is discarded).
2. **cb3_sequence name rule — use the type-id, not the display name:** cb3_sequence name="Target" FAILS with "no matching LivingEntity within max_dist" because the target_name resolves to the raw CustomName JSON {"text":"Target"}, which never matches. cb3_sequence name="zombie" (the entity type-id) works (status=done, swings=2). All judged runs in this session used name="zombie". Rule: always pass the entity type-id as the cb3_sequence name; never pass a mob's custom/display name.

## Side legs proven in the same session
- Name-match test (diagnostic, outside judged windows): name="Target" failed exactly as diagnosed above; name="zombie" done swings=2 (run.log Phase A2).
- move_to RECOVERED in a fresh session: move_to (30.5,101,0.5) -> target (34.5,0.5) status=done "reached target within radius 0.6", final distance 0.078 (run.log Phase A1). The re-stage session's move_to degradation ("timeout at distance 6.96") does NOT reproduce in a fresh session.

## Cleanup
Lane blocks removed, staged zombies killed, body disconnected + client closed, mirror stopped via RCON and verified down (no 25511/25566 listening on Homebase) — mirror restored to as-found (down). Live server (25510) never touched.

## Tally note
This is a re-proof / robustness deposit for CB3 at the re-staged base: CB3 was already Full in the package's authoritative tally (UPDATED-VERDICTS-RECORD.md). This deposit adds the re-staged-base 3/3 detail-rule PASS and the two tool rules above; it does not change the tally.
