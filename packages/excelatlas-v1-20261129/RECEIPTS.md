# RECEIPTS — ExcelAtlas v1 (async chunk-load fix) build, Nov 28, 2026

Full SHA-256 hashes for every artifact in this folder. First-8 values are
quoted in BUILD-RECORD.md and INSTALL-PACKET.md; full values live here.

## Candidate + deterministic rebuild

- `ExcelAtlas-v1.jar` — 42,007 B
  SHA-256: `005c786a7b7f6b14cf26afce142639c27a3c7537551e904c0fcce9969a08678f`
- `ExcelAtlas-v1-repro.jar` — 42,007 B, byte-identical to the candidate (`cmp` passed)
  SHA-256: `005c786a7b7f6b14cf26afce142639c27a3c7537551e904c0fcce9969a08678f`

## Build inputs pinned

- ExcelItems 0.1.0 (compile + rig pin): `85dbb9ea001bfe020aa33cb2db37228e3e8b21a4645a91b026c2cef6dc58685d`
  (path: `~/workspace/excelitems-build-20261118/ExcelItems-0.1.0.jar`)
- Paper API compile surface: paper-api-26.3.build.231-stable.jar (house recipe in local-build.sh)
- Paper rig: paper-26.2-123 (`~/workspace/exceldragontrial/rig-012/paper-26.2-123.jar`, primed copy)

## Rig evidence

- `rig/vm-rig-boot.log` — 20,183 B
  SHA-256: `e1d3049e63d3ffd697511efd4eeb6be1e565918a74aecd31c0cc5c150a70e7f4`

## Live-premise receipts (G1 — same-day pull, Nov 28, 2026)

Source: nightly plugin-audit pull `~/workspace/plugin-audit/pulls/20261128-040919/`
(panel-CF route, WRV Panel file API read-only GETs, PULL-RECEIPT.json present;
95 jars / 122 folders / 70 logs; pull ran 04:09–04:22 CT Nov 28, 2026).

- Live `plugins/ExcelAtlas-0.1.0.jar` — 38,441 B /
  SHA-256 `200b16e486b53749adf2c317ac398e83d649682d3f259839c32fef67dbfb2c04`
  (census-remote.json in the pull; independently re-hashed from the pulled copy —
  identical, and identical to the 0.1.0 build of record).
- Live `plugins/ExcelItems-0.1.0.jar` — 20,214 B /
  SHA-256 `85dbb9ea001bfe020aa33cb2db37228e3e8b21a4645a91b026c2cef6dc58685d`
  (census-remote.json in the pull — matches the build pin exactly).
- Live Paper: 26.3-256 — pull `logs/latest.log` boot line `[03:19:58]` Nov 28, 2026:
  "This server is running Paper version 26.3-256-main@1eda666 (Implementing API
  version 26.3.build.256-stable)"; the same boot lists ExcelAtlas 0.1.0 enabled.
- Defect evidence: `~/workspace/plugin-audit-2026-11-28/REPORT.md` finding 2 —
  two Paper Watchdog dumps in 2026-11-27-3.log.gz (07:53:32 and 07:56:13 CT
  Nov 27, 2026), server thread TIMED_WAITING in TerrainSampler.samplePixel
  (TerrainSampler.java:38) -> CraftWorld.getHighestBlockYAt ->
  ServerChunkCache.syncLoad, on overworld chunks (4,29) and (67,24).
