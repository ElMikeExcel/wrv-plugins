# CB3 CRIT LEG — SESSION SPEC (staged into duet-pipe refs by FO-DROP-1797387300001, Dec 15, 2026)
Source verdict: FO-DROP-1797050034923 (DUET-VERDICT, REWORK) — fleet/DUET-VERDICT-FO-DROP-1797050034923.md
Ledger row for this session job: FO-DROP-1797057491637 (Waiting, D210 event blocker event:cb3-crit-duet-session-done)
Origin brief (VM fleet): work-FO-DROP-1797054007316/DUET-BRIEF-CB3-CRIT.md — full text reproduced below so this spec is self-contained on Homebase.

## Verdict (verbatim substance)
VERDICT: REWORK — one leg remains; do NOT finish/close the CB3 proof, do NOT spawn a 4th fleet-worker generation.
ALREADY BANKED (do not redo): CB3 re-staged at base (30,101,0), platform x=18..42; isolation 5/5 with ZERO WORLD_CHANGE; sprint DAMAGE x3 proven at new base; desk fix identified — cb3_sequence must use name="zombie" (BodyCore.nameMatches matches entity type-id, bypassing the CustomName JSON anomaly that broke name="Target"); jump-fix holdJump confirmed in source + client jar c8794bd9 (build/client identical).
REMAINING LEG (Duet, one continuous session job): Stage 0 session reset (mirror RCON up/0 players, forwarders 25566/25511, launch body) -> Stage 2 run cb3_sequence name="zombie" x3 at (30,101,0), expect DAMAGE x2/run (sprint crit=false + crit=true), ZERO WORLD_CHANGE/window -> Stage 3 Judge witness windows, cleanup, evidence, seal.
RISK NOTE: prior attempt's client-launch.log ends "client exit code: -9" (killed) — check client health before Stage 2.
Build under test: IrisWitness-1.0.0.jar sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891 (mirror)

## Origin brief (full text)
# DUET BRIEF — CB3 crit leg only, ONE continuous session job
Origin task: FO-DROP-1797054007316 (attempt 2 routing) | Verdict source: fleet/DUET-VERDICT-FO-DROP-1797050034923.md (REWORK)
Owner: Duet / parent seat, single continuous session. Do NOT hand this back to a fleet-worker generation.
Already banked — do not redo:
- CB3 re-staged at base (30,101,0), platform x=18..42, floor y=100 — recipe: fleet/work-FO-DROP-1797036788895/restage.py; full record: fleet/work-FO-DROP-1797036788895/evidence-record.md
- Isolation proven 5/5: ZERO WORLD_CHANGE in every CB3 window; sprint DAMAGE x3 at new base (crit=false, 5.90)
- Desk fix: cb3_sequence MUST use name="zombie"
- Jump-fix holdJump confirmed in source + client jar sha c8794bd9; build under test IrisWitness d51e672a (above)
- Predecessor cleanup state: mirror left UP as found, 0 players, staged zombies killed (12)
The one remaining leg:
- Stage 0 — session reset: mirror RCON up / 0 players; forwarders 25566/25511; CHECK CLIENT HEALTH FIRST (prior client-launch.log ends "client exit code: -9", killed); launch body.
- Stage 2 — run cb3_sequence name="zombie" x3 at re-staged base (30,101,0). Expect per run: DAMAGE x2 (sprint crit=false + crit=true), ZERO WORLD_CHANGE in any window.
- Stage 3 — Judge witness windows, cleanup (body close, mirror restore as found), write evidence, seal the CB3 proof.
Pass/fail: PASS = 3/3 runs each with DAMAGE x2 including one crit=true, and zero WORLD_CHANGE across all windows. Anything less = REWORK with the failing run's witness window named; do not close the CB3 proof on a partial.
Completion signal (mandatory, FO-DROP-1797059260404): when the session completes the CB3 crit leg (Stage 0/2/3) OR files its seal evidence, drop: echo "cb3-crit-duet-session-done $(date -u +%FT%TZ)" > ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/signals/cb3-crit-duet-session-done.signal (VM fleet path). FO-DROP-1797057491637 waits on that signal.
