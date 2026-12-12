#!/usr/bin/env python3
"""MV4 v2 — adds close_screen (join Server Menu was open, BodyCore suppresses ALL
keys while a screen is open — the NPC1 lesson). Same staging/phases as v1."""
import sys, os, time, json, re
BASE = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet")
sys.path.insert(0, os.path.join(BASE, "work-FO-DROP-1797013295532"))
import driver as G
from driver import mark, heal_tp, look, stage_world, rc
import iris_body_mcp as body
def T(name, args=None):
    fn = body.TOOL_FUNCS[name]
    r = fn(args or {})
    for el in r["content"]:
        if el.get("type") == "text":
            try: return json.loads(el["text"])
            except Exception: return {"raw": el["text"]}
    return {"raw": "no-text"}
def log(*a): print(*a, flush=True)
def pos():
    out = rc("data get entity MikeExcel Pos")
    m = re.findall(r"(-?\d+\.\d+)d", out or "")
    return tuple(float(x) for x in m[:3]) if len(m) >= 3 else None
def screen():
    st = T("get_state", {"entity_radius": 8, "chat_lines": 1})
    return st.get("screen")
def polled_move(args, seconds):
    T("move", args)
    t0 = time.time(); last = None
    while time.time() - t0 < seconds:
        time.sleep(0.4); T("get_state", {"entity_radius": 8, "chat_lines": 1}); last = pos()
    return last
print(T("take_control", {"controller": "mv4-1797060041086-v2"}), flush=True)
log("close_screen:", T("close_screen", {}), "screen now:", screen())
stage_world(); rc("gamemode survival MikeExcel")
log("close_screen2:", T("close_screen", {}), "screen now:", screen())
for n in (1, 2, 3):
    heal_tp(3, 101, 5); look(6.5, 103, 5.5); time.sleep(0.5)
    T("close_screen", {})
    log(f"RUN {n} start pos:", pos(), "screen:", screen())
    mark("MV4", "START", n)
    p = polled_move({"forward": True, "jump": True, "duration_ms": 9000}, 3.5)
    log(f"RUN {n} after jump-phase pos:", p)
    p = polled_move({"forward": True, "jump": False, "duration_ms": 9000}, 4.0)
    log(f"RUN {n} after climb-phase pos:", p)
    T("stop", {})
    mark("MV4", "END", n)
    log(f"RUN {n} DONE final pos:", pos())
print("MV4 SESSION2 COMPLETE", flush=True)
