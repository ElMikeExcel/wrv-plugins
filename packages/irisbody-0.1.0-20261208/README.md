# IrisBody — the body (client mod + MCP sidecar)

Plain-language Q&A, per the standing rule that every build ships one.

## What is this?

Two pieces that together give Iris a body in Minecraft:

1. **IrisBody** — a small Fabric client mod (Minecraft 26.3). It runs
   inside the game client and exposes a control channel on this machine
   only (127.0.0.1, port 47211): the controller can read the game's
   state, see the screen, and press the same keys a player would.
2. **The MCP sidecar** (`sidecar/iris_body_mcp.py`) — a small Python
   program that translates between an MCP client (Iris) and the mod, so
   Iris drives the body with ordinary tool calls: `get_state`,
   `get_frame`, `move_to`, `look_at`, `equip`, and so on.

## What can it do?

- **See** — the current screen as a PNG (854×480), plus a ring buffer of
  the last ~30 frames at ~10 fps; and structured state that is the real
  source of truth: position, health, hunger, XP, inventory, nearby
  entities, what the crosshair is pointing at, which screen/GUI is
  open, and the recent chat lines. Inventory items in `get_state`
  carry their lore lines and a section label (hotbar / main /
  armor_feet / armor_legs / armor_chest / armor_head / offhand), and
  the state carries an `armor` map (head/chest/legs/feet). The state
  also carries vehicle fields — `is_passenger`, and when riding a
  `vehicle` map (type, name, uuid, position) — and gliding fields:
  `fall_flying`, `fall_fly_ticks`, and `elytra_equipped`.
- **Move** — walk/sprint/jump/sneak as held keys or timed pulses, and a
  **reflex move**: "walk to (x, z)" runs inside the body at game-tick
  rate with a stop condition (arrive within a radius, or time out), so
  it keeps working between the controller's decisions.
- **Act** — look (absolute or at a target), attack/use (once, hold,
  release), pick a hotbar slot, equip an item to the hand (including
  swapping one out of the main inventory), swap the contents of any two
  inventory slots (`swap_slots`, slots 0-40 including armor and the
  offhand; no container may be open), drop one item or a whole stack
  from an inventory slot (`drop_item`), click slots inside an open
  container menu (`click_slot` — see the GUI section below), press a
  labelled button on an open GUI/dialog screen (`press_button`), close
  an open GUI screen (`close_screen`), swap the main-hand and offhand
  stacks (`swap_hands`), pick the item for a target block into the
  hand (`pick_block`), place the held block against a chosen face
  with a chosen facing (`place_block`), mount and dismount vehicles
  (`enter_vehicle` / `exit_vehicle`), glide on an elytra
  (`glide_start` / `glide_stop`) and boost a glide with a firework
  rocket (`rocket_boost`), send an allowlisted command, disconnect.

## Vehicles and gliding (MV6/MV7, Dec 11, 2026)

- **Mount a vehicle — `enter_vehicle`.** Mounts the nearest rideable
  within range (default 6 blocks): boat, minecart, horse, donkey,
  mule, pig, strider, camel, llama, or raft. An optional `name`
  filters by type id or display-name substring, and a named match is
  preferred over a nearer unnamed one. Mounting is server-confirmed:
  check `is_passenger` / the `vehicle` map in `get_state` after a
  tick. While riding, the normal move keys steer the vehicle.
- **Dismount — `exit_vehicle`.** Leaves the current vehicle and
  reports what was being ridden.
- **Glide — `glide_start` / `glide_stop`.** `glide_start` equips an
  elytra from the inventory into the chest slot if one is not already
  worn, then starts fall flying. It refuses on the ground (a vanilla
  rule) — jump or fall first. `glide_stop` ends the glide; landing
  also ends it. Progress is visible in `get_state` as `fall_flying`,
  `fall_fly_ticks`, and `elytra_equipped`.
- **Rocket boost — `rocket_boost`.** Uses one firework rocket from
  the inventory while gliding for a speed boost, and reports speed
  before and after. It refuses unless the body is already fall
  flying — call `glide_start` first.
- **What does it cost / require?** Nothing extra: a rideable nearby
  for mounting, and for gliding an elytra plus firework rockets in
  the inventory if a boost is wanted. The items are the body's own
  in-game items, used exactly as a player would use them.
- **How do I turn it off?** `exit_vehicle` dismounts and
  `glide_stop` ends a glide at any time; the dead-man's switch and
  `disconnect` work the same while riding or gliding.
- **What stays unchanged?** Riding and gliding are ordinary vanilla
  mechanics driven through the same key/interact inputs as walking;
  no server change is needed, and nothing about on-foot movement
  changes.
- **Proven?** The code is built and verified in the jar and sidecar
  (see the MV6/MV7 evidence for FO-DROP-1796998384871); the in-game
  staging proof (mount, glide, rocket boost with the body client)
  is a separate session leg, still owed.

## Respawn, status effects, and the event stream (G5, Dec 11, 2026)

- **Respawn — `respawn` (LF3).** Respawns the body, but only when it
  is actually dead or the death screen is open. If the body is alive
  or not in a world it does nothing and returns `respawned: false`
  with a reason (`player is alive` / `not in world`). A successful
  call records a `respawn_requested` event (with `was_dead_screen`)
  in the event stream, and the body's return to life is itself
  recorded as a `respawn` event.
- **Status effects in `get_state` (ST2).** Every `get_state` now
  carries an `effects` list: one entry per active status effect
  with `id`, `amplifier`, `level` (= amplifier + 1),
  `duration_ticks` (remaining), `infinite`, and `visible`. No
  effects active = an empty list. This is a read only — it never
  adds, removes, or changes an effect.
- **Event stream — `get_events` (LF2/VIS7).** The body keeps a
  bounded ring of the last 120 things it observed, sampled each
  tick: `damage` and `heal` (health before/after and amount),
  `death`, `respawn`, `respawn_requested`, `screen` (a menu/GUI
  opening, closing, or changing, with `from`/`to`), and `effects`
  diffs (`added` / `removed` / `active`, keyed as `id:amplifier`).
  Call `get_events` with `since_seq` to poll only new events,
  `limit` to cap the batch (default 50, newest kept), and
  `clear: true` to drain the ring; the reply also carries
  `latest_seq`. Every event carries `seq`, `at_ms`, and
  `detail.frame_age_ms`, so `get_frame(age_ms=frame_age_ms)`
  fetches the frame from near when the event happened.
- **Sound events (VIS6).** Played sounds are recorded in the same
  ring as `sound` events — `id`, `source`, `volume`, `pitch`,
  position (`x`/`y`/`z`), and `looping` — via a sound listener the
  body registers once with the game's sound manager. Silent sounds
  (volume 0) are skipped.
- **What does it cost / require?** Nothing extra: no items, no
  server change, no new permissions. The ring is in memory only
  (120 events, oldest dropped first) and sounds/effects are read
  from the client the body is already running in.
- **How do I turn it off?** There is no separate switch: the event
  ring and effects read are passive observation inside the body,
  and they stop when the body stops (`disconnect`, or removing the
  mod — see "How do I turn it off?" below). `respawn` only acts
  when called while the body is dead.
- **What stays unchanged?** Respawning is the ordinary vanilla
  respawn a player triggers from the death screen; observation
  changes no game state, and nothing about movement, combat, or
  the server changes.
- **Proven?** Yes — both ways. The code is built and verified in
  the jar and sidecar (G5 build jar sha256
  `63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d`,
  build/ copy byte-identical to the client/mods/ copy at
  verification; compiled-class string audit confirms the respawn,
  effects, and event-stream surface — see the G5 evidence for
  FO-DROP-1797000592184). And the live session proof has now run
  (FO-DROP-1797006667711-1, Dec 11, 2026): **all 6 legs PASS** on
  that same jar `63b08c0b…` — ST2 effects read (speed amplifier 1 /
  level 2 / 1140 ticks after a console effect give), damage event
  (fall, health 20 → 0), death event, screen event (to
  "You Died!"), the respawn tool (`respawned: true`,
  `was_dead_screen: true`, health 20 after, with
  `respawn_requested` + `respawn` events), and a sound event
  (`minecraft:entity.player.levelup`, source MASTER). Full record:
  the G5 live-proof evidence write-up for FO-DROP-1797008446457.
  Two staging facts the proof established:
  - **Sound events need `ALSOFT_DRIVERS=null` at client launch on
    this headless VM.** The default launch fails to open an OpenAL
    device ("Error starting SoundSystem. Turning off sounds &
    music"), no sounds play, and the VIS6 listener never fires.
    With `ALSOFT_DRIVERS=null`, OpenAL initialises on "No Output",
    the sound engine starts, and sound events are recorded.
  - **BodyProof staging state is CREATIVE / invulnerable**, so a
    damage proof needs a temporary gamemode switch to survival
    for the damage leg, with creative restored afterwards.

## Offhand and block placement (G4, Dec 11, 2026)

- **Swap hands — `swap_hands` (CB6).** Swaps the selected hotbar
  (main-hand) stack with the offhand stack — the vanilla swap-hands
  action. No container may be open. It runs through the container
  SWAP route against offhand slot 40 (the same route `swap_slots`
  already uses), not a raw swap packet, and returns both hands
  before and after (`was_main` / `was_offhand`, plus the new
  `main_hand` / `offhand`).
- **Pick block — `pick_block` (BK3).** Selects the item for a target
  block: pass `x`/`y`/`z`, or omit them to use the block the
  crosshair is on. A hotbar item is selected; a main-inventory item
  is swapped into the selected hotbar slot; an offhand item is
  swapped into the main hand first. In creative, an item the body
  is not carrying is added and picked, mirroring vanilla pick
  block; in survival an uncarried block returns `picked: false` —
  no item is created. Air, or a block with no item form, also
  returns `picked: false` with a reason.
- **Place block — `place_block` (BK2).** Places the held block
  against a chosen side of a target block: pass `x`/`y`/`z`, or
  omit them to use the crosshair block. `face`
  (`up`/`down`/`north`/`south`/`east`/`west`) chooses which side
  of the target the block is placed against (default: the
  crosshair face, or `up`); `facing` (`north`/`south`/`east`/`west`)
  turns the body first so directional blocks (stairs, logs,
  furnaces) orient that way; `hand` is `main` (default) or
  `offhand`. It refuses when the chosen hand is empty or the target
  face is more than 6 blocks from the eyes, and returns
  `placed_pos` — read the block back there to verify, because
  server rules decide the final state.
- **What does it cost / require?** Nothing extra: the body's own
  in-game items, used exactly as a player would use them. No
  server change and no new permissions.
- **How do I turn it off?** There is no separate switch: these are
  ordinary called actions, and they stop with the body
  (`disconnect`, or removing the mod — see "How do I turn it off?"
  below).
- **What stays unchanged?** Swap-hands, pick block, and block
  placement are ordinary vanilla mechanics; nothing about
  movement, combat, containers, or the server changes.
  `swap_hands` still refuses while a container is open, exactly
  like `swap_slots`.
- **Proven?** The code is built and verified in the jar and
  sidecar, and a Duet-route verdict (FO-DROP-1797005993526,
  Dec 11, 2026) read the three implementations line by line and
  ruled the substance FINISH — do not rework (verdict jar sha256
  `073f24f803dceaed65a6b44eb3d38ee145c0ae84f353b6578142ee974ef249fe`;
  the two route deviations above — container SWAP for CB6 and
  inventory selection for BK3 — were judged functionally
  equivalent to the original plan). The in-game staging proof
  (swap-hands, pick-block, and place-block with face/facing on
  staging/mirror with the body client) is a separate session leg,
  still owed.

## GUI and container interaction (G1, Dec 11, 2026)

- **Click a container slot — `click_slot`.** Clicks a slot in the open
  container menu by menu slot index (read the slots from `get_state`'s
  `container` field first) and returns the carried stack after the
  click. `click_type` selects the vanilla click kind:
  - `pickup` — left-click pickup/place (button 0; button 1 = right
    click, also available directly as `right`).
  - `right` — right-click: pick up half a stack, or place one item.
  - `shift` — shift-click quick-move between the container and the
    player inventory.
  - `swap` — swap the slot with a hotbar slot (`button` 0-8) or the
    offhand (`button` 40).
  - `clone` — middle-click clone of the slot's stack (creative only).
  - `throw` — throw one item out of the slot.
  - `throw_stack` — throw the slot's whole stack.
  - `double` — double-click pickup-all: gathers matching stacks onto
    the carried stack. Vanilla precondition: the clicked slot must be
    empty or not pickable — pick a matching stack up first, then
    double-click the emptied slot; double-clicking an occupied
    matching slot is a vanilla no-op.
  - `drag` — QUICK_CRAFT drag: pass a `slots` array plus `drag_mode`
    (`even` split evenly, `one` one per slot, `clone` creative full
    stacks); the body runs the full start / per-slot / end drag
    sequence.
- **Press a GUI button — `press_button`.** Presses a button on the
  open GUI/dialog screen whose label contains the `match` text
  (case-insensitive). Returns the pressed label, or all available
  labels when nothing matches.
- **Close a screen — `close_screen`.** Closes any open GUI screen
  (menu, container) so the body can move and act in the world again;
  also the required step before `swap_slots` / `drop_item`, which
  refuse while a container is open.
- **What does it cost / require?** Nothing extra: an open container
  menu or GUI screen and the body's own in-game items, clicked exactly
  as a player would click them.
- **How do I turn it off?** `close_screen` closes the menu at any
  time; the controller lock, dead-man's switch, and `disconnect` work
  the same with a menu open.
- **What stays unchanged?** Every click is an ordinary vanilla
  container click sent through the open menu; no server change is
  needed, and inventory tools that require a closed container still
  refuse while one is open.
- **Proven?** Yes, on staging only: all 11 G1 legs passed on jar
  sha256 `63b08c0b35274a327ac1a4f6fc243a75f9f288ea6d9fe29e3706589cd0aee18d`
  — open_container, pickup, right, shift, swap (hotbar and offhand),
  clone, throw, throw_stack, double (pickup-all, after the
  empty-slot precondition above), and drag (even over 3 slots →
  21/21/21, carried 1) — each verified by reading the container,
  carried stack, and inventory back. Full record: the G1 evidence
  write-up for FO-DROP-1797004426284, deposited with this README.

## What keeps it safe?

- **Controller lock with a generation number.** Only whoever most
  recently took control can drive. A new controller bumps the
  generation and the old one's commands stop working instantly.
- **Dead-man's switch.** While anything is moving, if the controller's
  heartbeat stops for 1 second, the body stops everything on its own.
- **Localhost only.** The control channel never leaves this machine.
- **The server-side harness (ExcelBodyGuard) is the real guardrail** —
  it snapshots the player's data before a session and restores it
  after, blocks chat/DMs/pay/trades during a session, strips admin
  permissions, and can end a session from the server console
  (`/irisbody stop`) no matter what the body is doing.
- **Stand-down is a conversation, not machinery** (Mike's rule): Mike
  says stand down, Iris stands down. There is deliberately no lease or
  login-detection system in the body.

## What does it cost / require?

- Runs on this VM with the Gate 0 launch recipe: Fabric 26.3 client,
  Xvfb virtual display, software rendering through the extracted EGL
  libraries, 2 GB heap cap. No GPU, no extra accounts for testing —
  proofs run as the offline test player BodyProof on a staging server.
- Live use (as MikeExcel) additionally needs Mike's one-time Microsoft
  device-code sign-in on this VM, and ExcelBodyGuard installed on the
  live server. Neither is part of this build step.
- Standing maintenance cost: the mod is rebuilt on each Minecraft
  update (same as any client mod).

## How do I turn it off?

- From the controller side: `release_control` or `disconnect`.
- If the controller dies: the dead-man's switch stops motion within a
  second; the client just sits there until someone closes it.
- From the server side during a guarded session: `/irisbody stop`
  (ends the session, restores the snapshot, logs the body out).
- Completely: remove `IrisBody-0.1.0.jar` from the client's `mods/`
  folder. The game runs exactly as before.

## What stays unchanged?

- The live server was not touched by this build or its proof. All
  testing happened on the staging tree with an offline test account.
- The mod does not enforce command allowlists itself — during a live
  session that is ExcelBodyGuard's job on the server, so the rules hold
  even if the body misbehaves.
- Bedrock is out of scope: the body is Java only; Bedrock proofs keep
  the existing rig/manual route.

## Combat Mode (paired with ExcelTestMode v6, Dec 8, 2026)

- **What is it?** A server-gated fighting mode. The ExcelTestMode v6
  plugin on the server arms it per player with `/testmode <player>
  combat on|off|accuracy <0-100>`; the body will only swing while
  armed, and its hit accuracy comes ONLY from the server's dial —
  the body cannot arm itself or set its own accuracy.
- **How does the body know?** The server sends the armed player a
  chat marker (`COMBATMODE ARMED accuracy=<n>` / `COMBATMODE
  DISARMED`); the body reads the NEWEST marker in its chat window.
  (An earlier build read the oldest marker, so the dial never
  updated after the first arm — fixed in the current build, final
  proof jar sha256
  `7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b`.)
- **Proven?** Yes, on staging only: 7 of 7 proof legs passed —
  spawned zombie killed, spawned ender dragon hit 10/10 at dial
  100, and at dial 50 about half the swings were accuracy-gated
  (landed ratio 0.54, as designed). After disarm, attacks are
  refused.
- **How do I turn it off?** `/testmode <player> combat off` on the
  server — the body disarms on the marker and refuses attacks.
- **What stays unchanged?** Combat Mode is session-scoped and OFF
  by default; nothing about normal (non-test) play changes, and the
  live server was not touched by the pairing proof.

## CB3 crit / sprint-knockback primitives (Dec 11, 2026)

- **What are they?** Two tick-timed attack sequences that run inside
  the body, for the CB3 combat proof (which needs one sprint-knockback
  DAMAGE line and one falling-crit DAMAGE line, in order):
  - **`crit_attack`** — a single gated swing. Default (crit) mode:
    jumps, waits until airborne and FALLING, and swings only when
    `fallDistance >= min_fall` AND attack charge `>= min_charge` AND
    the target is within `swing_dist`. With `sprint=true`: holds
    sprint + forward and swings while sprinting and charged
    (sprint-knockback).
  - **`cb3_sequence`** — ONE tick-driven sequence producing both CB3
    DAMAGE lines in order: leg 0 sprint-knockback (sprinting +
    full-charge swing), leg 1 charge recovery + re-approach (sprint
    off), leg 2 falling crit (same gates as `crit_attack` crit mode).
    Per-swing telemetry (vy / fall_distance / attack_charge / falling
    flags at the swing) comes back in `swings[]`.
- **Gate parameters** (both tools, same names): `min_fall`
  (default 0.15), `min_charge` (default 0.9), `swing_dist`
  (default 3.4), plus `name`, `max_dist` (default 8.0) and
  `timeout_ms` (`crit_attack` 6000, `cb3_sequence` 25000). The gates
  are read from these parameters in the body — not hardcoded — so a
  proof can tighten or loosen them without a rebuild.
- **Ungated:** neither tool needs Combat Mode (same as `sneak_taps`);
  an earlier sidecar description that said "Requires Combat Mode" was
  stale and is corrected.
- **Honest failure:** if the body lands before the crit window opens,
  the sequence fails honestly instead of swinging ungated — that is
  what makes a `crit=false` result in a proof meaningful.
- **Build of record:** IrisBody-0.1.0.jar sha256
  `2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9`
  (build/ and client/mods/ copies identical; bytecode-verified:
  `runCb3` present with `isSprinting` / fallDistance /
  `getAttackStrengthScale` gate reads, `runCrit` reads the
  parameterized gates).
- **Proven?** Yes — mirror re-proof PASSED (FO-DROP-1797024807030-CB3PROOF,
  Dec 11, 2026): jar `2f461bba…` installed on the staging mirror,
  `cb3_sequence` ran 3/3 with 2 swings per run, `run_probe.py`
  standard rule PASS 3/3 on witness-seg-round3.log, and the CB3
  detail_rule verified PASS 3/3 (every run: DAMAGE#1 sprinting at
  impact, crit=false; DAMAGE#2 crit=true, amount 10.33). CB3 scored
  Full (cumulative 45/48 Full at that point). One diagnosis from the
  proof: the sequence's one-tick jump pulse can be lost on the
  low-FPS client, so round 3 used raised-lane geometry for the
  leg1→leg2 transition; a jar jump-pulse fix is filed separately.
  Full record: `proof-cb3/EVIDENCE-CB3-PRIMITIVES.md` in this tree.

## Tool surface (sidecar)

`take_control`, `release_control`, `heartbeat`, `get_state`,
`get_frame`, `look_at`, `look`, `move_to`, `move`, `stop`, `attack`,
`attack_entity`, `combat_start`, `combat_status`, `combat_cancel`,
`use`, `select_hotbar`, `equip`, `swap_slots`, `drop_item`,
`swap_hands`, `pick_block`, `place_block`,
`enter_vehicle`, `exit_vehicle`, `glide_start`, `glide_stop`,
`rocket_boost`, `respawn`, `get_events`, `sneak_taps`,
`crit_attack` (gate params `min_fall` / `min_charge` / `swing_dist`,
`sprint` for sprint-knockback), `cb3_sequence` (combined
sprint-knockback + falling-crit sequence, same gate params),
`sequence_status`, `sequence_cancel`, `click_slot` (click types:
`pickup`, `right`, `shift`, `swap`, `clone`, `throw`, `throw_stack`,
`double`, `drag`), `press_button`, `close_screen`, `send_command`,
`disconnect`.

## Jump-pulse holdJump fix (Dec 11, 2026)

- **What changed?** In BodyCore `runCrit` and `runCb3` leg 2, the one-tick `kJump` pulse could be lost on the low-FPS client before the game saw it. The fix holds `kJump` via the new `holdJump` helper until the body leaves the ground or 150 ms elapse (`Seq.jumpHoldUntilMs`).
- **Build of record:** jar sha256 `95b4e41738b4f17135408478f9d38ab2cc51bf65cc48089e85ad63eb31c94c10` was built from the patched source (BodyCore.java `4cb49d5a`); its class bytes are identical to `7e38c3b9` (hash delta is jar container metadata only). The 95b4 binary was superseded in place by later rebuilds of the same source; the jar deposited here is `e490f65835213c285a2c8f2721baeff8e4ff5a7b7424a32e5964eb8060869c19`, holdJump-verified.
- **Full record:** `JUMP-PULSE-FIX-EVIDENCE.md` and `REFRESH-20261211-JUMPFIX-95B4.md` in this package.
- **Note on this deposit:** this package's sidecar and the CB3 README section above are the newer CB3 versions already deposited in commit 929ce35; they were kept rather than replaced by the older copies in the staged refresh package, so no CB3 record content is reverted by this deposit.
