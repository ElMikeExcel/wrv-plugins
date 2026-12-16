# Full write-up — CB3 conversion session (FO-DROP-1797024807030-CB3PROOF, Dec 11, 2026)

Task: NX-FO-DROP-1797024807030-CB3PROOF-PAPERWORK-RECORDS-DEPOSIT-OF-CB3-CONVERSION-SESSION-FULL-WRITE-UP
Origin session: FO-DROP-1797024807030-CB3PROOF (SESSION, mirror re-proof)
Goal chain: FO-DROP-1797017219363-FO-DROP-1797013505247-2 (build of cb3_sequence, jar 2f461bba)

## What was being proven
CB3 — "Crit (falling) hit and sprint-knockback hit sequence" — was Partial.
Converting it to Full required, on the staging mirror with the new
cb3_sequence primitive, 3 of 3 runs in which: the standard rule passes
(SPRINT_ON, DAMAGE, DAMAGE in order inside each MARK window) AND the
detail_rule holds in every run — DAMAGE#1 lands while sprinting
(crit=false) and DAMAGE#2 is a falling crit (crit=true).

## Build under test
IrisBody-0.1.0.jar sha256
2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9
— verified in the body client mods folder (jar-verify.txt, deposited here),
byte-identical to the origin build/ copy. Mirror: PC wrv-testserver staging
mirror (game port 25566, RCON forwarded to local 25511); body joined as
MikeExcel, de-opped; IrisWitness on the mirror re-verified PC-side
(sha d51e672a...). Live server (25510) never touched.

## Round 1 — name-match failure (not banked)
driver_cb3.py matched the target by name="Target". All 3 runs landed the
leg0 sprint swing (charge 1.0, sprinting, bbox 3.23) but the sequence then
failed at leg1 with "no matching LivingEntity within max_dist".
Diagnosis (diag1.py): a mirror plugin renames the damaged zombie's
CustomName to a hearts health-bar after the first hit, so the name match
breaks after DAMAGE#1; the zombie itself never moved (5.5,101,0.5).
Fix: match by type — name="zombie" (nameMatches checks the type id).

## Round 2 — jump-pulse loss exposed
With name="zombie": leg0 sprint DAMAGE landed in-window (witness tick
4745, crit=false, SPRINT_ON before it, no intervening SPRINT_OFF); leg1
recovery/approach completed; leg2 never swung — the sequence hit its 30s
deadline. Runs 2–3 were also lost to an RCON EOF (long-lived socket died
during the 30s block); driver fix: fresh RCON per mark and per run.
Diagnosis (diag2–diag4): crit_attack — which uses the same jump path —
also deadline-fails, and fast state sampling during crit_attack shows the
player NEVER leaves the ground (y=101, on_ground=true for 5s), while a raw
held jump via the move tool works. Root cause: sequences set kJump for
exactly ONE tickWork pulse; tickWork is posted every 50ms via mc.execute
and queued pulses drain in bursts on this low-FPS software-rendered
client, so the one-pulse key-down is set and cleared between player input
samplings. Holds (sprint/forward) work; pulses (jump) are lost. This is a
build defect in jar 2f461bba's runCb3/runCrit jump handling, not a CB3
failure. (The fix — hold kJump until leftGround or >=150ms — was filed as
a follow-on and later built as jar 95b4e417 / sibling 7e38c3b9.)

## Round 3 — conversion (banked)
Workaround inside session scope (no rebuild): raised-lane geometry so
leg1's own forward walk carries the player off a lane end and the
leg1→leg2 transition fires MID-FALL — the gate opens during the same fall
and the crit swing itself is a direct gameMode.attack call in tickWork,
not a key pulse. Lane y=104 (blocks y103, x -2..7, z -1..1), zombie on a
platform at (7,101,0), wooden_axe (attack speed 0.8 → charge>=0.9 at
~1.125s, after lane exit ~0.79s, before landing ~1.34s). Same accepted
staging family as prior pillar rounds; all staging pre-window.
Result (driver_cb3b.py, run-round3.log): cb3_sequence done, swings=2, in
3 of 3 runs — sprint swing (sprinting=true, charge=1.0, bbox ~3.1), then
crit swing (falling=true, vy=-0.374, fall_distance=0.757, charge=1.0,
on_ground=false, bbox ~3.17) every run.
Judging: run_probe.py standard rule PASS 3/3 on witness-seg-round3.log;
detail_rule manually verified PASS 3/3 — DAMAGE#1 crit=false with
SPRINT_ON before it and SPRINT_OFF only after it; DAMAGE#2 crit=true,
amount 10.33, all runs (witness ticks 9375–9451 / 9542–9616 / 9708–9787
per evidence-record.md). verdicts/CB3.json was corrected with the
detail_rule_check block: overall PASS, score_after=Full.
Cumulative G7 score after this session: 45 of 48 Full.

## Honesty notes
- The CB3-verdict.json deposited earlier in proof-cb3/ is a LATER
  round-16 re-judging of CB3 (task FO-DROP-1797027662672, also PASS),
  not the round-3 verdict file as written by this session. The round-3
  primary evidence is witness-seg-round3.log + evidence-record.md,
  both deposited here.
- Rounds 1–2 are failures of harness/build, preserved here in full
  (drivers, diag scripts, run logs, witness segments and full logs);
  only round 3 is banked as proof.
- The jump-pulse defect means jar 2f461bba's flat-ground crit path was
  NOT proven by this session; the conversion rests on the mid-fall
  transition geometry described above.

## Cleanup
Lane blocks removed, target killed, body disconnected and client closed,
mirror stopped via RCON and verified dead (as found at session start);
mirror config/jars never modified; live server untouched.

## Deposited artifact set (this directory)
FULL-WRITE-UP-CB3-CONVERSION-SESSION.md (this file), PROGRESS.md
(session), minimal-evidence.md, evidence-record.md, jar-verify.txt,
driver_cb3.py, driver_cb3b.py, diag1.py, diag2.py, diag3.py, diag4.py,
run-round1.log, run-round2.log, run-round3.log,
witness-seg-round2.log, witness-seg-round3.log,
witness-full-round2.log, witness-full-round3.log,
witness-baseline-round2.txt, witness-baseline-round3.txt,
client-launch.log.
