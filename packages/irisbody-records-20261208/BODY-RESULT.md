# IrisBody — body build record (embodiment step 2)

Date: Dec 8, 2026. Built and proven on the VM only, staging tree only,
offline test account only. The live server was never touched and no real
account was used.

## Verdict: BUILT AND PROVEN on staging

- Mod jar: `~/workspace/embodiment-design-20261208/body/build/IrisBody-0.1.0.jar`
- Mod jar sha256: `3abdf3386630f99df6316fc6363b2738bfd3810a6641e212e84882f8d49540dd`
- Sidecar: `~/workspace/embodiment-design-20261208/body/sidecar/iris_body_mcp.py`
  (Python 3 stdlib only, MCP over stdio, newline-delimited JSON-RPC)
- Sources: `body/mod/src/com/excelmc/irisbody/` (IrisBodyMod.java,
  BodyCore.java, ControlServer.java, Json.java);
  `body/mod/resources/fabric.mod.json`
- Compiled with the VM JDK 25 (`javac --release 21`) against the Gate 0
  client's own jars (26.3 client jar + all of its `libraries/`). No
  Gradle/Loom — 26.3 ships unobfuscated, so the mod compiles against
  Mojang's real class names and the loader needs no remapping for it.

## What was built

### The mod (Fabric 26.3, Loader 0.19.5, Fabric API present but unused)

Control channel: TCP on **127.0.0.1:47211** (port override
`-Dirisbody.port`), newline-delimited JSON. All game-touching work is
re-posted onto the client main thread; a ticker posts the reflex/keys/
vision work at ~20 Hz.

- **Structured state** (`get_state`): name/UUID, position, yaw/pitch,
  health/max/absorption, hunger/saturation, XP level+progress,
  gamemode, dimension, world clocks, selected slot, full non-empty
  inventory (slot, item id, count, display name), main/off hand,
  nearby entities within a radius (type, name, distance, position,
  health), crosshair target (block pos+id+face or entity), open screen
  (class + title), chat tail (read from the HUD chat component by
  reflection).
- **Vision**: `Screenshot.takeScreenshot` on the main render target
  every 2 ticks (~10 fps) into a 30-frame ring buffer of raw pixels;
  `get_frame` returns the newest frame or the one closest to a
  requested age, PNG-encoded (ABGR→ARGB→ImageIO).
- **Actions**: held/timed key control (forward/back/strafe/jump/sneak/
  sprint + attack/use holds) applied through the real `KeyMapping`s;
  `look` (absolute yaw/pitch) and `look_at` (world point, from the eye);
  `attack`/`use` as once/hold/release aimed at the crosshair (game-mode
  attack / start-destroy / useItemOn / interact / useItem + swing);
  `select_hotbar` 0–8; `equip` by item id or display name — hotbar
  items are selected, main-inventory items are swapped into the
  selected hotbar slot through the inventory menu; `send_command` /
  `send_chat` via the connection (allowlisting is the server harness's
  job, per the design); `disconnect`.
- **Reflex layer**: `reflex_start {x, z, radius, timeout_ms, sprint}`
  runs a tick-rate state machine in the body — turn toward the target
  (≤30°/tick), walk, hop on horizontal collision or when progress
  stalls >1.2 s — ending `done`/`failed` with the final distance;
  `reflex_status` / `reflex_cancel` alongside. The sidecar's `move_to`
  wraps start+poll into one blocking tool call.
- **Controller lock**: `take_control` always succeeds, bumps the
  generation and mints a fresh token; every other method requires the
  current token+generation. Takeover and release stop all motion.
- **Dead-man's switch**: if any key/reflex is active and no heartbeat
  (or other authed call) arrives for 1 s, all motion stops and the
  reflex fails with the reason logged.

### The sidecar (MCP)

Tools: `take_control`, `release_control`, `heartbeat`, `get_state`,
`get_frame`, `look_at`, `look`, `move_to`, `move`, `stop`, `attack`,
`use`, `select_hotbar`, `equip`, `send_command`, `disconnect`.
The sidecar holds the lock for its MCP client and heartbeats every
250 ms in a background thread while control is held. `get_frame`
returns a real MCP image content block plus a small JSON text block
(size/age). No third-party packages.

## Launch recipe (deltas from Gate 0)

Same EGL recipe as Gate 0 (mandatory on this VM: `SDL_VIDEO_FORCE_EGL=1`,
extracted `libegl1`/`libegl-mesa0` under `gate0/work/egl`,
`LIBGL_ALWAYS_SOFTWARE=1`), same dead-proxy + IPv4 JVM flags as the
harness proof (without them the client wedges on Mojang's
blocked-servers fetch before it will connect). Client tree is a copy of
Gate 0's at `body/client/` with `IrisBody-0.1.0.jar` added to `mods/`
and `maxFps` set to 15 (share the VM with the staging server). Heap cap
stayed at the Gate 0 `-Xmx2G`. Offline session: BodyProof, offline UUID
`0715ccae-0747-35ea-9647-3739827d3db2`, direct KnotClient launch via
`body/proof/launch_body.py`.

## The proof (staging, Dec 8, 2026) — PASS, 8 of 8 legs

Staging: the harness step's Paper 26.3-273 tree
(`harness/staging/server/`, port 25711) with ExcelBodyGuard 0.1.0; no
Geyser/Floodgate present (mirror guard satisfied by construction).
Driver: `body/proof/run_proof.py`, which talks **only** to the MCP
sidecar; console staging happened between driver stage files. Evidence:
`body/proof/PROOF-LOG.txt`, `body/proof/proof-summary.json`,
`body/proof/frame1.png`, `body/proof/frame2.png`.

Console staging (before the drive): creative mode, day/clear, a 33×33
stone platform at y=98 around (0, 0), a gold block at (0, 99, −2),
teleport to (0.5, 99, 10.5) facing north, inventory cleared then staged
(torch in hotbar 0, iron pickaxe and a diamond sword in the main
inventory), `save-all flush`, then `/bodyguard begin BodyProof`
(snapshot: 7 files).

| Leg | Result |
|---|---|
| L0 tools/list | PASS — all 16 tools present |
| L1 join + state | PASS — BodyProof in world; full state read back |
| L2 frame 1 | PASS — 108,643 B PNG, 854×480 (sha256 `87c1d16c…`) |
| L3 move_to (0.5, 0.5) | PASS — reflex `done`, final distance 0.15 (radius 0.7), ~10 blocks walked |
| L4 look_at gold block | PASS — crosshair reads `minecraft:gold_block` at (0, 99, −2), face south |
| L5 equip diamond_sword | PASS — found in main inventory, swapped into hotbar slot 0; main hand verified `minecraft:diamond_sword` |
| L6 frame 2 | PASS — 124,160 B PNG (sha256 `4ae45b89…`), differs from frame 1; visually: crosshair centred on the gold block, "Diamond Sword" label up, sword icon in the selected slot |
| L7 restore | PASS — sidecar `disconnect`, console `/bodyguard end`: plugin reports "7 files, hashes verified"; status session none / pending-restore none; **independent external check: 7 of 7 files hash-match the pre-session manifest** |

## Deviations and notes

1. **Fabric API is not used by the mod.** The design said "Fabric mod";
   everything needed (entrypoint, tick work) came from the loader API
   plus a self-driven 50 ms ticker posting onto the client thread, so
   the mod has no Fabric API dependency. Fabric API 0.160.5+26.3 is
   still in the client's mods folder (Gate 0 baseline) and loads fine
   alongside. Fewer moving parts, same behaviour.
2. **Ring buffer stores raw pixels, not PNGs**, and encodes on demand —
   cheaper on this shared VM than encoding 10 PNGs a second nobody may
   read. Frame content and dimensions are unchanged (854×480).
3. **`move_to` targets (x, z) only** — the reflex walks the surface.
   Vertical travel (stairs/ladders/flying) is out of scope for v1; the
   hop-on-stall behaviour covers one-block steps.
4. **The proof ran in creative mode** (console-staged) so hunger/damage
   noise could not pollute the movement and restore measurements.
   Nothing in the body or harness depends on the gamemode.
5. **The staged "inventory.20" item landed at internal index 29** —
   the `/item replace` slot names and the `Inventory` indices are
   offset by the armor/crafting rows. `equip` searches all 36 slots by
   item id, so the leg passed as designed; noted so nobody trusts the
   command's slot number to equal the inventory index.
6. **Chat tail uses reflection** into the HUD's chat component
   (`allMessages`); if a future game update renames it, `get_state`
   degrades to a `<chat unavailable>` marker instead of failing.
7. **DM auto-reply** (design's identity item) remains unimplemented —
   it was already deferred in the harness record (needs an Essentials
   hook server-side); the `[Iris]` tab tag is BodyGuard's, and it was
   active during this proof's session.

## Combat Mode pairing update (Dec 8, 2026 — Atom B, FO-DROP-1796793226026)

Paired with ExcelTestMode v6 (server plugin, jar sha256
`ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78`):
the server arms Combat Mode only via `/testmode <player> combat
on|off|accuracy <0-100>` and emits the chat markers
`[ExcelTestMode] COMBATMODE ARMED accuracy=<n>` / `COMBATMODE
DISARMED` to the armed player only; the body takes its accuracy
ONLY from that marker (`accuracy_source=testmode`).

- **Final IrisBody jar under proof:** `IrisBody-0.1.0.jar` sha256
  `7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b`
  (build/ and client/mods/ copies identical at proof time). Jar
  entry timestamps make the whole-jar hash rebuild-specific.
  This supersedes the Dec 8 jar hash `3abdf338…` above for the
  Combat Mode build.
- **CORRECTION (jar provenance guard, FO-DROP-1796794524258,
  Dec 8, 2026):** an earlier version of this section claimed the
  post-proof rebuild `e07d7e276900…` was a "same source rebuild"
  with class bytes identical to the proof build. That claim was
  WRONG: it compared the rebuilt jar only against its own
  build/classes (a circular check), never against 7b1201ee.
  In fact `BodyCore.java` was edited at 05:33:19Z — 26 seconds
  AFTER the proof summary was written (05:32:53Z) — adding a
  chase-on-range-gate behavior change, and the jar rebuilt from it
  at 05:33:35Z (`e07d7e27…`, BodyCore.class sha256
  `4ff8777e58bf20c8c4a1ecea37a695aa279a0aa3152829163e93d9e2b127c26a`)
  was copied into client/mods/. That jar was NEVER proof-run.
  Resolution and current state are recorded in the provenance
  section at the end of this file: client/mods/ now holds a
  rebuild of the PROVEN (pre-chase) source, and the chase build
  is quarantined, unproven, and must not be used by any live or
  Binder session until it passes its own staging proof.
- **Bug found by the proof and fixed in BodyCore.java:**
  `scanChatForCombatMarker` took the OLDEST marker in its chat
  window (the HUD chat `allMessages` list is newest-first), so the
  accuracy dial never updated after the first arm. It now takes
  the FIRST (newest) marker in `chatTail(100)` and breaks.
- **Staging proof (real v6 plugin live on staging port 25711, all
  arming/dial/disarm via real /testmode console commands): ALL
  PASS, 7 of 7 legs** on build 7b1201ee — C0 tools present; C1 arm
  at dial 100; C2 non-LivingEntity filter; C3 spawned zombie
  killed (4 swings, 19.82 dmg); C4 spawned ender dragon 10/10
  gated swings at dial 100 (22 dmg, HP 197.25→175.25); C5 dial 50
  landed ratio 0.54 (27 landed / 23 accuracy-gated); C6 disarm
  refusal (`combat_mode_not_armed`). Driver:
  `body/proof-combat/run_combat_proof_v6paired.py`; summary:
  `body/proof-combat/combat-proof-v6paired-summary.json`
  (`all_pass=true`, 2026-12-09T05:32:01–05:32:53Z). Full record:
  fleet `evidence-FO-DROP-1796793226026-attempt2.md` and the full
  write-up in fleet `evidence-FO-DROP-1796794401104-full.md`.
- **Known defect in the paired plugin (not the body):** the sealed
  ExcelTestMode v6 jar's plugin.yml line 17 breaks YAML parsing, so
  the sealed jar itself cannot load; the staging copy differed
  ONLY in that one line commented out (every .class byte-identical).
  The source fix + reseal is a separate follow-on task.

## What remains before live use (not done here, by design)

- Mike's one-time Microsoft device-code sign-in on this VM, so the body
  can log in as MikeExcel; the sidecar then receives short-lived access
  tokens only.
- Install packets for ExcelBodyGuard and the body client setup on the
  live side, and the BossTrial test-gear exemption keyed on the body
  SESSION (build order step 3 prep).
- The finish line itself: Iris runs the Binder clear proof as MikeExcel
  in staged test gear — mirror or live is Mike's call at the time.

## Jar provenance resolution (FO-DROP-1796794524258, Dec 8, 2026)

Recorded here so the CORRECTION above points at a real section.

- The post-proof chase build `e07d7e276900…` (BodyCore.java edited
  05:33:19Z, after the 7/7 proof) was NEVER proof-run and is
  quarantined; it must not be used by any live or Binder session.
- The provenance lane rebuilt the PROVEN (pre-chase) source:
  `build/` and `client/mods/` now both hold that rebuild,
  sha256 `816e1895af310f0ebb9f2ffe1062efbb75905d26a632d54da1eef6751f53cd82`
  (36,999 B; verified on disk Dec 9, 2026 by FO-DROP-1796794401104
  attempt 2 — build/ and client/mods/ hashes identical).
- The install packet at ~/workspace/irisbody-packet-20261208/ also
  holds the 816e1895 jar (verified same date), but its paperwork
  still states the superseded e07d7e27 candidate; re-filing that
  packet with corrected hashes/receipts is owned by the separate
  ledger row FO-DROP-1796795619836.
- The only PROOF-PASSED build remains 7b1201ee9e9b… (7/7 staging
  proof); 816e1895 is a rebuild of that proven source, not a new
  proof.
