# Minimal substance evidence — FO-DROP-1797357172794
Task: G4 session proof (swap/pick/place incl furnace leg), driver v2, VM harness staging.
Applied and verified:
- Staging server.properties matched to driver: enable-rcon=true, rcon.port=25511, password set (value never recorded here); game port 25711. Boot log line: RCON running on 0.0.0.0:25511.
- G4_BUILD/G4_JAR pinned to Dec 14 IrisBody reinstall jar sha256 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d, installed into VM BodyProof client mods (hash verified in place).
- Run: g4_proof.py v2 via run_g4_proof.sh, one continuous session lane, driver exit 0.
LEG tools_present proven on build 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d at 2026-12-15T18:01:44Z
LEG in_world proven on build 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d at 2026-12-15T18:01:44Z
LEG swap_hands proven on build 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d at 2026-12-15T18:01:45Z
LEG place_block proven on build 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d at 2026-12-15T18:01:45Z
LEG pick_block proven on build 63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d at 2026-12-15T18:01:46Z
Full evidence: work-FO-DROP-1797357172794/g4-evidence/ (legs.txt, summary.json, calls.jsonl, SEAL.txt with hashes); failed runs preserved in g4-evidence-run1/ and g4-evidence-run2/.
Deviations disclosed: (1) one-regex driver patch (re.IGNORECASE for "Count:" parsing; Paper 26.3 capitalizes Count) — patched driver sha256 85d4cf32ed074cb2cb83e7873ffc3574d21bf92342607ab72ec4a997c02a51f9, original f493ccde copy preserved in work dir, selftest 29/29 after patch; (2) g4_plan.json spawn.yaw 0.0->90.0 so staging faces the player west (plan place_facing) because place_block's in-call look does not sync before placement.
Cleanup: staging server stopped, ports 25511/25711 closed, client closed.
Paperwork still owed (filed as follow-on drops, NOT done by this worker): full evidence write-up + records/GitHub deposit of the G4 proof package including the two deviations, and a Duet/upstream notice that driver v2 needs the Count: parsing fix.
