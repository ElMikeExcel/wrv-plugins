# G4 session proof — full evidence write-up (Dec 15, 2026)

Task of record: FO-DROP-1797357172794 (session proof). Paperwork task:
FO-DROP-1797357743661. Driver: g4_proof.py v2 (Duet rework, landed locally
Dec 15, 2026). Venue: VM harness staging server (game port 25711, RCON
127.0.0.1:25511), one continuous session lane. This is a staging proof, not
a live-server or mirror proof.

## Verdict

5 of 5 legs PROVEN on IrisBody build
`63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d`
(the Dec 14 IrisBody reinstall jar; sha256 verified in place in the VM
BodyProof client mods before the run). Final driver exit code 0 at
2026-12-15T18:01:46Z.

| Leg | At (UTC) | Result detail |
|---|---|---|
| tools_present | 18:01:44Z | 40 tools enumerated, including swap_hands, pick_block, place_block |
| in_world | 18:01:44Z | Body in world at [5.5, 99.0, 6.5], survival |
| swap_hands | 18:01:45Z | Furnace/torch swapped main<->off and back; client and server counts agree both ways (main 5/off 4, then main 4/off 5) |
| place_block | 18:01:45Z | Furnace placed, server block present, spec `minecraft:furnace[facing=east]`, server count 3 after placement |
| pick_block | 18:01:46Z | Emerald block picked to main hand (server_main 1), target block still present, held totals consistent |

Full machine evidence in this folder: `legs.txt` (one banked LEG line per
leg, all carrying the build hash), `summary.json` (per-leg detail),
`calls.jsonl` (driver call log), `SEAL.txt` (sha256 of calls/legs/summary),
`probe.txt` + `probe/` (post-run get_state probe: 40 tools, in_world true).

## Staging setup

- Staging `server.properties` matched to the driver: `enable-rcon=true`,
  `rcon.port=25511`; the RCON password was set in server.properties only
  and is never recorded in any evidence file. Backup kept as
  `server.properties.bak-g4-20261215` in the origin work dir. Boot log line:
  "RCON running on 0.0.0.0:25511".
- `G4_BUILD`/`G4_JAR` pinned to build 63b08c0b (above). The prior client
  jar (c879…) was backed up in the origin work dir before install.
- Session log (`session.log` in this folder) shows the final evidence
  directory accumulated three driver launches in the successful pass
  sequence: exit 2 (blocker), exit 1 (a leg failed), then exit 0 (all
  proven). The two earlier failed full runs are preserved separately in
  the origin work dir as `g4-evidence-run1/` (STAGE blocker) and
  `g4-evidence-run2/` (place facing=north, see Deviation 2).

## Deviation 1 — driver Count: regex patch (disclosed)

Paper 26.3 RCON returns item counts as `Count: N` (capital C). The landed
driver v2 parsed lowercase `count:` in `Server.test()`, so `items()`
always returned 1 and the x4/x5 staging checks could never pass.

Fix applied locally before the passing run: exactly one change, adding
`re.IGNORECASE` to that one regex (line 354 of the landed driver).

- Original driver sha256: `f493ccde…` (preserved in the origin work dir as
  `g4_proof.py.orig-f493ccde`)
- Patched driver sha256:
  `85d4cf32ed074cb2cb83e7873ffc3574d21bf92342607ab72ec4a997c02a51f9`
  (deposited in this folder as `g4_proof.py`)
- Driver selftest after the patch: 29/29 passed.
- A separate notice task (FO-DROP-1797357743662 /
  NX-FO-DROP-1797357172794-NOTICE) delivered the fix notice to the
  driver owner / Duet; folding it into Duet's Drive source is the
  driver owner's action. The Duet delivery mirror copy still carried the
  original f493ccde driver at notice time.

## Deviation 2 — plan spawn.yaw 90 (disclosed)

`place_block`'s in-call `look()` does not sync to the server before
placement, so on run 2 the furnace faced north (the stale teleport yaw).
The workaround was plan-only, no driver change: `g4_plan.json`
`spawn.yaw` 0.0 -> 90.0, so staging faces the player west (the plan's
`place_facing`), and the placed furnace then faces east as the leg
expects. The deposited `g4_plan.json` (sha256
`33eee7179360785f2135516061736858bc1168dfc448577487e199d873096e98`)
carries yaw 90.0. A driver-level fix for the facing sync race is still
owed by the driver owner; it is stated as owed in the Duet notice, not
claimed here.

## Cleanup

Staging server stopped via RCON stop after the proof; ports 25511/25711
closed; BodyProof client closed (origin PROGRESS stage 5).

## Provenance

Origin evidence (fleet):
`hidden_files/fleet/work-FO-DROP-1797357172794/` — `g4-evidence/`
(legs.txt, summary.json, calls.jsonl, SEAL.txt, session.log, probe),
`g4-evidence-run1/`, `g4-evidence-run2/`,
`minimal-evidence-FO-DROP-1797357172794.md`, PROGRESS.md.
Landed driver folder:
`hidden_files/fleet/work-NX-FO-DROP-1797015474987-DUET-REWORK-G4/`
(g4_proof.py 85d4cf32…, g4_plan.json, run_g4_proof.sh — deposited here;
the runner takes the RCON password from the `G4_RCON_PASSWORD`
environment variable, no secret is in any deposited file).
