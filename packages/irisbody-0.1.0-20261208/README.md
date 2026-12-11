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
  from an inventory slot (`drop_item`), mount and dismount vehicles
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

## Tool surface (sidecar)

`take_control`, `release_control`, `heartbeat`, `get_state`,
`get_frame`, `look_at`, `look`, `move_to`, `move`, `stop`, `attack`,
`attack_entity`, `combat_start`, `combat_status`, `combat_cancel`,
`use`, `select_hotbar`, `equip`, `swap_slots`, `drop_item`,
`enter_vehicle`, `exit_vehicle`, `glide_start`, `glide_stop`,
`rocket_boost`, `send_command`, `disconnect`.
