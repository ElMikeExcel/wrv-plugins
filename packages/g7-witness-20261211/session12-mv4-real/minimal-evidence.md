# Minimal evidence FO-DROP-1797060041086 (gen 1, attempt 1)
Task: IrisWitness 1.1.0 / MV4 — build jar on Homebase, install on mirror, run MV4 real session 3/3.
Applied and verified 2026-12-12:
- Build: IrisWitness-1.1.0.jar sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06 (12,382 B) — already built by FO-DROP-1797028168654 attempt 5 against Paper API 1.21.4 (Duet's build_and_check.sh path/package guesses do not match the real project; equivalent checks re-run on the real jar this run: plugin.yml 1.1.0, @EventHandler onJump(PlayerJumpEvent), class strings JUMP/CLIMB — all PASS).
- Mirror install: jar present in mirror plugins with matching hash (PC read-back) and RCON "IrisWitness version 1.1.0" live; installed 2026-12-12T03:32:27Z via failsafe packet 2026-12-11-iriswitness-1.1.0. Mirror only; live untouched.
- MV4 real session: 3 of 3 PASS on build 01af694e — witness.log lines 9735-9780, JUMP->CLIMB in order in every run, deltas 5/7/11 ticks (60s limit not a factor); climb event name is CLIMB (not LADDER). Full record: work-FO-DROP-1797060041086/evidence-record.md + session4.log + witness.log.
- Fixes found en route: close_screen required (join Server Menu suppresses all body keys); G7 ladder staging needs facing=west for the x=6 support wall or the player cannot enter the ladder block.
Legs banked: build-jar-verified, mirror-install-verified, MV4-run1, MV4-run2, MV4-run3 (see evidence-record.md).
Paperwork still owed (filed as follow-on drops): (1) file the Duet MANIFEST-entry for IrisWitness 1.1.0 in wrv-install-queue MANIFEST.md now that mirror 3/3 passed + update body-tally/verdict set MV4 Partial->Full; (2) full evidence write-up + GitHub records deposit incl. ladder-facing and close-screen staging notes for the G7 driver.
