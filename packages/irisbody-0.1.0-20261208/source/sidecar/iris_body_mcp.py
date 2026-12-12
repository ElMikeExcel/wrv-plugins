#!/usr/bin/env python3
"""IrisBody MCP sidecar.

Speaks MCP (JSON-RPC 2.0, newline-delimited) over stdio and wraps the
IrisBody Fabric mod's localhost control channel (newline-delimited JSON
over TCP, 127.0.0.1:$IRIS_BODY_PORT, default 47211) into tools.

The sidecar owns the controller lock on behalf of the MCP client:
take_control stores the mod's token+generation and starts a 250 ms
heartbeat thread (the mod's dead-man's switch trips at 1 s). Every other
tool call carries the token automatically.

Run:  python3 iris_body_mcp.py
Env:  IRIS_BODY_PORT (mod control port, default 47211)
      IRIS_BODY_HOST (default 127.0.0.1)
"""
import base64
import json
import os
import socket
import sys
import threading
import time

HOST = os.environ.get("IRIS_BODY_HOST", "127.0.0.1")
PORT = int(os.environ.get("IRIS_BODY_PORT", "47211"))

# ---------------------------------------------------------------- mod link

class ModLink:
    def __init__(self):
        self.sock = None
        self.buf = b""
        self.lock = threading.Lock()
        self.seq = 0

    def _connect(self):
        self.sock = socket.create_connection((HOST, PORT), timeout=30)
        self.sock.settimeout(30)
        self.buf = b""

    def call(self, method, params=None, timeout=30):
        with self.lock:
            if self.sock is None:
                self._connect()
            self.seq += 1
            req = {"id": self.seq, "method": method, "params": params or {}}
            try:
                self.sock.sendall((json.dumps(req) + "\n").encode())
                while b"\n" not in self.buf:
                    chunk = self.sock.recv(1 << 20)
                    if not chunk:
                        raise ConnectionError("mod closed the control connection")
                    self.buf += chunk
                line, self.buf = self.buf.split(b"\n", 1)
            except Exception:
                try:
                    self.sock.close()
                except Exception:
                    pass
                self.sock = None
                raise
            resp = json.loads(line)
            if not resp.get("ok"):
                raise RuntimeError(resp.get("error", "mod error"))
            return resp.get("result")

mod = ModLink()
session = {"token": None, "gen": None, "controller": None}
heartbeat_stop = threading.Event()


def _heartbeat_loop():
    while not heartbeat_stop.wait(0.25):
        if session["token"] is None:
            return
        try:
            mod.call("heartbeat", {"token": session["token"], "gen": session["gen"]}, timeout=5)
        except Exception:
            return


def authed(method, params=None, timeout=30):
    if session["token"] is None:
        raise RuntimeError("no control held — call take_control first")
    p = dict(params or {})
    p["token"] = session["token"]
    p["gen"] = session["gen"]
    return mod.call(method, p, timeout=timeout)


# ---------------------------------------------------------------- tools

def t_take_control(args):
    global session
    heartbeat_stop.set()  # stop any old loop
    result = mod.call("take_control", {"controller": args.get("controller", "iris-mcp")})
    session = {"token": result["token"], "gen": result["generation"],
               "controller": result.get("controller")}
    heartbeat_stop.clear()
    threading.Thread(target=_heartbeat_loop, daemon=True).start()
    return {"content": [{"type": "text", "text": json.dumps(
        {"controlled": True, "generation": result["generation"],
         "controller": result.get("controller")}, indent=1)}]}


def t_release_control(args):
    try:
        authed("release_control")
    finally:
        heartbeat_stop.set()
        session.update(token=None, gen=None, controller=None)
    return text_result({"released": True})


def t_heartbeat(args):
    r = authed("heartbeat", timeout=5)
    return text_result(r)


def text_result(obj):
    return {"content": [{"type": "text", "text": json.dumps(obj, indent=1, default=str)}]}


def t_get_state(args):
    return text_result(authed("get_state", {
        "entity_radius": args.get("entity_radius", 16),
        "chat_lines": args.get("chat_lines", 20)}))


def t_respawn(args):
    return text_result(authed("respawn", {}))


def t_get_events(args):
    return text_result(authed("get_events", {
        "since_seq": args.get("since_seq", 0),
        "limit": args.get("limit", 50),
        "clear": args.get("clear", False)}))


def t_click_slot(args):
    return text_result(authed("click_slot", {
        "slot": args.get("slot"), "button": args.get("button", 0),
        "click_type": args.get("click_type", "pickup"),
        "slots": args.get("slots"), "drag_mode": args.get("drag_mode", "even")}))


def t_press_button(args):
    return text_result(authed("press_button", {"match": args.get("match", "")}))


def t_close_screen(args):
    return text_result(authed("close_screen", {}))


def t_get_frame(args):
    r = authed("get_frame", {"age_ms": args.get("age_ms", 0)}, timeout=15)
    png = base64.b64decode(r.pop("png_base64"))
    return {"content": [
        {"type": "image", "data": base64.b64encode(png).decode(), "mimeType": "image/png"},
        {"type": "text", "text": json.dumps(r)}]}


def t_look_at(args):
    return text_result(authed("look_at", {
        "x": args["x"], "y": args["y"], "z": args["z"]}))


def t_look(args):
    return text_result(authed("look", {"yaw": args["yaw"], "pitch": args.get("pitch", 0)}))


def t_move_to(args):
    timeout_ms = int(args.get("timeout_ms", 20000))
    r = authed("reflex_start", {
        "x": args["x"], "z": args["z"],
        "radius": args.get("radius", 0.6),
        "timeout_ms": timeout_ms,
        "sprint": args.get("sprint", False)})
    rid = r["id"]
    deadline = time.time() + timeout_ms / 1000 + 10
    while time.time() < deadline:
        time.sleep(0.2)
        st = authed("reflex_status", {"id": rid})
        if st["status"] != "running":
            return text_result(st)
    authed("reflex_cancel", {"id": rid})
    return text_result({"id": rid, "status": "failed", "detail": "sidecar poll timeout"})


def t_move(args):
    return text_result(authed("set_keys", {
        k: args[k] for k in ("forward", "back", "left", "right", "jump", "sneak", "sprint")
        if k in args} | ({"duration_ms": args["duration_ms"]} if "duration_ms" in args else {})))


def t_stop(args):
    return text_result(authed("stop"))


def t_click(kind):
    def f(args):
        return text_result(authed(kind, {"mode": args.get("mode", "once")}))
    return f


def t_attack_entity(args):
    return text_result(authed("attack_entity", {
        "name": args.get("name", ""), "max_dist": args.get("max_dist", 8.0)}))


def t_combat_start(args):
    timeout_ms = int(args.get("timeout_ms", 60000))
    r = authed("combat_start", {
        "name": args.get("name", ""),
        "reach": args.get("reach", 3.0),
        "cooldown_ms": args.get("cooldown_ms", 600),
        "timeout_ms": timeout_ms,
        "max_swings": args.get("max_swings", 0),
        "accuracy_pct": args.get("accuracy_pct", 100.0)})
    cid = r["id"]
    deadline = time.time() + timeout_ms / 1000 + 15
    while time.time() < deadline:
        time.sleep(0.25)
        st = authed("combat_status", {"id": cid})
        if st["status"] != "running":
            return text_result(st)
    authed("combat_cancel", {"id": cid})
    return text_result({"id": cid, "status": "failed", "detail": "sidecar poll timeout"})


def t_combat_status(args):
    return text_result(authed("combat_status", {"id": args["id"]}))


def t_combat_cancel(args):
    return text_result(authed("combat_cancel", {}))


def _poll_sequence(sid, budget_ms):
    deadline = time.time() + budget_ms / 1000 + 10
    while time.time() < deadline:
        time.sleep(0.1)
        st = authed("sequence_status", {"id": sid})
        if st["status"] != "running":
            return text_result(st)
    authed("sequence_cancel", {"id": sid})
    return text_result({"id": sid, "status": "failed", "detail": "sidecar poll timeout"})


def t_sneak_tap(args):
    taps = int(args.get("taps", 1))
    tap_ms = int(args.get("tap_ms", 120))
    gap_ms = int(args.get("gap_ms", 150))
    hold_after_ms = int(args.get("hold_after_ms", 0))
    r = authed("sequence_start", {
        "kind": "sneak_taps", "taps": taps, "tap_ms": tap_ms,
        "gap_ms": gap_ms, "hold_after_ms": hold_after_ms})
    if r.get("started") is False:
        return text_result(r)
    budget = taps * (tap_ms + gap_ms) + hold_after_ms + 5000
    return _poll_sequence(r["id"], budget)


def t_crit_attack(args):
    timeout_ms = int(args.get("timeout_ms", 6000))
    r = authed("sequence_start", {
        "kind": "crit_attack", "name": args.get("name", ""),
        "max_dist": args.get("max_dist", 8.0),
        "min_fall": args.get("min_fall", 0.15),
        "min_charge": args.get("min_charge", 0.9),
        "swing_dist": args.get("swing_dist", 3.4),
        "sprint": args.get("sprint", False), "timeout_ms": timeout_ms})
    if r.get("started") is False:
        return text_result(r)
    return _poll_sequence(r["id"], timeout_ms)


def t_cb3_sequence(args):
    timeout_ms = int(args.get("timeout_ms", 25000))
    r = authed("sequence_start", {
        "kind": "cb3_sequence", "name": args.get("name", ""),
        "max_dist": args.get("max_dist", 8.0),
        "min_fall": args.get("min_fall", 0.15),
        "min_charge": args.get("min_charge", 0.9),
        "swing_dist": args.get("swing_dist", 3.4),
        "timeout_ms": timeout_ms})
    if r.get("started") is False:
        return text_result(r)
    return _poll_sequence(r["id"], timeout_ms)


def t_sequence_status(args):
    return text_result(authed("sequence_status", {"id": args["id"]}))


def t_sequence_cancel(args):
    return text_result(authed("sequence_cancel", {}))


def t_select_hotbar(args):
    return text_result(authed("select_hotbar", {"slot": args["slot"]}))


def t_equip(args):
    return text_result(authed("equip", {"item": args["item"]}))


def t_swap_slots(args):
    return text_result(authed("swap_slots", {"a": args["a"], "b": args["b"]}))


def t_drop_item(args):
    return text_result(authed("drop_item", {
        "slot": args["slot"], "all": args.get("all", False)}))


def t_swap_hands(args):
    return text_result(authed("swap_hands", {}))


def t_pick_block(args):
    return text_result(authed("pick_block", {
        k: args[k] for k in ("x", "y", "z") if k in args}))


def t_place_block(args):
    return text_result(authed("place_block", {
        k: args[k] for k in ("x", "y", "z", "face", "facing", "hand") if k in args}))


def t_enter_vehicle(args):
    return text_result(authed("enter_vehicle", {
        "name": args.get("name", ""), "max_dist": args.get("max_dist", 6.0)}))


def t_exit_vehicle(args):
    return text_result(authed("exit_vehicle"))


def t_glide_start(args):
    return text_result(authed("glide_start", {}))


def t_glide_stop(args):
    return text_result(authed("glide_stop", {}))


def t_rocket_boost(args):
    return text_result(authed("rocket_boost", {}))


def t_send_command(args):
    return text_result(authed("send_command", {"command": args["command"]}))


def t_disconnect(args):
    try:
        return text_result(authed("disconnect"))
    finally:
        heartbeat_stop.set()
        session.update(token=None, gen=None, controller=None)


TOOLS = [
    ("take_control", "Take the body controller lock (bumps generation, invalidates any previous controller) and start heartbeating.",
     {"type": "object", "properties": {"controller": {"type": "string", "default": "iris-mcp"}}}, t_take_control),
    ("release_control", "Release the controller lock and stop all motion.", {"type": "object", "properties": {}}, t_release_control),
    ("heartbeat", "Send one heartbeat to the body (also sent automatically every 250 ms while control is held).", {"type": "object", "properties": {}}, t_heartbeat),
    ("get_state", "Structured state: position/rotation, health/hunger/XP, inventory (each item carries lore lines and a section label: hotbar/main/armor_*/offhand) plus a separate armor enumeration (head/chest/legs/feet), nearby entities, crosshair target, open screen, chat tail, plus vehicle state (is_passenger + vehicle type/name/uuid/pos when riding) and gliding state (fall_flying, fall_fly_ticks, elytra_equipped), plus an effects list (ST2: each active status effect with id, amplifier, level, remaining duration_ticks, infinite flag), plus a hud section: boss_bars (name/progress/color/overlay per active bar), titles (title, subtitle, action_bar + remaining ticks), scoreboard (per display slot: objective, display name, top-15 entries owner/value/display), and tab_list (header, footer, listed players with latency/gamemode/team).",
     {"type": "object", "properties": {"entity_radius": {"type": "number", "default": 16}, "chat_lines": {"type": "integer", "default": 20}}}, t_get_state),
    ("click_slot", "Click a slot in the open container menu by menu slot index (read slots from get_state's container field first). click_type: pickup (button 0=left/1=right, default), right, shift (quick-move), swap (button=hotbar 0-8 or 40=offhand), clone (middle, creative), throw (one item), throw_stack, double (pickup-all matching), drag (QUICK_CRAFT: pass slots array + drag_mode even|one|clone). Returns the carried stack after the click.",
     {"type": "object", "properties": {"slot": {"type": "integer"}, "button": {"type": "integer", "default": 0}, "click_type": {"type": "string", "default": "pickup"}, "slots": {"type": "array", "items": {"type": "integer"}}, "drag_mode": {"type": "string", "default": "even"}}, "required": ["slot"]}, t_click_slot),
    ("press_button", "Press a button on the open GUI/dialog screen whose label contains the match text (case-insensitive). Returns the pressed label, or all available labels when nothing matches.",
     {"type": "object", "properties": {"match": {"type": "string"}}, "required": ["match"]}, t_press_button),
    ("close_screen", "Close any open GUI screen (menu, container) so the body can move and act in the world.",
     {"type": "object", "properties": {}}, t_close_screen),
    ("get_frame", "Newest framebuffer frame as a PNG image (age_ms picks a frame that old from the ring buffer).",
     {"type": "object", "properties": {"age_ms": {"type": "integer", "default": 0}}}, t_get_frame),
    ("look_at", "Turn the head to face a world position.", {"type": "object", "properties": {"x": {"type": "number"}, "y": {"type": "number"}, "z": {"type": "number"}}, "required": ["x", "y", "z"]}, t_look_at),
    ("look", "Set absolute yaw/pitch.", {"type": "object", "properties": {"yaw": {"type": "number"}, "pitch": {"type": "number", "default": 0}}, "required": ["yaw"]}, t_look),
    ("move_to", "Reflex move: walk to (x, z) inside the body at tick rate until within radius or timeout. Blocks until the reflex finishes.",
     {"type": "object", "properties": {"x": {"type": "number"}, "z": {"type": "number"}, "radius": {"type": "number", "default": 0.6}, "timeout_ms": {"type": "integer", "default": 20000}, "sprint": {"type": "boolean", "default": False}}, "required": ["x", "z"]}, t_move_to),
    ("move", "Hold raw movement keys, optionally for duration_ms then auto-release.",
     {"type": "object", "properties": {"forward": {"type": "boolean"}, "back": {"type": "boolean"}, "left": {"type": "boolean"}, "right": {"type": "boolean"}, "jump": {"type": "boolean"}, "sneak": {"type": "boolean"}, "sprint": {"type": "boolean"}, "duration_ms": {"type": "integer"}}}, t_move),
    ("stop", "Stop all movement and held clicks immediately.", {"type": "object", "properties": {}}, t_stop),
    ("attack", "Attack: mode once (one click at the crosshair target), hold, or release.",
     {"type": "object", "properties": {"mode": {"type": "string", "enum": ["once", "hold", "release"], "default": "once"}}}, t_click("attack")),
    ("attack_entity", "Direct attack on a LivingEntity matching name (type id or display name substring; named target preferred): reach measured to the target's bounding box, aims at 60% height and attacks the entity itself, bypassing the crosshair raycast. Non-living entities (clouds, dragon parts, fireballs) are never selected.",
     {"type": "object", "properties": {"name": {"type": "string"}, "max_dist": {"type": "number", "default": 8.0}}}, t_attack_entity),
    ("combat_start", "Combat tracker (aim.js port): per-tick target tracking with velocity lead; swings only inside the bounding-box reach gate + aim gate + cooldown gate. Blocks until the fight ends (target killed/lost, max_swings, or timeout). Returns swing/gate counts and damage dealt (target HP drop).",
     {"type": "object", "properties": {"name": {"type": "string"}, "reach": {"type": "number", "default": 3.0}, "cooldown_ms": {"type": "integer", "default": 600}, "timeout_ms": {"type": "integer", "default": 60000}, "max_swings": {"type": "integer", "default": 0}, "accuracy_pct": {"type": "number", "default": 100.0}}, "required": ["name"]}, t_combat_start),
    ("combat_status", "Status/stats of a combat tracker run by id.", {"type": "object", "properties": {"id": {"type": "integer"}}, "required": ["id"]}, t_combat_status),
    ("combat_cancel", "Cancel the running combat tracker.", {"type": "object", "properties": {}}, t_combat_cancel),
    ("sneak_tap", "G8 sneak-tap sequence (MV3/NPC2): timed sneak on/off tap pairs executed at tick rate inside the body — tap_ms is clamped to 40-290 ms (an MV3 tap must stay under 300 ms), gap_ms between taps, optional hold_after_ms keeps sneak held after the last tap (ledge hold). Blocks until done and returns per-tap on/off timestamps with measured durations. No Combat Mode needed. Dialog/NPC2 use: repeated taps advance dialog at a provable cadence; get_state reports sneaking for readback.",
     {"type": "object", "properties": {"taps": {"type": "integer", "default": 1, "minimum": 1, "maximum": 10}, "tap_ms": {"type": "integer", "default": 120}, "gap_ms": {"type": "integer", "default": 150}, "hold_after_ms": {"type": "integer", "default": 0}}}, t_sneak_tap),
    ("crit_attack", "G8 crit / sprint-knockback attack (CB3): single tick-timed swing executed inside the body. Default crit mode: jumps, waits until airborne and FALLING (vy<0, the vanilla crit window), re-aims every tick and swings — returns vy/fall_distance/attack_charge/falling flags measured at the swing. sprint=true: holds sprint+forward and swings while sprinting (sprint-knockback). Ungated (no Combat Mode needed, like sneak_taps). Crit swing waits for fallDistance>=min_fall (default 0.15) AND attack charge>=min_charge (default 0.9); sprint swing waits for sprinting AND charge>=min_charge. Blocks until the swing lands or timeout.",
     {"type": "object", "properties": {"name": {"type": "string"}, "max_dist": {"type": "number", "default": 8.0}, "sprint": {"type": "boolean", "default": False}, "min_fall": {"type": "number", "default": 0.15}, "min_charge": {"type": "number", "default": 0.9}, "swing_dist": {"type": "number", "default": 3.4}, "timeout_ms": {"type": "integer", "default": 6000}}, "required": ["name"]}, t_crit_attack),
    ("cb3_sequence", "CB3 combined sequence: ONE tick-driven sequence producing both CB3 DAMAGE lines in order — leg 0 sprint-knockback (full-charge swing while sprinting), leg 1 charge recovery + re-approach, leg 2 falling crit (swing only with fallDistance>=min_fall and charge>=min_charge). Returns per-swing telemetry in swings[]. Ungated. Blocks until both swings land or timeout.",
     {"type": "object", "properties": {"name": {"type": "string"}, "max_dist": {"type": "number", "default": 8.0}, "min_fall": {"type": "number", "default": 0.15}, "min_charge": {"type": "number", "default": 0.9}, "swing_dist": {"type": "number", "default": 3.4}, "timeout_ms": {"type": "integer", "default": 25000}}, "required": ["name"]}, t_cb3_sequence),
    ("sequence_status", "Status of a G8 sequence (sneak_taps/crit_attack) by id, including tap_events or swing measurements.", {"type": "object", "properties": {"id": {"type": "integer"}}, "required": ["id"]}, t_sequence_status),
    ("sequence_cancel", "Cancel the running G8 sequence.", {"type": "object", "properties": {}}, t_sequence_cancel),
    ("use", "Use/interact: mode once (one click at the crosshair target), hold, or release.",
     {"type": "object", "properties": {"mode": {"type": "string", "enum": ["once", "hold", "release"], "default": "once"}}}, t_click("use")),
    ("select_hotbar", "Select hotbar slot 0-8.", {"type": "object", "properties": {"slot": {"type": "integer", "minimum": 0, "maximum": 8}}, "required": ["slot"]}, t_select_hotbar),
    ("equip", "Equip an inventory item to the hand: hotbar items are selected, main-inventory items are swapped into the selected hotbar slot. Matches item id or display name.",
     {"type": "object", "properties": {"item": {"type": "string"}}, "required": ["item"]}, t_equip),
    ("swap_slots", "Swap the contents of two player-inventory slots (indices 0-8 hotbar, 9-35 main, 36 feet, 37 legs, 38 chest, 39 head, 40 offhand). No container may be open; close it first with close_screen.",
     {"type": "object", "properties": {"a": {"type": "integer", "minimum": 0, "maximum": 40}, "b": {"type": "integer", "minimum": 0, "maximum": 40}}, "required": ["a", "b"]}, t_swap_slots),
    ("drop_item", "Drop items from a player-inventory slot (indices as in swap_slots): one item by default, the whole stack when all=true. No container may be open.",
     {"type": "object", "properties": {"slot": {"type": "integer", "minimum": 0, "maximum": 40}, "all": {"type": "boolean", "default": False}}, "required": ["slot"]}, t_drop_item),
    ("swap_hands", "Swap the main-hand (selected hotbar) stack with the offhand stack (CB6) — the vanilla swap-hands action. No container may be open. Returns both hands before/after.",
     {"type": "object", "properties": {}}, t_swap_hands),
    ("pick_block", "Pick block (BK3): select the item for a target block — explicit x/y/z, or the crosshair block when omitted. Hotbar items are selected, main-inventory items swapped into the selected hotbar slot; creative mirrors vanilla pick (adds the item when not carried), survival returns picked:false when not carried.",
     {"type": "object", "properties": {"x": {"type": "integer"}, "y": {"type": "integer"}, "z": {"type": "integer"}}}, t_pick_block),
    ("place_block", "Place the held block with explicit face + facing choice (BK2): target block x/y/z (or crosshair block), face up|down|north|south|east|west chooses the side placed against, facing north|south|east|west turns the player first so directional blocks orient that way, hand main|offhand. Returns placed_pos to verify. Server rules decide the final state.",
     {"type": "object", "properties": {"x": {"type": "integer"}, "y": {"type": "integer"}, "z": {"type": "integer"}, "face": {"type": "string", "enum": ["up", "down", "north", "south", "east", "west"]}, "facing": {"type": "string", "enum": ["north", "south", "east", "west"]}, "hand": {"type": "string", "enum": ["main", "offhand"], "default": "main"}}}, t_place_block),
    ("enter_vehicle", "Mount the nearest rideable vehicle (boat, minecart, horse, donkey, mule, pig, strider, camel, llama, raft) within max_dist; optional name filters by type id or display name substring (named match preferred). Mounting is server-confirmed — check get_state vehicle.is_passenger. While riding, move/move_to keys steer the vehicle.",
     {"type": "object", "properties": {"name": {"type": "string"}, "max_dist": {"type": "number", "default": 6.0}}}, t_enter_vehicle),
    ("exit_vehicle", "Dismount from the current vehicle (stopRiding). Returns what was being ridden.",
     {"type": "object", "properties": {}}, t_exit_vehicle),
    ("glide_start", "Start elytra gliding: equips an elytra from the inventory into the chest slot if needed, then starts fall flying. Refuses on the ground (vanilla rule) — jump or fall first. get_state reports fall_flying/fall_fly_ticks/elytra_equipped.",
     {"type": "object", "properties": {}}, t_glide_start),
    ("glide_stop", "Stop elytra gliding (stopFallFlying); landing also ends a glide.",
     {"type": "object", "properties": {}}, t_glide_stop),
    ("rocket_boost", "Use a firework rocket from the inventory while elytra gliding for a speed boost. Requires fall flying first (glide_start); refuses otherwise.",
     {"type": "object", "properties": {}}, t_rocket_boost),
    ("send_command", "Send a chat command (without the leading slash) as the player.",
     {"type": "object", "properties": {"command": {"type": "string"}}, "required": ["command"]}, t_send_command),
    ("disconnect", "Disconnect the body from the server (back to title) and release control.", {"type": "object", "properties": {}}, t_disconnect),
    ("respawn", "Respawn the body (LF3): only acts when the player is dead or the death screen is open; returns respawned:false with a reason when alive or not in world. A respawn_requested event is recorded in the event stream.", {"type": "object", "properties": {}}, t_respawn),
    ("get_events", "Body event stream (LF2/VIS7 + VIS6): bounded ring of observed events — damage, heal, death, respawn, respawn_requested, screen (menu open/close/change), effects (added/removed/active diffs), and sound (played sounds with id/source/pos). Each event carries seq, at_ms, and detail.frame_age_ms so get_frame(age_ms=frame_age_ms) fetches the near-event frame. Pass since_seq to poll incrementally, limit to cap the batch, clear=true to drain the ring. get_state also carries the live effects read (ST2: id, amplifier, level, duration_ticks, infinite per active effect).", {"type": "object", "properties": {"since_seq": {"type": "integer", "default": 0}, "limit": {"type": "integer", "default": 50}, "clear": {"type": "boolean", "default": False}}}, t_get_events),
]
TOOL_FUNCS = {name: fn for name, _, _, fn in TOOLS}

# ---------------------------------------------------------------- MCP stdio

def send(msg):
    sys.stdout.write(json.dumps(msg) + "\n")
    sys.stdout.flush()


def handle(req):
    method = req.get("method", "")
    rid = req.get("id")
    if method == "initialize":
        return {"jsonrpc": "2.0", "id": rid, "result": {
            "protocolVersion": req.get("params", {}).get("protocolVersion", "2024-11-05"),
            "capabilities": {"tools": {}},
            "serverInfo": {"name": "iris-body", "version": "0.1.0"}}}
    if method == "ping":
        return {"jsonrpc": "2.0", "id": rid, "result": {}}
    if method == "tools/list":
        return {"jsonrpc": "2.0", "id": rid, "result": {"tools": [
            {"name": n, "description": d, "inputSchema": s} for n, d, s, _ in TOOLS]}}
    if method == "tools/call":
        params = req.get("params", {})
        name = params.get("name", "")
        fn = TOOL_FUNCS.get(name)
        if fn is None:
            return {"jsonrpc": "2.0", "id": rid, "result": {
                "content": [{"type": "text", "text": f"unknown tool {name}"}], "isError": True}}
        try:
            result = fn(params.get("arguments") or {})
            return {"jsonrpc": "2.0", "id": rid, "result": result}
        except Exception as e:
            return {"jsonrpc": "2.0", "id": rid, "result": {
                "content": [{"type": "text", "text": f"error: {e}"}], "isError": True}}
    if rid is not None:
        return {"jsonrpc": "2.0", "id": rid, "error": {"code": -32601, "message": f"method not found: {method}"}}
    return None  # notification


def main():
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        try:
            req = json.loads(line)
        except Exception:
            continue
        resp = handle(req)
        if resp is not None:
            send(resp)


if __name__ == "__main__":
    main()
