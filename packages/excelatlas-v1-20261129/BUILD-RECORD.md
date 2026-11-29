# BUILD RECORD — ExcelAtlas v1 (async chunk-load fix)

- Date: Sat Nov 28, 2026. Lane: ExcelAtlas async fix (plugin-audit follow-on).
- Authority: nightly plugin audit 2026-11-28, finding 2 (MEDIUM, new) —
  `~/workspace/plugin-audit-2026-11-28/REPORT.md`. No decision needed from
  Mike per the audit ("Needs: a build lane for ExcelAtlas").
- Source tree: copied from the 0.1.0 build of record
  (`~/workspace/excelatlas-010-build-20261119/`) into this folder, then
  modified here. The 0.1.0 folder is untouched.
- Version: **ExcelAtlas v1** — first release under the plain v-number rule
  (D247): 0.1.0's last moving number is 0, counting on gives v1. Jar name
  `ExcelAtlas-v1.jar`, plugin.yml version `v1`.

## Claim (written first, evidence below)

```text
BUILT + FILED — ExcelAtlas v1 (async chunk-load fix)
  Candidate: ExcelAtlas-v1.jar — 42,007 B /
    SHA-256 005c786a7b7f6b14cf26afce142639c27a3c7537551e904c0fcce9969a08678f
  Build ID: EXC-ATLAS-v1-WRV-20261128-01-atlasasync1
  Tests: 53/53 PASS (44 legacy + 9 new; double-build byte-identical,
    fingerprint gate PASS)
  Load check: VM-local Paper 26.2 rig — Done (77.904s), SEVERE 0,
    ready line verbatim, clean stop
  Status: BUILT + FILED (MANIFEST PENDING stub, Nov 28, 2026).
    NOT installed — the failsafe owns the install.
```

## The defect

0.1.0's tile build ran synchronously on the main thread inside
AtlasRenderTask: `TerrainSampler.buildTile(world, key)` sampled every
pixel from the live world (`World.getHighestBlockYAt` +
`World.getBlockAt`). A tile reaching into unloaded chunks made those
calls fall into `ServerChunkCache.syncLoad`, parking the server thread
until the chunk arrived. Evidence: two Paper Watchdog dumps on
Nov 27, 2026 (07:53:32 and 07:56:13 CT), both TIMED_WAITING in
`TerrainSampler.samplePixel (TerrainSampler.java:38)` ->
`CraftWorld.getHighestBlockYAt` -> `ServerChunkCache.syncLoad`,
waiting on overworld spawn-status chunks (4,29) and (67,24) — a
10-second+ freeze each, felt by anyone online.

## The fix — exact call sites changed

1. **`TerrainSampler.java` (rewritten)** — the synchronous entry points
   `buildTile(World, TileKey)` and `samplePixel(World, ...)` are GONE;
   no code path in the plugin reads a live block anymore.
   - `chunksForTile(TileKey)` (new): the chunk set a tile needs — every
     chunk under the tile's square PLUS the chunks under the northern
     neighbour row (blockZ - bpp) that relief shading reads.
   - `buildTileAsync(World, TileKey)` (new): requests each chunk via
     `World.getChunkAtAsync(cx, cz, true)` (Paper's async loader —
     loads/generates off the main thread), freezes each delivered chunk
     into an immutable `ChunkSnapshot` (`getChunkSnapshot(true, false,
     false)`), then samples in `CompletableFuture.thenApplyAsync` —
     off the main thread, snapshots only. If any chunk future yields
     null, the build completes with **null = not ready**; a failed load
     completes it exceptionally. Either way the tile pass is skipped,
     never waited on.
   - `buildTile(Map<Long, ChunkView>, TileKey, minHeight, maxHeight)`
     (new): the pure sampling core; returns null up front when any
     needed chunk view is missing. `samplePixel` keeps the 0.1.0 math
     verbatim (base colours, relief via TerrainShading, water depth
     capped at 12, floor-colour blend) but reads through `ChunkView`.
     One deliberate clamp: y outside [minHeight, maxHeight) reads as
     AIR — the live world returns the NMS air default there while the
     snapshot API throws; the clamp keeps sampled output identical.
2. **`ChunkView.java` (new)** — read-only per-chunk interface
   (`highestBlockYAt`, `blockTypeAt`, chunk-local coords) with
   `SnapshotChunkView` over a `ChunkSnapshot`. `ChunkSnapshot`
   highest-block semantics match the World's ("highest non-air"),
   so heights — and therefore relief and water shading — are unchanged.
3. **`ExcelAtlas.java`** — new `inFlightTiles` concurrent set +
   `startTileBuild(TileKey)`: marks the tile in flight, runs
   `TerrainSampler.buildTileAsync`, and on completion (off-thread)
   clears the mark and puts pixels into the (synchronized) TileCache;
   null/exception = tile stays uncached, one warning line on failure.
   `requestTileBuild` now also skips in-flight tiles (no duplicate
   async builds of the same tile).
4. **`AtlasRenderTask.java`** — the per-tick block that built a tile
   synchronously now only STARTS one async build per tick (the 0.1.0
   budget is preserved as a start-rate budget). Everything else in the
   task (holder scan, refresh, signature gate, action bar) is unchanged.
5. **Version knobs** — `plugin.yml` version `v1`, `BuildInfo`
   VERSION/BUILD_DATE/BUILD_ID/BUILD_TAG, `local-build.sh` knobs,
   config.yml header comment. No config keys added or changed; no
   WRV-specific values anywhere (fleet Excel* conventions kept).

Untouched: AtlasRenderer (already cache-only), AtlasListener,
AtlasCommands, AtlasSettingsMenu, AtlasItem, AtlasPlayerState, all of
`core/` (TileCache, TileKey, ZoomLevel, TerrainShading, MapCompositor,
MarkerClamp, PlayerArrow, ActionBarInfo, AtlasSettings).

## How the async flow works (end to end)

Holder's tile missing -> render task / renderer calls
`requestTileBuild` (queued, deduped against cache + queue + in-flight)
-> next tick starts ONE build -> `getChunkAtAsync` per needed chunk
(Paper chunk system loads them on its own threads; already-loaded
chunks complete immediately) -> each chunk snapshotted -> all futures
joined with `CompletableFuture.allOf` -> sampling runs async on the
snapshots -> `TileCache.put` -> the holder's next refresh sees the tile
and sends the frame. While a tile is not ready the map shows the same
grey placeholder 0.1.0 showed for unbuilt tiles. Worst case for a
not-ready tile: it is re-requested on a later refresh and built when
its chunks arrive — the server thread never waits at any point.

## Tests

- Suite: plain-JVM JUnit 5 via `bash local-build.sh` (JDK 25,
  `--release 21`, same house recipe + pins as 0.1.0).
- Result: **53/53 PASS** (12 containers, 0 failed). No pre-existing
  failures: the 0.1.0 suite was 44/44 and all 44 still pass unchanged.
- New: `tests/com/winkreyes/excelatlas/TerrainSamplerTest.java` (9) —
  chunk-set coverage at closest/widest zoom incl. the northern strip
  and negative origins; chunkPack uniqueness; flat-grass tile equals
  the legacy shading output pixel for pixel; missing chunk view ->
  null (defer, never guess); relief reads the strip chunk (first row
  darkens against higher northern ground); water column shades by
  depth-to-floor with the legacy blend; out-of-height reads as air
  instead of throwing.
- Compile warnings: 3, all pre-existing deprecations from 0.1.0
  (MapPalette.matchColor x2, Block.getBiome) — unchanged, not v1's.

## Load check (VM-local rig)

- Rig: throwaway copy of the primed Paper 26.2-123 runtime
  (`~/workspace/exceldragontrial/rig-012/`) in /tmp, fresh world,
  co-resident: ExcelItems 0.1.0 (live pin `85dbb9ea…`) + candidate
  ExcelAtlas-v1.jar (`005c786a…`). Rig discarded after.
- Boot: Done (77.904s), SEVERE count 0 (whole boot log). Log:
  `rig/vm-rig-boot.log`, 20,183 B, SHA-256 `e1d3049e…` (full hash in
  RECEIPTS.md).
- Lines verified verbatim: "Enabling ExcelAtlas vv1"; "ExcelAtlas:
  registered Atlas item in ExcelItems registry as ID 5 (key atlas,
  handler excelatlas:atlas)."; "ExcelAtlas v1 ready — build
  EXC-ATLAS-v1-WRV-20261128-01-atlasasync1; refresh 4 ticks; zooms
  128/512/2048 blocks; registry id 5; tile cache cap 512."
- Console proof: `plugins` listed ExcelAtlas + ExcelItems; bare
  `atlas` printed the help line; clean `stop` — "ExcelAtlas v1
  disabled.", exit code 0.
- ERROR lines in log: the sandbox SSL-proxy artifacts only (yggdrasil
  public-key fetch + PaperVersionFetcher), same class as the 0.1.0
  rig; none from ExcelAtlas.
- Honest rig limits (same as 0.1.0): no player joined, so no held-map
  tile build ran on the rig — the async build path is proven by the
  unit suite (sampling core + chunk-set math) and the boot; a live
  player-held render proof is owed after install (named in the
  packet). The rig is Paper 26.2; live is Paper 26.3-256 — the
  candidate compiles against the 26.3 API and the install's boot
  verify re-checks the ready lines on live.

## Honest notes

- Chunk-request volume is unchanged from 0.1.0's sampling footprint
  (a widest-zoom tile touches ~16.5k chunks incl. the strip). The
  difference is WHERE the wait happens: Paper's async chunk system
  instead of the server thread, and at most one tile build starts
  per tick. Already-loaded chunks (the common case around players)
  complete immediately.
- `getChunkAtAsync(..., true)` may generate a never-generated chunk
  the tile overlaps — the same reach 0.1.0's syncLoad had, now off
  the main thread. Tiles only build where a holder is looking.
- A tile whose chunks keep failing stays uncached and retries on
  later refreshes (grey placeholder meanwhile) — deferral by design,
  per the fix brief.

## Files in this folder

- `src/` — v1 source (0.1.0 tree + the four changed/new files above).
- `tests/` — JUnit suite (44 legacy + TerrainSamplerTest 9).
- `plugin.yml`, `config.yml`, `local-build.sh` — release knobs
  (version v1, build date 2026-11-28).
- `ExcelAtlas-v1.jar`, `ExcelAtlas-v1-repro.jar` — candidate +
  deterministic rebuild (byte-identical).
- `INSTALL-PACKET.md` — the filed packet (MANIFEST PENDING stub
  points here). `RECEIPTS.md` — full hashes + live premises.
  `SHA256SUMS` — per-file sums. `rig/vm-rig-boot.log` — rig boot log.
- Marker on install: `~/workspace/excelatlas-async-20261128/INSTALLED.txt`
