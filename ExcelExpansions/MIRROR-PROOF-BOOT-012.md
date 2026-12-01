# MIRROR BOOT PROOF — ExcelExpansions 0.1.2 (Dec 1, 2026, mirror only)
Mirror: PC test server C:\Users\MikeExcel\wrv-testserver\server (Paper 26.3).
Procedure: MIRROR-BOOT-PROCEDURE.md — ExcelRestartCountdown-1.2.0.jar held
(.held) for both boots; DungeonRig.jar is absent from the mirror plugins
folder (its plugin rides inside another jar and cannot be held — noted).
ExcelExpansions-0.1.0.jar held during the proof; everything restored
byte-identical after (verified below). PC quiet mode: inactive.

## Boot 1 (16:16 CT) — refresh-path evidence
Staged: 0.1.2 jar (hash-verified on the PC: 38fee0cd…), config with
dynamic-floor "25", v2 level-store fixture (live roster of record:
Jester HLK 25 / 1500 min, Marvin HLK 25 / 1200 min, Mike x2 excluded,
Rylie 900 min, Kailey 45 min), release-state fixture (8 released rows
matching the live pull). Boot clean: "ExcelExpansions 0.1.2: 57
manifest rows loaded; level store: 6 players; release state: 8 rows
off initial; dynamic floor: 25", Done (25.041s).
RESULT: no proposal — CORRECT behavior: the 40-tick store refresh read
the mirror's own EliteMobs player_data.db and overwrote the fixture
band signals with the mirror-local values (Jester HLK 22, Marvin HLK
23 — the stale mirror DB), so at floor 25 the in-band count was 0/2.
Window minutes, names and exclusions survived the refresh exactly as
designed. This boot proves the refresh path cannot be fooled by a
staged store file.

## Boot 2 (16:21 CT) — watcher proof with the EM source isolated
Same staging, one change: config level-store.em-db-path pointed at an
absent file (player_data-ABSENT-ee012.db) so the fixture's named EM
signals stand (host logged "EM read skipped: player_data.db not
found … last-known signals retained" — the designed fallback).
Evidence lines (mirror-boot2-evidence.txt, pulled from the mirror log):
- [16:21:23] Enabling ExcelExpansions v0.1.2
- [16:21:23] ExcelExpansions 0.1.2: 57 manifest rows loaded; level
  store: 6 players; release state: 8 rows off initial; dynamic floor: 25
- [16:21:28] Done (23.719s)! For help, type "help"
- [16:22:29] [ExcelExpansions] PROPOSAL RELEASE M-03 The Catacombs -
  2 of 2 active person(s) in band | tap: /excelexpansions tap M-03 d4445e4a51
- SEVERE count in the boot log: 0 (script count over latest.log)
- Post-tick release-state.txt: M-03|proposed|…|d4445e4a51|proposed:
  2 of 2 active person(s) in band — PROPOSED, NOT RELEASED (no
  auto-release; Mike's tap still gates).

## Restore (verified)
Mirror stopped via RCON stop (both boots). After boot 2: 0.1.2 jar
removed, release-state.txt removed (absent at baseline),
config.yml + level-store.txt restored from the pre-boot copies,
both .held jars renamed back (0 .held files remain). Hashes verified:
0.1.0 jar 3a36001d… = baseline, config a4410d1b… = baseline,
level-store 0c2f4f0b… = baseline. The live server was never touched.
