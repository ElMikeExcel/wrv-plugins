# PROGRESS FO-DROP-1797060041086 gen=1 attempt1 — IrisWitness 1.1.0 / MV4 real session 3/3
- [x] Gen=1, heartbeat ok (lease 07:31Z). RETRY: NO. No prior work dir — fresh, no banked legs.
- [x] REPLY.md read: Duet FINISH, desk 11/11. Guesses resolved at desk: climb log name = CLIMB (WitnessListener line 89 logs "CLIMB"; LADDER/VINE/SCAFFOLDING are block triggers); onJump(PlayerJumpEvent) @EventHandler present; version 1.1.0 in plugin.yml.
- [x] Duet build_and_check.sh layout guesses WRONG vs real project: script expects src/main/java/com/minecraftwrv/iriswitness + lib/paper-api-1.21.1; real project is com.excelmc.iriswitness, Paper API 1.21.4, JDK25 --release 21. Jar ALREADY built by FO-DROP-1797028168654 attempt5: IrisWitness-1.1.0.jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 (12382 B), packet ~/workspace/wrv-install-queue/packets/2026-12-11-iriswitness-1.1.0/, INSTALLED.txt: installed 2026-12-12T03:32:27Z via failsafe 20261211-2129 (mirror/staging only).
- [x] Verify jar checks equivalently on real jar (strings JUMP/CLIMB, plugin.yml 1.1.0) + verify mirror carries hash 01af694e
- [x] Session reset + mirror boot (if down), body join
- [x] MV4 x3: stage ladder wall (driver stage_world geometry), heal_tp(3,101,5) BEFORE mark, polled move forward+jump to ladder, JUMP->CLIMB in window, judge 3/3
- [x] Cleanup mirror as-found, minimal evidence, seal, poke
