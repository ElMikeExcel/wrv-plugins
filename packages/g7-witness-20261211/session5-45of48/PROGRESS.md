# PROGRESS FO-DROP-1797024473073 attempt 1 gen=1
Task: ONE mirror config window for LF2 + MV9 on IrisWitness d51e672a: disable ExcelDowned-1.0.7.jar + ExcelDeathProtection-0.2.2.jar (.disabled), allow-nether=true on MIRROR, restart mirror, LF2 + MV9 x3 each in MARK windows judged by run_probe.py, restore jars + allow-nether, stop mirror.
Banked already: nothing for THIS task. Predecessor FO-DROP-1797021053479: 43/48 Full; LF2/MV9 not attempted, route diagnosed.
Findings at start (verified live on PC via SSH 2026-12-11 ~15:52 CT):
- Mirror DOWN (no 25566/25511 listener on PC; only live 25510 + ViaProxy). Mirror dir C:\Users\mikeexcel\wrv-testserver\server, starter schtasks WRV-G7-Mirror-1797013295532 -> start-g7.cmd.
- Mirror server.properties allow-nether is ALREADY true (verified twice) — predecessor's /tmp/g7-server.properties copy said false (stale/other copy). Task note says restore to false; intent = restore ORIGINAL state, so restore will return it to true (its found value) and the discrepancy is recorded in evidence.
- Active jars present: ExcelDowned-1.0.7.jar, ExcelDeathProtection-0.2.2.jar, IrisWitness-1.0.0.jar.
- [x] Stage 0: session reset — forwarders up, mirror config window applied (jars .disabled, allow-nether=true), mirror restart, jar sha verify, body join, witness baseline
- [x] Stage 1: LF2 x3 (lethal fall -> DAMAGE_TAKEN + DEATH), judge, bank LEG
- [x] Stage 2: MV9 x3 (proper 4x5 portal lit pre-window, in-window flint use INTERACT_BLOCK + walk-in WORLD_CHANGE), judge, bank LEG
- [x] Stage 3: restore jars + allow-nether original, mirror stop + verify, body close
- [x] Stage 4: minimal evidence, follow-on drops for owed paperwork / still-Partial, seal, poke
