# RECEIPTS — ExcelEMFixes v70 re-base (Dec 5, 2026)

Lane: WRV build worker, Board Supervisor run 1584.
Claim handle: drop-1796462686753.json, claimer board-supervisor,
run 1584, item P-ROAD-AUDIT-D3-VAMPIRE-BAND-20261204
(claimed 2026-12-05T09:25:17Z).

## G1 live-premise receipt (fresh pull, this lane)

- Bridge router probe 2026-12-05T09:25Z: all transports UP
  (chisel up, no fallback used for the copy).
- Live `D:\muse-servers\wrv\plugins\ExcelEMFixes-v69.jar`
  copied via bridge copy 2026-12-05T09:27Z to
  ~/workspace/board-r1584-wave/v70-live-pull/ExcelEMFixes-v69-live.jar
  = 1,359,085 B / SHA-256
  216d59dcead6e64bdae71bd75eba24ee67d734dedfa957a32a5e1233f6ca1e2a
  — matches the expected live v69 gate exactly.
- Bundled entry extracted from that fresh pull:
  expansions-releases.yml = 58,741 B / SHA-256
  e52ee1339f047bc284ef3081986bf95dc54478b5ea3b25760ba7018852e6cd74
  — matches the expected live bundled entry exactly.
  Pull copy: ~/workspace/board-r1584-wave/v70-live-pull/
  expansions-releases-live.yml

## Base-identity checks (before replacing proposer sources)

- v70 tree Watcher.java (v69 tree copy) = 81bfd418a948266277da
  ad793273b0a10b43190cc58bdfd831f6128505938020 — byte-identical
  to the fold v62 tree copy (same hash).
- v70 tree ReleaseService.java (v69 tree copy) =
  00fea18a662817e1b3e1d3340dfb740ed195ec494da8cecc095f71a8c101f071
  — byte-identical to the fold v62 tree copy (same hash).
- After drop-in: Watcher.java = cccd84d9e0ccf1132f7579b09317ed8
  4aaee8b9da0f13f62572ddd4fcf6cdc65 (staged hash);
  ReleaseService.java = 0e81d327dbc926473697c55f827da89b718a7d
  6b651b4b581d81ce55ec386a6d (staged hash).

## Releases data verification

- New bundled expansions-releases.yml (live base + band edits):
  59,793 B / SHA-256
  3c3f869b68e6c0f5f9f88025696e746b57e063f9621082f009c9eb33d88decf3
- diff vs the fresh live entry: ONLY the M-27, M-28, M-29 band
  blocks change (17 lines: M-27 band_max 150->200 + source/note/
  text/trigger; M-28 band_min/max null/null -> 120/140 + source/
  note/text/trigger; M-29 band_min/max 100/150 -> 140/180 +
  source/note/text/trigger). Storyline order + M-43 text from
  the live entry are preserved. YAML parse verified.

## Candidate

- ExcelEMFixes-v70.jar = 1,369,951 B / SHA-256
  14b1a61dc179aa1dcae786ac49aa367db76d054129b3535a51764ea6f5d04c12
- Built twice, byte-identical (deterministic build).
- Jar contents verified: plugin.yml version v70; bundled
  expansions-releases.yml = the new file above (same hash);
  bundled config.yml line 2861 reads M-27 Diamond (100-200).
