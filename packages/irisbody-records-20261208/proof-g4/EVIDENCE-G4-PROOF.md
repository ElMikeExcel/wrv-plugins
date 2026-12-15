# Full evidence write-up — G4 session proof (FO-DROP-1797357172794)

Task: NX-FO-DROP-1797357172794-PAPERWORK-G4-PROOF-FULL-EVIDENCE-WRITE-UP-AND-GITHUB-RECORDS-DEPOSIT-INCL-BOTH-DEVIATION
Source proof task: FO-DROP-1797357172794 — G4 session proof (swap / pick / place incl. furnace leg), driver g4_proof v2, VM harness staging.
Result: PASSED, 5 of 5 legs proven, driver exit 0, one continuous session lane.
Build under test: IrisBody jar sha256 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d (Dec 14 reinstall jar, pinned via G4_BUILD/G4_JAR, hash verified in the VM BodyProof client mods; prior c879 jar backed up in the source work dir).

## Legs (passing run, 2026-12-15T18:01:44-46Z)
- tools_present PROVEN 18:01:44Z — 40 tools reported (attack, click_slot, pick_block, place_block, swap_hands, swap_slots, and 34 more; full list in summary.json).
- in_world PROVEN 18:01:44Z — pos [5.5, 99.0, 6.5], survival.
- swap_hands PROVEN 18:01:45Z — main minecraft:furnace x4 / off minecraft:torch x5 swapped and swapped back, server counts confirmed both ways (5/4 then 4/5).
- place_block PROVEN 18:01:45Z — furnace placed, server spec minecraft:furnace[facing=east], server_count 3 after placement, crosshair ok.
- pick_block PROVEN 18:01:46Z — emerald_block picked to mainhand (server_main 1), target block still present, held totals confirmed.

## Staging setup
- VM harness staging server: server.properties matched to the driver (enable-rcon=true, rcon.port=25511, RCON password set in server.properties only, value never recorded in any evidence; game port 25711). Boot log: "RCON running on 0.0.0.0:25511". Backup: server.properties.bak-g4-20261215.
- Session reset: staging server via staging_supervisor.py, Xvfb :99, fresh client launch. Driver v2 selftest 29/29 before and after the deviation-1 patch.
- Cleanup after the passing run: staging server stopped via RCON stop, ports 25511/25711 closed, client closed.

## Failed runs preserved (not hidden)
- Run 1 (g4-evidence-run1/): tools_present + in_world proven 17:58:46Z, then BLOCKER STAGE — swap_hands staging did not take after 2 tries (mainhand not furnace x4, offhand not torch x5). Root cause was deviation 1 below.
- Run 2 (g4-evidence-run2/): swap_hands proven, place_block FAILED 18:00:18Z — placed with facing=north, wanted east. Root cause was deviation 2 below. pick_block still proven in that run.

## Deviation 1 — driver Count: parsing patch (APPLIED, verified)
- Bug: g4_proof.py Server.test() parsed RCON output with a case-sensitive lowercase regex r"count:\s*(\d+)". Paper 26.3 RCON returns "Count: N" (capital C), so the match always failed, test() fell back to count=1, items() always returned 1, and inventory staging for x4 furnace / x5 torch could never verify — this is what blocked run 1.
- Fix: exactly one line, line 354 of the landed driver: add re.IGNORECASE to that regex.
- Original driver sha256 f493ccdeedbfa5a5880fe8ebb5b583a69304c80d96dddecff6560ee4511ab581 (preserved in source work dir as g4_proof.py.orig-f493ccde). Patched driver sha256 85d4cf32ed074cb2cb83e7873ffc3574d21bf92342607ab72ec4a997c02a51f9, selftest 29/29 after patch, and the full proof passed 5/5 with it. Verified again by this paperwork lane Dec 15: landed driver hash matches and line 354 carries re.IGNORECASE.
- Upstream status: a Duet driver-fix notice covering this fix was filed as a sibling task (NX-FO-DROP-1797357172794-NOTICE-DUET-DRIVER-FIX); folding it into Duet's Drive source is the driver owner's action.

## Deviation 2 — place_block facing sync race (WORKAROUND applied, driver fix still owed)
- Bug: place_block's in-call look() does not sync to the server before placement, so the furnace inherited the stale teleport yaw (0, south-facing state) and placed facing=north in run 2.
- Workaround (plan only, no driver change): g4_plan.json spawn.yaw 0.0 -> 90.0, so the player already faces west at staging (the plan's intended place_facing), and the placed furnace correctly reads minecraft:furnace[facing=east]. Verified by this paperwork lane Dec 15: landed g4_plan.json spawn.yaw=90.0.
- Driver fix still owed: in place_block, after look/look_at, wait for / verify server-side yaw matches the requested facing (bounded poll/timeout) before placing. Until that lands, spawn.yaw=90.0 stays in the plan.

## Evidence package (hashes, passing run)
- legs.txt sha256 5cc225a71acb8affe9786af5b7a0c047ea7ef3b7b5371161b86269dab7aeca97
- summary.json sha256 6d48db8ad6983f47d26f961c9d642d57dadfcfee238048fd6408cdec10685b88
- calls.jsonl sha256 8692a0cd9213c8aec5d8782cc9ea55c5c1bcfdfced4b2b7a823536548c480fd8 (83 lines)
- SEAL.txt sha256 72c7e914e3caa90e25e03833135e75b1b80b223dda1598b2230dbbcea5fcfc23
- Source location: fleet/work-FO-DROP-1797357172794/g4-evidence/ (+ g4-evidence-run1/, g4-evidence-run2/ for the failed runs, and minimal-evidence-FO-DROP-1797357172794.md).
- Scrub note: evidence files contain no RCON password or other secret (checked by grep in this lane). run_proof.sh is NOT deposited anywhere because it carries the RCON password in an environment variable.

## Records deposit
This write-up and the G4 evidence files are deposited in the local IrisBody records package (irisbody-records-20261208, proof-g4/) with SHA256SUMS + FILE-LIST regenerated and verified. GitHub deposit of that refreshed package runs via Homebase native git only, filed as a follow-on drop by this lane (per G3/CB3 precedent: a VM lane does not do GitHub writes).
