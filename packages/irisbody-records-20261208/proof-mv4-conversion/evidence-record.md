# Evidence record FO-DROP-1797060041086 — IrisWitness 1.1.0 / MV4 real session
Build under test: IrisWitness-1.1.0.jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 (mirror, RCON-verified "IrisWitness version 1.1.0"; jar hash verified on the PC mirror plugins folder this run)
Rig: mirror C:\Users\MikeExcel\wrv-testserver\server (Paper 26.3-273, already running at run start, 0 players), ExcelTestMode v6, IrisBody client on VM via tailscale forwarders. Live server untouched.

Duet guesses resolved (REPLY.md flags):
- Climb name: CLIMB — WitnessListener logs plugin.log("CLIMB", ...) when feet block is LADDER/VINE/SCAFFOLDING. NOT "LADDER" as the event name.
- Paper lib path: Duet build_and_check.sh guesses are wrong for the real project (script expects com/minecraftwrv/iriswitness + lib/paper-api-1.21.1-R0.1-SNAPSHOT.jar). Real project: com.excelmc.iriswitness, Paper API 1.21.4, JDK25 javac --release 21. Equivalent checks run on the real jar this run: plugin.yml version 1.1.0 PASS; @EventHandler onJump(PlayerJumpEvent) present in source + PlayerJumpEvent/JUMP/CLIMB strings in WitnessListener.class PASS; desk proof 11/11 was Duet's.
- 60s limit: real runs fired JUMP->CLIMB in 5, 7, 11 ticks (<1s). Limit not a factor.
- Loose order: extra JUMP/MOVE_DISTANCE events appear in every real window and do not stop MV4 (judged with the standard in-order rule).

Session findings (driver/staging, not witness):
- v1 zero movement: join "Server Menu" ContainerScreen was open; BodyCore suppresses ALL keys while a screen is open (NPC1 lesson). Fix: close_screen.
- v2/v3: JUMP fired (new 1.1.0 handler proven) but CLIMB never fired: G7 stage_world ladder[facing=east] on support x=6 presents its panel to the west and blocks entry at x=4.7 (feet block x=4). Fix: ladder[facing=west] — player enters the ladder block, CLIMB fires.
- v4 (session4.log): all 3 runs entered the ladder (x=5.51) and climbed to y~109.

LEG build-jar-verified proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T07:24:00Z
LEG mirror-install-verified proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T07:28:00Z
LEG MV4-run1 proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T07:47:00Z
LEG MV4-run2 proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T07:47:00Z
LEG MV4-run3 proven on build 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 at 2026-12-12T07:48:00Z
MV4 REAL SESSION: 3 of 3 PASS — witness.log lines 9735-9780 (ticks 310806-311272), JUMP->CLIMB deltas 5/7/11 ticks. MV4 now counts toward the body tally (was the last witness-blocked Partial: 1.0.0 d51e672a had no JUMP emitter).
