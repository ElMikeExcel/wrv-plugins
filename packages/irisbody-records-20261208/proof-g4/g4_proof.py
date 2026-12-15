#!/usr/bin/env python3
"""
g4_proof.py - G4 session staging proof, rework, driver v2.

Proves the three IrisBody action tools (swap_hands, pick_block, place_block)
in one unattended run, through the MCP sidecar exactly as Iris calls them.
It stages the server itself over a console it owns (RCON, or console.fifo
as a fallback), checks the staging before each leg, and never waits on a
file that someone else has to write.

Every leg is judged twice: by the server (console `execute if ...` tests,
the ground truth) and by the body's own get_state. Both must agree.

Commands
  show         Print the staging commands and tool arguments. Sends nothing.
  probe-state  Start the sidecar, take control, save tools/list and one
               get_state to --out, release. Use once to confirm field paths.
  run          The proof: preflight, then swap_hands, place_block, pick_block.
  selftest     Desk test against a simulated sidecar and server.

Exit codes: 0 all 5 legs proven; 1 a leg failed; 2 a blocker stopped the
run; 3 refused before start (build pin, arguments).

Standard library only. Python 3.8+.
"""

import argparse
import datetime
import errno
import hashlib
import json
import math
import os
import queue
import random
import re
import shlex
import socket
import string
import struct
import subprocess
import sys
import threading
import time

VERSION = "v2"
HERE = os.path.dirname(os.path.abspath(__file__))
MISSING = object()
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}
# Minecraft yaw for a body looking each way (south 0, west 90, north 180, east -90).
YAW = {"south": 0.0, "west": 90.0, "north": 180.0, "east": -90.0}


def yaw_diff(a, b):
    """Smallest angle between two yaws, in degrees (0 to 180)."""
    return abs((float(a) - float(b) + 180.0) % 360.0 - 180.0)


def dir_of_yaw(y):
    return min(YAW, key=lambda d: yaw_diff(y, YAW[d]))
LEG_ORDER = ["tools_present", "in_world", "swap_hands", "place_block", "pick_block"]


# ---------------------------------------------------------------------------
# Errors and evidence
# ---------------------------------------------------------------------------
class Blocker(Exception):
    """Stops the whole run. kind is one word: BUILD CONSOLE SIDECAR TOOLS
    CONTROL SCHEMA STAGE TIME."""
    def __init__(self, kind, msg):
        super().__init__("%s: %s" % (kind, msg))
        self.kind, self.msg = kind, msg


class ToolError(Exception):
    pass


def iso():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


class Evidence:
    def __init__(self, out_dir, quiet=False):
        self.out_dir, self.quiet = out_dir, quiet
        self.lines, self.legs, self.blocker = [], {}, None
        self.t0 = time.monotonic()
        self._f = None
        if out_dir:
            os.makedirs(out_dir, exist_ok=True)
            self._f = open(os.path.join(out_dir, "calls.jsonl"), "w", encoding="utf-8")

    def log(self, kind, **kw):
        e = {"t": iso(), "ms": round((time.monotonic() - self.t0) * 1000), "kind": kind}
        e.update(kw)
        if self._f:
            self._f.write(json.dumps(e, default=str) + "\n")
            self._f.flush()

    def say(self, line):
        self.lines.append(line)
        if not self.quiet:
            print(line, flush=True)

    def leg(self, name, ok, build, detail, attempts=1, reason=None):
        t = iso()
        self.legs[name] = {"result": "PROVEN" if ok else "FAILED", "at": t, "attempts": attempts,
                           "reason": reason, "detail": detail}
        if ok:
            self.say("LEG %s proven on build %s at %s" % (name, build, t))
        else:
            self.say("LEG %s FAILED on build %s at %s: %s" % (name, build, t, reason))

    def stop(self, b):
        self.blocker = {"kind": b.kind, "msg": b.msg, "at": iso()}
        self.say("BLOCKER %s: %s" % (b.kind, b.msg))

    def seal(self, summary):
        if not self.out_dir:
            return
        if self._f:
            self._f.close()
            self._f = None
        with open(os.path.join(self.out_dir, "legs.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(self.lines) + "\n")
        with open(os.path.join(self.out_dir, "summary.json"), "w", encoding="utf-8") as f:
            json.dump(summary, f, indent=2, default=str)
        seal = []
        for name in ("calls.jsonl", "legs.txt", "summary.json"):
            with open(os.path.join(self.out_dir, name), "rb") as f:
                seal.append("%s  %s" % (hashlib.sha256(f.read()).hexdigest(), name))
        with open(os.path.join(self.out_dir, "SEAL.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(seal) + "\n")


# ---------------------------------------------------------------------------
# MCP sidecar client (stdio, newline-delimited JSON-RPC 2.0)
# ---------------------------------------------------------------------------
class StdioTransport:
    def __init__(self, cmd, stderr_path=None):
        err = open(stderr_path, "w") if stderr_path else subprocess.DEVNULL
        try:
            self.p = subprocess.Popen(shlex.split(cmd), stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                      stderr=err, text=True, bufsize=1)
        except OSError as e:
            raise Blocker("SIDECAR", "could not start sidecar (%s): %s" % (cmd, e))
        self.q = queue.Queue()
        threading.Thread(target=self._read, daemon=True).start()

    def _read(self):
        for line in self.p.stdout:
            self.q.put(line)
        self.q.put(None)

    def send(self, obj):
        try:
            self.p.stdin.write(json.dumps(obj) + "\n")
            self.p.stdin.flush()
        except (BrokenPipeError, OSError) as e:
            raise Blocker("SIDECAR", "sidecar input closed: %s" % e)

    def recv(self, timeout):
        return self.q.get(timeout=timeout)

    def close(self):
        try:
            self.p.stdin.close()
            self.p.wait(timeout=5)
        except Exception:
            self.p.kill()


class Mcp:
    def __init__(self, transport, ev, timeout_s=15.0):
        self.t, self.ev, self.timeout_s, self.nid = transport, ev, timeout_s, 0
        self.tools = {}

    def request(self, method, params=None):
        self.nid += 1
        rid = self.nid
        self.t.send({"jsonrpc": "2.0", "id": rid, "method": method, "params": params or {}})
        deadline = time.monotonic() + self.timeout_s
        while True:
            left = deadline - time.monotonic()
            if left <= 0:
                raise Blocker("SIDECAR", "no answer to %s within %.0f s" % (method, self.timeout_s))
            try:
                line = self.t.recv(left)
            except queue.Empty:
                continue
            if line is None:
                raise Blocker("SIDECAR", "sidecar exited during %s" % method)
            msg = line if isinstance(line, dict) else _json_or_none(line)
            if not isinstance(msg, dict):
                continue
            if "method" in msg and "id" in msg:      # a request from the sidecar: refuse politely
                self.t.send({"jsonrpc": "2.0", "id": msg["id"],
                             "error": {"code": -32601, "message": "not supported by g4_proof"}})
                continue
            if msg.get("id") != rid:
                continue
            if "error" in msg:
                raise ToolError("%s: %s" % (method, msg["error"].get("message", msg["error"])))
            return msg.get("result", {})

    def initialize(self):
        r = self.request("initialize", {"protocolVersion": "2025-06-18", "capabilities": {},
                                        "clientInfo": {"name": "g4-proof", "version": VERSION}})
        self.t.send({"jsonrpc": "2.0", "method": "notifications/initialized"})
        return r

    def list_tools(self):
        tools, cursor = {}, None
        for _ in range(20):
            r = self.request("tools/list", {"cursor": cursor} if cursor else {})
            for t in r.get("tools", []):
                tools[t["name"]] = t
            cursor = r.get("nextCursor")
            if not cursor:
                break
        self.tools = tools
        return tools

    def call(self, name, args=None):
        args = args or {}
        t0 = time.monotonic()
        try:
            raw = self.request("tools/call", {"name": name, "arguments": args})
            data = unwrap(raw)
        except ToolError as e:
            self.ev.log("tool", name=name, args=args, error=str(e), rt_ms=_ms(t0))
            if _control_lost(str(e)):
                raise Blocker("CONTROL", "%s refused: %s" % (name, e))
            raise
        self.ev.log("tool", name=name, args=args, result=data, rt_ms=_ms(t0))
        return data


def _ms(t0):
    return round((time.monotonic() - t0) * 1000, 1)


def _json_or_none(s):
    try:
        return json.loads(s)
    except Exception:
        return None


def _control_lost(text):
    t = text.lower()
    return any(k in t for k in ("not_controller", "not controller", "control lost", "bad token",
                                "stale generation", "not in world", "not_in_world"))


def _text_of(r):
    return "\n".join(c.get("text", "") for c in r.get("content", []) if c.get("type") == "text")


def unwrap(r):
    if r.get("isError"):
        raise ToolError(_text_of(r) or "tool reported an error")
    data = r.get("structuredContent")
    if data is None:
        txt = _text_of(r)
        data = _json_or_none(txt)
        if data is None:
            data = {"text": txt}
    if isinstance(data, dict) and "ok" in data and ("result" in data or "error" in data):
        if not data["ok"]:
            raise ToolError(str(data.get("error")))
        data = data.get("result")
    return data


# ---------------------------------------------------------------------------
# Console: RCON (primary) or console.fifo + latest.log (fallback)
# ---------------------------------------------------------------------------
class RconConsole:
    def __init__(self, host, port, password, timeout_s=5.0):
        self.rid = 0
        try:
            self.s = socket.create_connection((host, port), timeout=timeout_s)
        except OSError as e:
            raise Blocker("CONSOLE", "RCON %s:%s unreachable: %s" % (host, port, e))
        if self._req(3, password)[0] == -1:
            raise Blocker("CONSOLE", "RCON password refused")

    def _pkt(self, rid, ptype, body):
        b = body.encode("utf-8") + b"\x00\x00"
        self.s.sendall(struct.pack("<iii", len(b) + 8, rid, ptype) + b)

    def _read(self):
        n = struct.unpack("<i", self._exact(4))[0]
        data = self._exact(n)
        rid, ptype = struct.unpack("<ii", data[:8])
        return rid, ptype, data[8:-2].decode("utf-8", "replace")

    def _exact(self, n):
        buf = b""
        while len(buf) < n:
            chunk = self.s.recv(n - len(buf))
            if not chunk:
                raise Blocker("CONSOLE", "RCON connection closed")
            buf += chunk
        return buf

    def _req(self, ptype, body):
        self.rid += 1
        self._pkt(self.rid, ptype, body)
        rid, _, text = self._read()
        if ptype == 3 and rid == self.rid:   # some servers send an empty type-0 first
            return rid, text
        while rid not in (self.rid, -1):
            rid, _, text = self._read()
        return rid, text

    def run(self, cmd):
        return self._req(2, cmd)[1]


class FifoConsole:
    """Writes to the server's stdin fifo without blocking, reads replies from
    latest.log between two `say` markers. No reader on the fifo is an
    immediate CONSOLE blocker, never a wait."""
    def __init__(self, fifo, log_path, timeout_s=5.0):
        self.log_path, self.timeout_s = log_path, timeout_s
        try:
            self.fd = os.open(fifo, os.O_WRONLY | os.O_NONBLOCK)
        except OSError as e:
            why = "no server is reading it" if e.errno == errno.ENXIO else str(e)
            raise Blocker("CONSOLE", "cannot open %s: %s" % (fifo, why))
        if not os.path.exists(log_path):
            raise Blocker("CONSOLE", "server log %s not found" % log_path)

    def run(self, cmd):
        n = "".join(random.choice(string.ascii_lowercase) for _ in range(8))
        start = os.path.getsize(self.log_path)
        os.write(self.fd, ("say G4Q %s\n%s\nsay G4E %s\n" % (n, cmd, n)).encode("utf-8"))
        deadline = time.monotonic() + self.timeout_s
        while time.monotonic() < deadline:
            with open(self.log_path, "r", encoding="utf-8", errors="replace") as f:
                f.seek(start)
                text = f.read()
            if ("G4E %s" % n) in text:
                lines = text.splitlines()
                a = next(i for i, l in enumerate(lines) if ("G4Q %s" % n) in l)
                b = next(i for i, l in enumerate(lines) if ("G4E %s" % n) in l)
                return "\n".join(lines[a + 1:b])
            time.sleep(0.05)
        raise Blocker("CONSOLE", "server never echoed console marker for: %s" % cmd)


class Server:
    def __init__(self, console, player, ev):
        self.c, self.p, self.ev = console, player, ev

    def cmd(self, c):
        out = self.c.run(c)
        self.ev.log("console", cmd=c, out=out)
        return out

    def test(self, c):
        out = self.cmd(c)
        passed = "Test passed" in out
        m = re.search(r"count:\s*(\d+)", out, re.IGNORECASE)
        return passed, (int(m.group(1)) if m else (1 if passed else 0))

    def items(self, slot, item):
        ok, n = self.test("execute if items entity %s %s %s" % (self.p, slot, item))
        return n if ok else 0

    def block(self, x, y, z, spec):
        return self.test("execute if block %d %d %d %s" % (x, y, z, spec))[0]

    def survival(self):
        return self.test("execute if entity @a[name=%s,gamemode=survival]" % self.p)[0]

    def yaw(self):
        """Server-side yaw of the player, from `data get entity <p> Rotation`, or None."""
        out = self.cmd("data get entity %s Rotation" % self.p)
        m = re.search(r"\[\s*(-?\d+(?:\.\d+)?)[fd]?\s*,", out)
        return float(m.group(1)) if m else None

    def online(self):
        return re.search(r"(^|[\s,:])%s($|[\s,])" % re.escape(self.p), self.cmd("list")) is not None


# ---------------------------------------------------------------------------
# Reading get_state without knowing its exact shape
# ---------------------------------------------------------------------------
def dig(d, path):
    for part in path.split("."):
        if isinstance(d, dict) and part in d:
            d = d[part]
        elif isinstance(d, list) and part.isdigit() and int(part) < len(d):
            d = d[int(part)]
        else:
            return MISSING
    return d


def field(state, names):
    for n in names:
        v = dig(state, n)
        if v is not MISSING:
            return v, n
    return MISSING, None


def norm_id(s):
    s = str(s).strip().lower()
    return s if ":" in s else "minecraft:" + s


def norm_item(v):
    """(id, count) or None for an empty slot."""
    if v is None or v == {} or v == "":
        return None
    if isinstance(v, dict):
        iid = next((v[k] for k in ("id", "item", "name", "type") if k in v and v[k]), None)
        if iid is None:
            return None
        cnt = next((v[k] for k in ("count", "amount", "qty") if k in v), 1)
        iid = norm_id(iid)
        return None if iid in ("minecraft:air",) or int(cnt) <= 0 else (iid, int(cnt))
    if isinstance(v, str):
        m = re.fullmatch(r"\s*([\w:.\-]+)\s*(?:[x*]\s*(\d+))?\s*", v)
        if not m:
            return None
        iid = norm_id(m.group(1))
        return None if iid == "minecraft:air" else (iid, int(m.group(2) or 1))
    return None


def norm_slots(v):
    if isinstance(v, list):
        out = {}
        for i, it in enumerate(v):
            idx = it.get("slot", i) if isinstance(it, dict) else i
            n = norm_item(it)
            if n:
                out[int(idx)] = n
        return out
    if isinstance(v, dict):
        keys = [k for k in v if str(k).isdigit()]
        if not keys:
            return None
        return {int(k): norm_item(v[k]) for k in keys if norm_item(v[k])}
    return None


def norm_pos(v):
    if isinstance(v, (list, tuple)) and len(v) >= 3:
        return tuple(float(a) for a in v[:3])
    if isinstance(v, dict) and all(k in v for k in "xyz"):
        return (float(v["x"]), float(v["y"]), float(v["z"]))
    if isinstance(v, str):
        parts = re.split(r"[,\s]+", v.strip())
        if len(parts) >= 3:
            try:
                return tuple(float(a) for a in parts[:3])
            except ValueError:
                return None
    return None


def norm_crosshair(v):
    if not isinstance(v, dict):
        return None
    kind = str(v.get("type", v.get("kind", v.get("hit_type", "")))).lower()
    pos = None
    for k in ("pos", "block_pos", "blockPos", "block"):
        if k in v and norm_pos(v[k]):
            pos = tuple(int(a // 1) for a in norm_pos(v[k]))
            break
    if pos is None and all(k in v for k in "xyz"):
        pos = (int(v["x"]), int(v["y"]), int(v["z"]))
    blk = next((v[k] for k in ("block_id", "block", "id", "name") if isinstance(v.get(k), str)), None)
    return {"kind": kind, "pos": pos, "block": norm_id(blk) if blk else None}


class View:
    def __init__(self, state, fields):
        self.raw = state
        self.found = {}
        def get(key):
            v, path = field(state, fields[key])
            if path:
                self.found[key] = path
            return v
        iw, pos = get("in_world"), get("pos")
        self.pos = norm_pos(pos) if pos is not MISSING else None
        self.in_world = bool(iw) if iw is not MISSING else (self.pos is not None)
        gm = get("gamemode")
        self.gamemode = str(gm).lower() if gm is not MISSING else None
        sel = get("selected")
        self.selected = int(sel) if isinstance(sel, (int, float)) or (isinstance(sel, str) and sel.isdigit()) else None
        sl = get("slots")
        self.slots = norm_slots(sl) if sl is not MISSING else None
        if self.slots is None:
            self.found.pop("slots", None)
        mh = get("mainhand")
        if mh is not MISSING:
            self.mainhand, self.has_mainhand = norm_item(mh), True
        elif self.slots is not None and self.selected is not None:
            self.mainhand, self.has_mainhand = self.slots.get(self.selected), True
            self.found["mainhand"] = "slots[selected]"
        else:
            self.mainhand, self.has_mainhand = None, False
        oh = get("offhand")
        self.has_offhand = oh is not MISSING
        self.offhand = norm_item(oh) if self.has_offhand else None
        ch = get("crosshair")
        self.crosshair = norm_crosshair(ch) if ch is not MISSING else None

    def brief(self):
        return {"in_world": self.in_world, "pos": self.pos, "gamemode": self.gamemode, "selected": self.selected,
                "mainhand": self.mainhand, "offhand": self.offhand if self.has_offhand else "n/a",
                "slot9": (self.slots or {}).get(9) if self.slots is not None else "n/a",
                "crosshair": self.crosshair}


# ---------------------------------------------------------------------------
# Tool arguments shaped from the tool's own inputSchema
# ---------------------------------------------------------------------------
def _props(tool):
    return (tool.get("inputSchema") or {}).get("properties") or {}


def pos_args(tool, names, x, y, z):
    props = _props(tool)
    for n in names:
        if n in props:
            t = props[n].get("type")
            if t == "array":
                return {n: [x, y, z]}
            if t == "string":
                return {n: "%d %d %d" % (x, y, z)}
            return {n: {"x": x, "y": y, "z": z}}
    if all(k in props for k in "xyz"):
        return {"x": x, "y": y, "z": z}
    raise Blocker("SCHEMA", "%s takes no block position (looked for %s or x/y/z); properties: %s"
                  % (tool.get("name"), "/".join(names), sorted(props)))


def enum_arg(tool, names, value, required):
    props = _props(tool)
    for n in names:
        if n in props:
            enum = props[n].get("enum")
            if enum:
                hit = [e for e in enum if str(e).lower() == value.lower()]
                if not hit:
                    raise Blocker("SCHEMA", "%s.%s does not accept '%s' (enum %s)" % (tool.get("name"), n, value, enum))
                return {n: hit[0]}
            return {n: value}
    if required:
        raise Blocker("SCHEMA", "%s has no %s argument; properties: %s"
                      % (tool.get("name"), "/".join(names), sorted(props)))
    return {}


# ---------------------------------------------------------------------------
# The proof
# ---------------------------------------------------------------------------
class Proof:
    def __init__(self, plan, mcp, server, ev, build, clock=time.monotonic, sleep=time.sleep):
        self.plan, self.mcp, self.srv, self.ev, self.build = plan, mcp, server, ev, build
        self.clock, self.sleep = clock, sleep
        self.T = plan["timeouts_s"]
        self.tn = plan["tool_names"]
        self.started = clock()
        self.notes = []
        self.found_fields = {}
        self.held = (norm_id(plan["items"]["held"]["id"]), plan["items"]["held"]["count"])
        self.off = (norm_id(plan["items"]["offhand"]["id"]), plan["items"]["offhand"]["count"])
        self.pick = (norm_id(plan["items"]["pick"]["id"]), plan["items"]["pick"]["count"])

    # -- helpers ----------------------------------------------------------
    def state(self):
        st = self.mcp.call(self.tn["get_state"], {})
        if not isinstance(st, dict):
            raise Blocker("SCHEMA", "get_state did not return an object")
        return View(st, self.plan["state_fields"])

    def poll(self, pred, timeout_s):
        """Read get_state until pred(view) is true or time runs out. Returns (ok, view)."""
        deadline = self.clock() + timeout_s
        while True:
            v = self.state()
            if not v.in_world:
                raise Blocker("CONTROL", "body left the world (get_state in_world false)")
            if pred(v):
                return True, v
            if self.clock() >= deadline:
                return False, v
            self.sleep(self.T["poll"])

    def check_time(self):
        if self.clock() - self.started > self.T["run"]:
            raise Blocker("TIME", "run passed its %d s limit" % self.T["run"])

    # -- preflight: re-proves the two banked legs in this same run --------
    def preflight(self):
        if not self.srv.online():
            raise Blocker("STAGE", "%s is not online on the staging server (console `list`)" % self.plan["player"])
        tools = self.mcp.list_tools()
        need = [self.tn[k] for k in ("get_state", "take_control", "swap_hands", "pick_block", "place_block")]
        missing = [t for t in need if t not in tools]
        if missing:
            self.ev.leg("tools_present", False, self.build, {"count": len(tools)}, reason="missing " + ", ".join(missing))
            raise Blocker("TOOLS", "sidecar lacks " + ", ".join(missing))
        self.ev.leg("tools_present", True, self.build, {"count": len(tools), "names": sorted(tools)})
        self.mcp.call(self.tn["take_control"], {"controller": self.plan["controller"]})
        v = self.state()
        self.found_fields = dict(v.found)
        self.ev.log("schema", found=v.found, state=v.raw)
        if not v.has_mainhand:
            raise Blocker("SCHEMA", "get_state shows no held item (needs mainhand, or slots plus selected); found %s"
                          % sorted(v.found))
        for key, why in (("offhand", "swap_hands client readback uses the server only"),
                         ("slots", "pick_block client readback cannot see slot 9; server check covers it"),
                         ("crosshair", "place_block client readback uses held count only; server check covers the block")):
            if key not in v.found:
                self.notes.append("get_state has no %s: %s" % (key, why))
        if not v.in_world or v.pos is None:
            self.ev.leg("in_world", False, self.build, v.brief(), reason="get_state shows no world position")
            raise Blocker("CONTROL", "body is not in the world")
        self.ev.leg("in_world", True, self.build, {"pos": v.pos})
        # Shape the action arguments now, so a schema gap stops the run before any leg.
        t = self.mcp.tools
        an = self.plan["arg_names"]
        tg, sp = self.plan["pick_target"], self.plan["place_support"]
        self.pick_args = pos_args(t[self.tn["pick_block"]], an["pos"], tg["x"], tg["y"], tg["z"])
        pa = pos_args(t[self.tn["place_block"]], an["pos"], sp["x"], sp["y"], sp["z"])
        pa.update(enum_arg(t[self.tn["place_block"]], an["face"], self.plan["place_face"], True))
        fa = enum_arg(t[self.tn["place_block"]], an["facing"], self.plan["place_facing"], False)
        self.facing_offered = bool(fa)
        if not fa:
            self.notes.append("place_block offers no facing argument; facing is not checked")
        pa.update(fa)
        self.place_args = pa

    # -- staging ----------------------------------------------------------
    def stage_cmds(self, leg):
        p, pl = self.plan["player"], self.plan
        sp, a = pl["spawn"], pl["area"]
        cmds = ["gamemode survival %s" % p, "difficulty peaceful", "time set noon", "weather clear",
                "fill %d %d %d %d %d %d %s" % tuple(a["floor"] + [a["floor_block"]]),
                "fill %d %d %d %d %d %d minecraft:air" % tuple(a["clear"]),
                "clear %s" % p, "effect clear %s" % p,
                "tp %s %s %s %s %s %s" % (p, sp["x"], sp["y"], sp["z"], sp["yaw"], sp["pitch"]),
                "item replace entity %s weapon.mainhand with %s %d" % (p, self.held[0], self.held[1]),
                "item replace entity %s weapon.offhand with %s %d" % (p, self.off[0], self.off[1])]
        if leg == "pick_block":
            tg = pl["pick_target"]
            cmds += ["item replace entity %s %s with %s %d" % (p, pl["items"]["pick"]["slot"], self.pick[0], self.pick[1]),
                     "setblock %d %d %d %s" % (tg["x"], tg["y"], tg["z"], tg["block"])]
        return cmds

    def stage_ok_server(self, leg):
        pl, s = self.plan, self.srv
        bad = []
        if not s.survival():
            bad.append("not survival")
        if s.items("weapon.mainhand", self.held[0]) != self.held[1]:
            bad.append("mainhand not %s x%d" % self.held)
        if s.items("weapon.offhand", self.off[0]) != self.off[1]:
            bad.append("offhand not %s x%d" % self.off)
        r = pl["place_result"]
        if not s.block(r["x"], r["y"], r["z"], "minecraft:air"):
            bad.append("place spot not air")
        if leg == "pick_block":
            tg = pl["pick_target"]
            if s.items(pl["items"]["pick"]["slot"], self.pick[0]) != self.pick[1]:
                bad.append("pick item not in %s" % pl["items"]["pick"]["slot"])
            if not s.block(tg["x"], tg["y"], tg["z"], tg["block"]):
                bad.append("pick target block missing")
        return bad

    def stage_ok_client(self, leg, v):
        sp = self.plan["spawn"]
        if v.mainhand != self.held:
            return False
        if v.has_offhand and v.offhand != self.off:
            return False
        if v.gamemode and "survival" not in v.gamemode:
            return False
        if v.pos and max(abs(v.pos[0] - sp["x"]), abs(v.pos[1] - sp["y"]), abs(v.pos[2] - sp["z"])) > 0.3:
            return False
        if leg == "pick_block" and v.slots is not None:
            if v.slots.get(self.plan["items"]["pick"]["slot_index"]) != self.pick:
                return False
        return True

    def stage(self, leg):
        """Stage, then check it on the server and in get_state. One re-stage; a
        second miss is a STAGE blocker."""
        for attempt in (1, 2):
            for c in self.stage_cmds(leg):
                self.srv.cmd(c)
            bad = self.stage_ok_server(leg)
            ok, v = self.poll(lambda vv: self.stage_ok_client(leg, vv), self.T["stage_verify"])
            self.ev.log("stage", leg=leg, attempt=attempt, server_problems=bad, client_ok=ok, view=v.brief())
            if not bad and ok:
                return v
        why = ", ".join(bad) if bad else "get_state never matched the staged inventory: %s" % v.brief()
        raise Blocker("STAGE", "%s staging did not take after 2 tries: %s" % (leg, why))

    # -- legs -------------------------------------------------------------
    def leg_swap(self):
        held, off = self.held, self.off
        detail = {}
        for step, (want_main, want_off) in (("swap", (off, held)), ("swap_back", (held, off))):
            self.mcp.call(self.tn["swap_hands"], {})
            ok, v = self.poll(lambda vv: vv.mainhand == want_main and (not vv.has_offhand or vv.offhand == want_off),
                              self.T["leg_readback"])
            srv_main = self.srv.items("weapon.mainhand", want_main[0])
            srv_off = self.srv.items("weapon.offhand", want_off[0])
            detail[step] = {"client": v.brief(), "server_main": srv_main, "server_off": srv_off}
            if not ok or srv_main != want_main[1] or srv_off != want_off[1]:
                return False, detail, "%s: wanted main %s x%d / off %s x%d; client %s, server main %d off %d" % (
                    step, want_main[0], want_main[1], want_off[0], want_off[1],
                    (v.mainhand, v.offhand if v.has_offhand else "n/a"), srv_main, srv_off)
        return True, detail, None

    def place_spec(self):
        blk = self.held[0]
        if not self.facing_offered:
            return blk, None
        f = self.plan["place_facing"].lower()
        want = f if self.plan.get("facing_param_means", "block") == "block" else OPPOSITE.get(f, f)
        return "%s[facing=%s]" % (blk, want), want

    def body_facing(self):
        """The way the BODY must look for place_block. A directional block such as a
        furnace faces back toward whoever places it, so when the plan's facing means
        the block's facing, the body looks the opposite way. Never map a block facing
        straight to the same-direction yaw."""
        f = self.plan["place_facing"].lower()
        return f if self.plan.get("facing_param_means", "block") in ("body", "player") else OPPOSITE[f]

    def turn_body(self, body_dir):
        """Turn the body to body_dir with the sidecar's own look tools."""
        target = YAW[body_dir]
        t = self.mcp.tools
        look = self.tn.get("look")
        if look in t and "yaw" in _props(t[look]):
            args = {"yaw": target}
            if "pitch" in _props(t[look]):
                args["pitch"] = float(self.plan["spawn"].get("pitch", 0.0))
            self.mcp.call(look, args)
            return "look"
        if self.tn.get("look_at") in t:
            sp = self.plan["spawn"]
            rad = math.radians(target)
            self.mcp.call(self.tn["look_at"], {"x": sp["x"] - 8.0 * math.sin(rad), "y": sp["y"] + 1.62,
                                               "z": sp["z"] + 8.0 * math.cos(rad)})
            return "look_at"
        return "none"

    def sync_yaw(self, target):
        """Read the server's yaw every yaw_poll seconds (50 ms) for up to yaw_sync
        seconds (2 s). True once it is within yaw_tolerance degrees (10) of target."""
        tol = float(self.plan.get("yaw_tolerance_deg", 10.0))
        step = float(self.T.get("yaw_poll", 0.05))
        deadline = self.clock() + float(self.T.get("yaw_sync", 2.0))
        reads = 0
        while True:
            got = self.srv.yaw()
            reads += 1
            if got is not None and yaw_diff(got, target) <= tol:
                return True, got, reads
            if self.clock() >= deadline:
                return False, got, reads
            self.sleep(step)

    def leg_place(self):
        r = self.plan["place_result"]
        yaw_detail = None
        if self.facing_offered:
            body_dir = self.body_facing()
            target = YAW[body_dir]
            how = self.turn_body(body_dir)
            synced, got, reads = self.sync_yaw(target)
            yaw_detail = {"body_facing": body_dir, "wanted": target, "got": got, "reads": reads, "turned_by": how,
                          "synced": synced}
            if not synced:
                # Do not place on a stale yaw: the block would get the wrong facing.
                return False, {"yaw": yaw_detail, "place_called": False}, \
                    "yaw-stale wanted=%s got=%s" % (target, "unreadable" if got is None else got)
        self.mcp.call(self.tn["place_block"], self.place_args)
        want_cnt = self.held[1] - 1
        ok, v = self.poll(lambda vv: vv.mainhand == (self.held[0], want_cnt), self.T["leg_readback"])
        spec, want_facing = self.place_spec()
        placed_any = self.srv.block(r["x"], r["y"], r["z"], self.held[0])
        placed_ok = self.srv.block(r["x"], r["y"], r["z"], spec)
        actual = None
        if placed_any and not placed_ok and want_facing:
            actual = next((f for f in ("north", "south", "east", "west")
                           if self.srv.block(r["x"], r["y"], r["z"], "%s[facing=%s]" % (self.held[0], f))), "?")
        srv_cnt = self.srv.items("weapon.mainhand", self.held[0])
        detail = {"client": v.brief(), "server_block": placed_ok, "server_count": srv_cnt, "spec": spec,
                  "yaw": yaw_detail, "place_called": True}
        cross = "not offered"
        if v.crosshair is not None or "crosshair" in self.found_fields:
            if self.tn.get("look_at") in self.mcp.tools:
                self.mcp.call(self.tn["look_at"], {"x": r["x"] + 0.5, "y": r["y"] + 0.5, "z": r["z"] + 0.5})
                cok, cv = self.poll(lambda vv: vv.crosshair is not None and vv.crosshair["pos"] == (r["x"], r["y"], r["z"])
                                    and (vv.crosshair["block"] in (None, self.held[0])), self.T["leg_readback"])
                cross = "ok" if cok else "mismatch %s" % (cv.crosshair,)
        detail["crosshair"] = cross
        problems = []
        if not placed_any:
            problems.append("no %s at %d %d %d" % (self.held[0], r["x"], r["y"], r["z"]))
        elif not placed_ok:
            problems.append("placed with facing=%s, wanted %s" % (actual, want_facing))
        if srv_cnt != want_cnt or not ok:
            problems.append("held count: server %d, client %s, wanted %d" % (srv_cnt, v.mainhand, want_cnt))
        if cross.startswith("mismatch"):
            problems.append("crosshair " + cross)
        return (not problems), detail, "; ".join(problems) or None

    def leg_pick(self):
        pl = self.plan
        tg, slot9 = pl["pick_target"], pl["items"]["pick"]["slot_index"]
        self.mcp.call(self.tn["pick_block"], self.pick_args)
        def pred(vv):
            if vv.mainhand != self.pick:
                return False
            if vv.slots is not None and vv.slots.get(slot9) == self.pick:
                return False
            return True
        ok, v = self.poll(pred, self.T["leg_readback"])
        srv_main = self.srv.items("weapon.mainhand", self.pick[0])
        srv_old = self.srv.items(pl["items"]["pick"]["slot"], self.pick[0])
        srv_total = self.srv.items("container.*", self.pick[0])
        srv_held_total = self.srv.items("container.*", self.held[0])
        still = self.srv.block(tg["x"], tg["y"], tg["z"], tg["block"])
        detail = {"client": v.brief(), "server_main": srv_main, "server_old_slot": srv_old,
                  "server_total": srv_total, "server_held_total": srv_held_total, "target_still_there": still}
        problems = []
        if not ok:
            problems.append("get_state: held %s, slot9 %s" % (v.mainhand, detail["client"]["slot9"]))
        if srv_main != self.pick[1]:
            problems.append("server mainhand has %d %s" % (srv_main, self.pick[0]))
        if srv_old != 0:
            problems.append("pick item still in %s" % pl["items"]["pick"]["slot"])
        if srv_total != self.pick[1] or srv_held_total != self.held[1]:
            problems.append("inventory totals changed (%s %d, %s %d)" % (self.pick[0], srv_total, self.held[0], srv_held_total))
        if not still:
            problems.append("target block was removed")
        return (not problems), detail, "; ".join(problems) or None

    def run_leg(self, name, fn):
        """Stage, act, read back. One retry after a full re-stage, only when the
        tool answered ok but the readback missed. A tool error is not retried."""
        attempts = []
        for attempt in (1, 2):
            self.check_time()
            self.stage(name)
            try:
                ok, detail, reason = fn()
            except ToolError as e:
                attempts.append({"attempt": attempt, "tool_error": str(e)})
                self.ev.leg(name, False, self.build, attempts, attempt, reason="tool error: %s" % e)
                return False
            attempts.append({"attempt": attempt, "ok": ok, "detail": detail, "reason": reason})
            if ok:
                self.ev.leg(name, True, self.build, attempts, attempt)
                return True
        self.ev.leg(name, False, self.build, attempts, 2, reason=attempts[-1]["reason"])
        return False

    def run(self):
        self.preflight()
        results = [self.run_leg("swap_hands", self.leg_swap),
                   self.run_leg("place_block", self.leg_place),
                   self.run_leg("pick_block", self.leg_pick)]
        return all(results)


# ---------------------------------------------------------------------------
# Entry points
# ---------------------------------------------------------------------------
def load_plan(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


# Staging (mirror) server RCON: server.properties enable-rcon=true, rcon.port=25511.
DEFAULT_RCON = "127.0.0.1:25511"


def make_console(args, plan=None):
    if not args.rcon and not args.fifo:
        args.rcon = (plan or {}).get("rcon") or DEFAULT_RCON
    if args.rcon:
        host, _, port = args.rcon.rpartition(":")
        pw = os.environ.get("G4_RCON_PASSWORD")
        if not pw:
            raise Blocker("CONSOLE", "set G4_RCON_PASSWORD for --rcon")
        return RconConsole(host or "127.0.0.1", int(port), pw)
    if args.fifo:
        if not args.server_log:
            raise Blocker("CONSOLE", "--fifo needs --server-log (the staging server's logs/latest.log)")
        return FifoConsole(args.fifo, args.server_log)
    raise Blocker("CONSOLE", "give --rcon host:port or --fifo path --server-log path")


def summarize(ev, build, plan, notes, found):
    legs = {n: ev.legs.get(n, {"result": "NOT RUN"}) for n in LEG_ORDER}
    proven = sum(1 for n in LEG_ORDER if legs[n]["result"] == "PROVEN")
    return {"driver": "g4_proof " + VERSION, "plan": plan.get("plan"), "build": build,
            "proven": "%d of %d" % (proven, len(LEG_ORDER)), "legs": legs,
            "blocker": ev.blocker, "notes": notes, "get_state_fields": found}


def cmd_run(args):
    plan = load_plan(args.plan)
    if args.max_seconds:
        plan["timeouts_s"]["run"] = args.max_seconds
    build = args.build.lower()
    if not re.fullmatch(r"[0-9a-f]{8,64}", build):
        print("refused: --build must be the IrisBody build hash", file=sys.stderr)
        return 3
    if args.jar:
        got = sha256_file(args.jar)
        if not got.startswith(build):
            print("refused: %s has sha256 %s, not build %s" % (args.jar, got, build), file=sys.stderr)
            return 3
        build = got
    elif not args.build_unverified:
        print("refused: give --jar <IrisBody jar the body loaded> so the build is pinned "
              "(or --build-unverified)", file=sys.stderr)
        return 3
    ev = Evidence(args.out)
    ev.log("start", driver=VERSION, build=build, plan=plan.get("plan"), argv=sys.argv[1:])
    proof, mcp, transport = None, None, None
    code = 2
    try:
        server = Server(make_console(args, plan), plan["player"], ev)
        transport = StdioTransport(args.sidecar, os.path.join(args.out, "sidecar.stderr.log"))
        mcp = Mcp(transport, ev, plan["timeouts_s"]["tool_call"])
        mcp.initialize()
        proof = Proof(plan, mcp, server, ev, build)
        code = 0 if proof.run() else 1
    except Blocker as b:
        ev.stop(b)
        code = 2
    finally:
        if mcp is not None and proof is not None:
            try:
                mcp.call(plan["tool_names"]["release_control"], {})
            except Exception:
                pass
        if transport is not None:
            transport.close()
        ev.seal(summarize(ev, build, plan, proof.notes if proof else [], proof.found_fields if proof else {}))
    return code


def cmd_show(args):
    plan = load_plan(args.plan)
    p = Proof(plan, None, None, Evidence(None, quiet=True), "SHOW")
    for leg in ("swap_hands", "place_block", "pick_block"):
        print("# staging for %s" % leg)
        for c in p.stage_cmds(leg):
            print(c)
        print()
    print("# place_block expected block: %s" % ("%s[facing=%s]" % (p.held[0], plan["place_facing"])
                                                if plan.get("facing_param_means", "block") == "block"
                                                else "%s[facing=%s]" % (p.held[0], OPPOSITE[plan["place_facing"]])))
    bd = p.body_facing()
    print("# place_block body turns to: %s (yaw %s), checked on the server before placing" % (bd, YAW[bd]))
    return 0


def cmd_probe_state(args):
    plan = load_plan(args.plan)
    ev = Evidence(args.out)
    transport = StdioTransport(args.sidecar, os.path.join(args.out, "sidecar.stderr.log"))
    mcp = Mcp(transport, ev, plan["timeouts_s"]["tool_call"])
    try:
        mcp.initialize()
        tools = mcp.list_tools()
        with open(os.path.join(args.out, "tools.json"), "w") as f:
            json.dump(tools, f, indent=2)
        mcp.call(plan["tool_names"]["take_control"], {"controller": plan["controller"]})
        st = mcp.call(plan["tool_names"]["get_state"], {})
        with open(os.path.join(args.out, "get_state.json"), "w") as f:
            json.dump(st, f, indent=2)
        v = View(st if isinstance(st, dict) else {}, plan["state_fields"])
        print(json.dumps({"tools": len(tools), "fields_found": v.found, "view": v.brief()}, indent=2, default=str))
        mcp.call(plan["tool_names"]["release_control"], {})
    except Blocker as b:
        print("BLOCKER %s" % b, file=sys.stderr)
        return 2
    finally:
        transport.close()
    return 0


# ---------------------------------------------------------------------------
# Self-test: a small simulated world, server console and sidecar
# ---------------------------------------------------------------------------
class FakeWorld:
    def __init__(self, player="BodyProof", **flags):
        self.p, self.f = player, flags
        self.slots, self.off, self.sel = {}, None, 0
        self.blocks = {}
        self.pos = (0.0, 99.0, 0.0)
        self.gm = "survival"
        self.cross = {"type": "miss"}
        self.swaps = 0
        self.online = not flags.get("offline")
        self.yaw = 0.0
        self.pending = None          # (yaw, reads left) for a slow sync

    # inventory slot names
    def _slot_get(self, name):
        if name == "weapon.mainhand":
            return [self.slots.get(self.sel)]
        if name == "weapon.offhand":
            return [self.off]
        if name == "container.*":
            return list(self.slots.values())
        m = re.fullmatch(r"(hotbar|inventory|container)\.(\d+)", name)
        idx = int(m.group(2)) + (9 if m.group(1) == "inventory" else 0)
        return [self.slots.get(idx)]

    def _slot_set(self, name, item):
        if name == "weapon.mainhand":
            self.slots[self.sel] = item
        elif name == "weapon.offhand":
            if self.f.get("stage_broken"):
                return
            self.off = item
        else:
            m = re.fullmatch(r"(hotbar|inventory)\.(\d+)", name)
            self.slots[int(m.group(2)) + (9 if m.group(1) == "inventory" else 0)] = item

    def block_at(self, x, y, z):
        return self.blocks.get((x, y, z), "minecraft:air")

    def console(self, c):
        w = c.split()
        if w[0] in ("difficulty", "time", "weather", "effect", "say"):
            return "ok"
        if w[0] == "gamemode":
            self.gm = w[1]
            return "Set own game mode"
        if w[0] == "list":
            return "There are 1 of a max of 20 players online: %s" % (self.p if self.online else "")
        if w[0] == "fill":
            x1, y1, z1, x2, y2, z2 = map(int, w[1:7])
            for x in range(x1, x2 + 1):
                for y in range(y1, y2 + 1):
                    for z in range(z1, z2 + 1):
                        if w[7] == "minecraft:air":
                            self.blocks.pop((x, y, z), None)
                        else:
                            self.blocks[(x, y, z)] = w[7]
            return "Successfully filled"
        if w[0] == "setblock":
            self.blocks[tuple(map(int, w[1:4]))] = w[4]
            return "Changed the block"
        if w[0] == "clear":
            self.slots, self.off = {}, None
            return "Removed items"
        if w[0] == "tp":
            self.pos = (float(w[2]), float(w[3]), float(w[4]))
            if len(w) > 5:
                self.yaw, self.pending = float(w[5]), None
            return "Teleported"
        if w[:3] == ["data", "get", "entity"] and w[4] == "Rotation":
            if self.f.get("no_rotation"):
                return "No entity was found"
            if self.pending:
                y, left = self.pending
                self.pending = (y, left - 1) if left > 1 else None
                if left <= 1:
                    self.yaw = y
            return "%s has the following entity data: [%sf, 30.0f]" % (self.p, self.yaw)
        if w[:3] == ["item", "replace", "entity"]:
            self._slot_set(w[4], (norm_id(w[6]), int(w[7])))
            return "Replaced a slot"
        if w[:4] == ["execute", "if", "items", "entity"]:
            n = sum(it[1] for it in self._slot_get(w[5]) if it and it[0] == norm_id(w[6]))
            return "Test passed, count: %d" % n if n else "Test failed"
        if w[:3] == ["execute", "if", "block"]:
            have = self.block_at(*map(int, w[3:6]))
            spec = w[6]
            ok = have == spec or (("[" not in spec) and have.split("[")[0] == spec)
            return "Test passed" if ok else "Test failed"
        if w[:3] == ["execute", "if", "entity"]:
            return "Test passed, count: 1" if self.gm == "survival" and self.online else "Test failed"
        return "Unknown command"

    def tool(self, name, a):
        f = self.f
        if name in ("take_control", "release_control"):
            return {"ok": True, "result": {"controller": a.get("controller")}}
        if name == "get_state":
            inv = {"selected": self.sel,
                   "slots": [{"slot": i, "id": it[0], "count": it[1]} for i, it in sorted(self.slots.items()) if it]}
            if not f.get("no_offhand_field"):
                inv["offhand"] = {"id": self.off[0], "count": self.off[1]} if self.off else None
            st = {"in_world": True, "gamemode": self.gm, "pos": list(self.pos), "inventory": inv}
            st["crosshair"] = self.cross
            return {"ok": True, "result": st}
        if name == "swap_hands":
            self.swaps += 1
            if f.get("swap_broken") or (f.get("flaky_swap") and self.swaps == 1):
                return {"ok": True, "result": {}}
            self.slots[self.sel], self.off = self.off, self.slots.get(self.sel)
            return {"ok": True, "result": {}}
        if name == "pick_block":
            p = a["pos"]
            want = self.block_at(p["x"], p["y"], p["z"]).split("[")[0]
            if f.get("pick_noop"):
                return {"ok": True, "result": {}}
            idx = next((i for i, it in self.slots.items() if it and it[0] == want), None)
            if idx is None:
                return {"ok": False, "error": "not in inventory"}
            if idx < 9:
                self.sel = idx
            else:
                dst = next(((self.sel + k) % 9 for k in range(9) if not self.slots.get((self.sel + k) % 9)), self.sel)
                self.slots[dst], self.slots[idx] = self.slots.get(idx), self.slots.get(dst)
                self.sel = dst
            return {"ok": True, "result": {"selected": self.sel}}
        if name == "place_block":
            if f.get("place_error"):
                return {"ok": False, "error": "target out of reach"}
            p = a["pos"]
            assert a.get("face") == "up"
            tgt = (p["x"], p["y"] + 1, p["z"])
            held = self.slots.get(self.sel)
            if self.block_at(*tgt) != "minecraft:air" or not held:
                return {"ok": False, "error": "cannot place"}
            facing = a.get("facing", "north")
            if not f.get("place_look_stale"):
                self.yaw, self.pending = YAW[facing], None   # in-call look that does sync
            if not f.get("facing_block"):
                facing = OPPOSITE[dir_of_yaw(self.yaw)]   # vanilla: a furnace front faces the player
            self.blocks[tgt] = "%s[facing=%s]" % (held[0], facing)
            if not f.get("place_nodecrement"):
                self.slots[self.sel] = (held[0], held[1] - 1) if held[1] > 1 else None
            return {"ok": True, "result": {"placed": list(tgt)}}
        if name == "look_at":
            dx, dz = a["x"] - self.pos[0], a["z"] - self.pos[2]
            if abs(dx) > 1e-9 or abs(dz) > 1e-9:
                want = math.degrees(math.atan2(-dx, dz))
                if f.get("look_slow_sync"):
                    self.pending = (want, 3)
                elif not f.get("look_never_syncs"):
                    self.yaw = want
            b = (int(a["x"] // 1), int(a["y"] // 1), int(a["z"] // 1))
            self.cross = {"type": "block", "pos": list(b), "block": self.block_at(*b).split("[")[0]}
            return {"ok": True, "result": {}}
        return {"ok": False, "error": "unknown tool"}


class FakeConsole:
    def __init__(self, world):
        self.w = world

    def run(self, cmd):
        return self.w.console(cmd)


class FakeTransport:
    def __init__(self, world, schema=None):
        self.w, self.q = world, []
        pos = {"type": "object", "properties": {"x": {"type": "integer"}, "y": {"type": "integer"}, "z": {"type": "integer"}}}
        place_props = {"pos": pos, "face": {"type": "string", "enum": ["down", "up", "north", "south", "west", "east"]},
                       "facing": {"type": "string", "enum": ["north", "south", "west", "east"]}}
        if schema == "no_face":
            place_props.pop("face")
        if schema == "no_facing":
            place_props.pop("facing")
        names = ["get_state", "take_control", "release_control", "swap_hands", "look_at"] + \
                ["tool_%d" % i for i in range(32)]
        self.tools = [{"name": n, "inputSchema": {"type": "object", "properties": {}}} for n in names]
        if schema != "no_pick":
            self.tools.append({"name": "pick_block", "inputSchema": {"type": "object", "properties": {"pos": pos}}})
        self.tools.append({"name": "place_block", "inputSchema": {"type": "object", "properties": place_props}})

    def send(self, msg):
        if "id" not in msg:
            return
        m, p = msg["method"], msg.get("params", {})
        if m == "initialize":
            res = {"protocolVersion": "2025-06-18", "capabilities": {"tools": {}}}
        elif m == "tools/list":
            res = {"tools": self.tools}
        elif m == "tools/call":
            out = self.w.tool(p["name"], p.get("arguments", {}))
            res = {"content": [{"type": "text", "text": json.dumps(out)}]}
        else:
            res = {}
        self.q.append({"jsonrpc": "2.0", "id": msg["id"], "result": res})

    def recv(self, timeout):
        if not self.q:
            raise queue.Empty
        return self.q.pop(0)

    def close(self):
        pass


def _sim(flags=None, schema=None, mutate=None):
    plan = load_plan(os.path.join(HERE, "g4_plan.json"))
    if mutate:
        mutate(plan)
    world = FakeWorld(**(flags or {}))
    ev = Evidence(None, quiet=True)
    mcp = Mcp(FakeTransport(world, schema), ev)
    mcp.initialize()
    srv = Server(FakeConsole(world), plan["player"], ev)
    clock = [0.0]
    proof = Proof(plan, mcp, srv, ev, "e9a27508", clock=lambda: clock[0],
                  sleep=lambda s: clock.__setitem__(0, clock[0] + s))
    try:
        ok = proof.run()
        code = 0 if ok else 1
    except Blocker as b:
        ev.stop(b)
        code = 2
    s = summarize(ev, "e9a27508", plan, proof.notes, proof.found_fields)
    return code, s, ev, proof


def cmd_selftest(_args):
    checks = []

    def check(name, cond, info=""):
        checks.append((name, bool(cond), info))

    code, s, ev, pr = _sim()
    check("clean run proves 5 of 5", code == 0 and s["proven"] == "5 of 5", s["proven"])
    check("LEG lines use the banked format",
          all(re.fullmatch(r"LEG \w+ proven on build e9a27508 at \d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ", l) for l in ev.lines),
          ev.lines)
    check("order is tools_present, in_world, swap, place, pick",
          [l.split()[1] for l in ev.lines] == LEG_ORDER)
    check("clean run has no notes", pr.notes == [], pr.notes)

    code, s, ev, _ = _sim({"swap_broken": True})
    check("broken swap fails after 2 attempts, others still proven",
          code == 1 and s["legs"]["swap_hands"]["attempts"] == 2 and s["legs"]["pick_block"]["result"] == "PROVEN"
          and s["proven"] == "4 of 5", s["proven"])

    code, s, ev, _ = _sim({"flaky_swap": True})
    check("flaky first swap passes on the one retry",
          code == 0 and s["legs"]["swap_hands"]["attempts"] == 2, s["legs"]["swap_hands"]["attempts"])

    code, s, ev, _ = _sim({"pick_noop": True})
    check("pick that moves nothing fails", code == 1 and s["legs"]["pick_block"]["result"] == "FAILED",
          s["legs"]["pick_block"].get("reason"))

    code, s, ev, _ = _sim({"place_nodecrement": True})
    check("place that keeps the held count fails (creative-like)",
          code == 1 and "held count" in (s["legs"]["place_block"]["reason"] or ""), s["legs"]["place_block"].get("reason"))

    code, s, ev, _ = _sim()
    check("facing=west turns the body; furnace expected facing east",
          ev.legs["place_block"]["detail"][0]["detail"]["spec"] == "minecraft:furnace[facing=east]")

    code, s, ev, _ = _sim({"facing_block": True})
    check("a body that sets block facing directly fails and names the actual facing",
          code == 1 and "facing=west" in (s["legs"]["place_block"]["reason"] or ""), s["legs"]["place_block"].get("reason"))

    code, s, ev, _ = _sim({"facing_block": True}, mutate=lambda p: p.__setitem__("facing_param_means", "block"))
    check("facing_param_means=block expects the same facing", code == 0, s["proven"])

    code, s, ev, pr = _sim({"place_look_stale": True}, mutate=lambda p: p["spawn"].__setitem__("yaw", 0.0))
    check("stale in-call look: driver turns and syncs yaw first, furnace faces east",
          code == 0 and ev.legs["place_block"]["detail"][0]["detail"]["server_block"]
          and ev.legs["place_block"]["detail"][0]["detail"]["spec"] == "minecraft:furnace[facing=east]"
          and ev.legs["place_block"]["detail"][0]["detail"]["yaw"]["synced"], s["legs"]["place_block"])

    code, s, ev, _ = _sim({"place_look_stale": True, "look_slow_sync": True},
                          mutate=lambda p: p["spawn"].__setitem__("yaw", 0.0))
    y = ev.legs["place_block"]["detail"][0]["detail"]["yaw"]
    check("slow yaw sync: waits for the server, then places", code == 0 and y["reads"] > 1, y)

    code, s, ev, pr = _sim({"place_look_stale": True, "look_never_syncs": True},
                           mutate=lambda p: p["spawn"].__setitem__("yaw", 0.0))
    pb = s["legs"]["place_block"]
    check("yaw never syncs: leg fails yaw-stale and nothing is placed",
          code == 1 and pb["reason"] == "yaw-stale wanted=90.0 got=0.0"
          and not pr.srv.block(6, 99, 8, "minecraft:furnace")
          and all(not a["detail"]["place_called"] for a in pb["detail"]), pb)

    code, s, ev, _ = _sim({"no_rotation": True})
    check("unreadable server yaw: yaw-stale, not placed",
          code == 1 and s["legs"]["place_block"]["reason"] == "yaw-stale wanted=90.0 got=unreadable",
          s["legs"]["place_block"].get("reason"))

    def blk_east(p):
        p["place_facing"], p["facing_param_means"] = "east", "block"
    code, s, ev, pr = _sim({"facing_block": True, "place_look_stale": True}, mutate=blk_east)
    d = ev.legs["place_block"]["detail"][0]["detail"]
    y = d["yaw"]
    check("block facing east turns the body west (yaw 90), not east",
          code == 0 and y["body_facing"] == "west" and y["wanted"] == 90.0
          and d["server_block"] and d["spec"] == "minecraft:furnace[facing=east]", d)

    check("yaw_diff wraps across 180", yaw_diff(179.0, -179.0) == 2.0 and yaw_diff(-90.0, 270.0) == 0.0)

    code, s, ev, _ = _sim({"place_error": True})
    check("tool error is not retried", code == 1 and s["legs"]["place_block"]["attempts"] == 1
          and "tool error" in s["legs"]["place_block"]["reason"], s["legs"]["place_block"])

    code, s, ev, _ = _sim(schema="no_face")
    check("place_block without a face argument stops before any action leg",
          code == 2 and s["blocker"]["kind"] == "SCHEMA" and "swap_hands" not in ev.legs, s["blocker"])

    code, s, ev, pr = _sim(schema="no_facing")
    check("no facing argument: proven, with a note", code == 0 and any("facing" in n for n in pr.notes), pr.notes)

    code, s, ev, _ = _sim(schema="no_pick")
    check("missing tool fails tools_present and stops", code == 2 and s["blocker"]["kind"] == "TOOLS"
          and s["legs"]["tools_present"]["result"] == "FAILED")

    code, s, ev, pr = _sim({"no_offhand_field": True})
    check("no offhand in get_state: server judges swap, note written",
          code == 0 and any("offhand" in n for n in pr.notes), pr.notes)

    code, s, ev, _ = _sim({"stage_broken": True})
    check("staging that does not take is a STAGE blocker, no leg judged",
          code == 2 and s["blocker"]["kind"] == "STAGE" and "swap_hands" not in ev.legs, s["blocker"])

    code, s, ev, _ = _sim({"offline": True})
    check("body not online stops at preflight", code == 2 and s["blocker"]["kind"] == "STAGE")

    code, s, ev, _ = _sim(mutate=lambda p: p["timeouts_s"].__setitem__("run", -1.0))
    check("wall-time cap stops the run", code == 2 and s["blocker"]["kind"] == "TIME")

    # unwrap / normalizers
    check("unwrap structuredContent", unwrap({"structuredContent": {"a": 1}}) == {"a": 1})
    try:
        unwrap({"content": [{"type": "text", "text": '{"ok": false, "error": "nope"}'}]})
        check("unwrap body error raises", False)
    except ToolError:
        check("unwrap body error raises", True)
    check("norm_item string form", norm_item("furnace x4") == ("minecraft:furnace", 4))
    check("norm_item empty", norm_item({"id": "minecraft:air", "count": 0}) is None)
    check("norm_slots list by index", norm_slots([None, {"id": "torch", "count": 2}]) == {1: ("minecraft:torch", 2)})
    check("pos_args array schema", pos_args({"name": "t", "inputSchema": {"properties": {"pos": {"type": "array"}}}},
                                            ["pos"], 1, 2, 3) == {"pos": [1, 2, 3]})
    check("pos_args flat xyz", pos_args({"name": "t", "inputSchema": {"properties": {"x": {}, "y": {}, "z": {}}}},
                                        ["pos"], 1, 2, 3) == {"x": 1, "y": 2, "z": 3})

    if not hasattr(os, "mkfifo"):   # Windows: the fifo fallback is not used there
        return _finish(checks)
    # fifo console: no reader is an immediate blocker, not a hang
    import tempfile
    d = tempfile.mkdtemp()
    fifo = os.path.join(d, "console.fifo")
    os.mkfifo(fifo)
    open(os.path.join(d, "latest.log"), "w").close()
    t0 = time.monotonic()
    try:
        FifoConsole(fifo, os.path.join(d, "latest.log"))
        check("fifo with no reader blocks fast", False)
    except Blocker as b:
        check("fifo with no reader blocks fast", b.kind == "CONSOLE" and time.monotonic() - t0 < 1.0, b.msg)

    # fifo console round trip with a fake server reading the fifo
    log = os.path.join(d, "latest.log")
    def fake_server():
        with open(fifo, "r") as f, open(log, "a") as lg:
            for line in f:
                line = line.strip()
                if line.startswith("say "):
                    lg.write("[Server thread/INFO]: [Server] %s\n" % line[4:])
                else:
                    lg.write("[Server thread/INFO]: Test passed, count: 3\n")
                lg.flush()
    rd = os.open(fifo, os.O_RDONLY | os.O_NONBLOCK)   # hold a reader so open succeeds
    th = threading.Thread(target=fake_server, daemon=True)
    th.start()
    time.sleep(0.1)
    os.close(rd)
    fc = FifoConsole(fifo, log)
    out = fc.run("execute if items entity BodyProof weapon.mainhand minecraft:furnace")
    check("fifo round trip returns the reply between markers", out.strip().endswith("Test passed, count: 3"), out)

    # RCON round trip against a fake RCON server
    srv = socket.socket()
    srv.bind(("127.0.0.1", 0))
    srv.listen(1)
    port = srv.getsockname()[1]
    def rcon_server():
        c, _ = srv.accept()
        def rd_pkt():
            n = struct.unpack("<i", c.recv(4))[0]
            data = b""
            while len(data) < n:
                data += c.recv(n - len(data))
            return struct.unpack("<ii", data[:8]) + (data[8:-2].decode(),)
        def wr(rid, t, body):
            b = body.encode() + b"\x00\x00"
            c.sendall(struct.pack("<iii", len(b) + 8, rid, t) + b)
        rid, t, body = rd_pkt()
        wr(rid if body == "pw" else -1, 2, "")
        while True:
            try:
                rid, t, body = rd_pkt()
            except Exception:
                return
            wr(rid, 0, "Test passed, count: 1" if "execute" in body else "ok")
    threading.Thread(target=rcon_server, daemon=True).start()
    rc = RconConsole("127.0.0.1", port, "pw")
    check("rcon round trip", rc.run("execute if block 6 99 8 minecraft:furnace") == "Test passed, count: 1")

    return _finish(checks)


def _finish(checks):
    passed = sum(1 for c in checks if c[1])
    for name, ok, info in checks:
        print("%s  %s%s" % ("ok  " if ok else "FAIL", name, "" if ok else "   -> %s" % (info,)))
    print("%d of %d checks passed" % (passed, len(checks)))
    return 0 if passed == len(checks) else 1


def main(argv=None):
    ap = argparse.ArgumentParser(description="G4 session staging proof (swap_hands, pick_block, place_block)")
    sub = ap.add_subparsers(dest="cmd", required=True)
    for name in ("run", "probe-state", "show"):
        s = sub.add_parser(name)
        s.add_argument("--plan", default=os.path.join(HERE, "g4_plan.json"))
        if name in ("run", "probe-state"):
            s.add_argument("--sidecar", required=True, help="command that starts the IrisBody MCP sidecar on stdio")
            s.add_argument("--out", required=True, help="evidence folder")
        if name == "run":
            s.add_argument("--build", required=True, help="IrisBody build hash the proof is for")
            s.add_argument("--jar", help="the IrisBody jar the body loaded; its sha256 must match --build")
            s.add_argument("--build-unverified", action="store_true")
            s.add_argument("--rcon", help="host:port of the staging server's RCON (default: plan rcon; password in G4_RCON_PASSWORD)")
            s.add_argument("--fifo", help="staging server console fifo (fallback)")
            s.add_argument("--server-log", help="staging server logs/latest.log (with --fifo)")
            s.add_argument("--max-seconds", type=float)
    sub.add_parser("selftest")
    a = ap.parse_args(argv)
    if a.cmd in ("run", "probe-state"):
        os.makedirs(a.out, exist_ok=True)
    return {"run": cmd_run, "show": cmd_show, "probe-state": cmd_probe_state, "selftest": cmd_selftest}[a.cmd](a)


if __name__ == "__main__":
    sys.exit(main())
